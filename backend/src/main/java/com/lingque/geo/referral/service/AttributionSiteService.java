package com.lingque.geo.referral.service;

import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lingque.geo.auth.TenantGuard;
import com.lingque.geo.common.exception.BizException;
import com.lingque.geo.referral.dto.AttributionSiteDtos.SiteBeaconRequest;
import com.lingque.geo.referral.dto.AttributionSiteDtos.SiteCreateRequest;
import com.lingque.geo.referral.dto.AttributionSiteDtos.SiteItem;
import com.lingque.geo.referral.dto.ReferralDtos.SiteVerifyResponse;
import java.math.BigDecimal;
import java.net.URI;
import java.sql.Timestamp;
import java.time.ZoneOffset;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AttributionSiteService {

    private final JdbcTemplate jdbcTemplate;
    private final TenantGuard tenantGuard;
    private final AiReferralService referralService;
    private final ObjectMapper objectMapper;
    private final String backendBaseUrl;

    public AttributionSiteService(JdbcTemplate jdbcTemplate,
                                  TenantGuard tenantGuard,
                                  AiReferralService referralService,
                                  ObjectMapper objectMapper,
                                  @Value("${lingque.backend-base-url:http://localhost:4000}") String backendBaseUrl) {
        this.jdbcTemplate = jdbcTemplate;
        this.tenantGuard = tenantGuard;
        this.referralService = referralService;
        this.objectMapper = objectMapper;
        this.backendBaseUrl = backendBaseUrl;
    }

    public List<SiteItem> list() {
        Long tenantId = tenantGuard.requireTenantId();
        return jdbcTemplate.query("""
                SELECT id, domain, site_key, status, last_event_at, last_event_type
                FROM ai_attribution_site
                WHERE tenant_id = ? AND deleted = 0
                ORDER BY created_at DESC
                """, (rs, rowNum) -> toItem(
                rs.getLong("id"), rs.getString("domain"), rs.getString("site_key"),
                rs.getString("status"), rs.getObject("last_event_at", OffsetDateTime.class),
                rs.getString("last_event_type")), tenantId);
    }

    @Transactional
    public SiteItem create(SiteCreateRequest request) {
        Long tenantId = tenantGuard.requireTenantId();
        Long userId = tenantGuard.requireUserId();
        String domain = normalizeDomain(request.domain());
        if (domain.isBlank()) throw new BizException("请输入正确的官网域名，例如 https://www.example.com");

        List<Map<String, Object>> existing = jdbcTemplate.queryForList("""
                SELECT id, domain, site_key, status, last_event_at, last_event_type
                FROM ai_attribution_site
                WHERE tenant_id = ? AND domain = ? AND deleted = 0
                LIMIT 1
                """, tenantId, domain);
        if (!existing.isEmpty()) return mapItem(existing.getFirst());

        long id = IdWorker.getId();
        String siteKey = UUID.randomUUID().toString().replace("-", "");
        jdbcTemplate.update("""
                INSERT INTO ai_attribution_site
                    (id, tenant_id, domain, site_key, status, auto_track_forms, created_by, deleted, created_at, updated_at)
                VALUES (?, ?, ?, ?, 'pending', TRUE, ?, 0, NOW(), NOW())
                """, id, tenantId, domain, siteKey, userId);
        return toItem(id, domain, siteKey, "pending", null, null);
    }

    @Transactional
    public void delete(Long id) {
        Long tenantId = tenantGuard.requireTenantId();
        int changed = jdbcTemplate.update("""
                UPDATE ai_attribution_site SET deleted = 1, updated_at = NOW()
                WHERE id = ? AND tenant_id = ? AND deleted = 0
                """, id, tenantId);
        if (changed == 0) throw new BizException("归因站点不存在或无权访问");
    }

    /** 立即验证站点是否已生效：返回最新接入事件时间，供前端即时反馈 */
    public SiteVerifyResponse verify(Long id) {
        Long tenantId = tenantGuard.requireTenantId();
        List<Map<String, Object>> rows = jdbcTemplate.queryForList("""
                SELECT id, domain, site_key, status, last_event_at, last_event_type
                FROM ai_attribution_site
                WHERE id = ? AND tenant_id = ? AND deleted = 0
                LIMIT 1
                """, id, tenantId);
        if (rows.isEmpty()) throw new BizException("归因站点不存在或无权访问");
        Map<String, Object> row = rows.getFirst();
        OffsetDateTime lastEventAt = offsetDateTime(row.get("last_event_at"));
        String status = String.valueOf(row.get("status"));
        return new SiteVerifyResponse(
                number(row.get("id")),
                String.valueOf(row.get("domain")),
                status,
                lastEventAt != null,
                lastEventAt,
                row.get("last_event_type") == null ? null : String.valueOf(row.get("last_event_type")));
    }

    public SiteBeaconRequest parseBeacon(String body) {
        try {
            return objectMapper.readValue(body, SiteBeaconRequest.class);
        } catch (Exception e) {
            return null;
        }
    }

    @Transactional
    public void track(SiteBeaconRequest request, String origin, String userAgent) {
        if (request == null || blank(request.siteKey()) || blank(request.sessionId()) || blank(request.pageUrl())) return;
        List<Map<String, Object>> rows = jdbcTemplate.queryForList("""
                SELECT id, tenant_id, domain FROM ai_attribution_site
                WHERE site_key = ? AND deleted = 0 LIMIT 1
                """, trim(request.siteKey(), 64));
        if (rows.isEmpty()) return;

        Map<String, Object> site = rows.getFirst();
        long siteId = number(site.get("id"));
        long tenantId = number(site.get("tenant_id"));
        String configuredDomain = String.valueOf(site.get("domain"));
        String pageDomain = normalizeDomain(request.pageUrl());
        String originDomain = normalizeDomain(origin);
        if (!domainMatches(configuredDomain, pageDomain)
                || (!originDomain.isBlank() && !domainMatches(configuredDomain, originDomain))) return;

        String eventType = "conversion".equals(request.eventType()) ? "conversion" : "pageview";
        String sessionId = trim(request.sessionId(), 80);
        AiReferralService.PlatformInfo platform = referralService.classify(request.referer(), request.source());
        AiReferralService.UtmParams utm = AiReferralService.UtmParams.merge(
                new AiReferralService.UtmParams(request.utmSource(), request.utmMedium(),
                        request.utmCampaign(), request.utmContent()),
                AiReferralService.parseUtm(request.pageUrl()));
        boolean conversion = "conversion".equals(eventType);
        OffsetDateTime now = OffsetDateTime.now();

        jdbcTemplate.update("""
                INSERT INTO ai_referral_session
                    (id, tenant_id, session_id, site_id, article_id, platform_code, is_ai,
                     referer_domain, entry_path, pageviews, converted, first_seen_at, last_seen_at, created_at,
                     utm_source, utm_medium, utm_campaign, utm_content)
                VALUES (?, ?, ?, ?, NULL, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                ON CONFLICT (tenant_id, session_id) DO UPDATE SET
                    site_id = EXCLUDED.site_id,
                    last_seen_at = EXCLUDED.last_seen_at,
                    pageviews = ai_referral_session.pageviews + EXCLUDED.pageviews,
                    converted = ai_referral_session.converted OR EXCLUDED.converted,
                    utm_source = COALESCE(ai_referral_session.utm_source, EXCLUDED.utm_source),
                    utm_medium = COALESCE(ai_referral_session.utm_medium, EXCLUDED.utm_medium),
                    utm_campaign = COALESCE(ai_referral_session.utm_campaign, EXCLUDED.utm_campaign),
                    utm_content = COALESCE(ai_referral_session.utm_content, EXCLUDED.utm_content)
                """, IdWorker.getId(), tenantId, sessionId, siteId, platform.code(), platform.ai(),
                domainOf(request.referer()), trim(request.pagePath(), 300), conversion ? 0 : 1,
                conversion, now, now, now,
                utm.utmSource(), utm.utmMedium(), utm.utmCampaign(), utm.utmContent());

        try {
            jdbcTemplate.update("""
                    INSERT INTO ai_referral_event
                        (id, tenant_id, site_id, article_id, session_id, platform_code, is_ai,
                         event_type, event_name, event_value, event_id, currency, order_id,
                         referer_domain, entry_path, user_agent, created_at,
                         utm_source, utm_medium, utm_campaign, utm_content)
                    VALUES (?, ?, ?, NULL, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                    """, IdWorker.getId(), tenantId, siteId, sessionId, platform.code(), platform.ai(),
                    eventType, trim(request.eventName(), 64), eventValue(request.eventValue(), conversion),
                    trim(request.eventId(), 96), currency(request.currency()), trim(request.orderId(), 96),
                    domainOf(request.referer()), trim(request.pagePath(), 300), trim(userAgent, 500), now,
                    utm.utmSource(), utm.utmMedium(), utm.utmCampaign(), utm.utmContent());
        } catch (DuplicateKeyException ignored) {
            return;
        }

        jdbcTemplate.update("""
                UPDATE ai_attribution_site
                SET status = 'active', last_event_at = ?, last_event_type = ?, updated_at = ?
                WHERE id = ? AND tenant_id = ?
                """, now, eventType, now, siteId, tenantId);
    }

    public String trackerScript() {
        return """
                (function(w,d){'use strict';
                  var s=d.currentScript;if(!s)return;var k=s.getAttribute('data-site-key');if(!k)return;
                  var endpoint=new URL('./site-beacon',s.src).href;var sk='lq_attr_session';
                  function uuid(){return w.crypto&&crypto.randomUUID?crypto.randomUUID():Date.now()+'-'+Math.random().toString(36).slice(2)}
                  function session(){try{var x=sessionStorage.getItem(sk);if(!x){x=uuid();sessionStorage.setItem(sk,x)}return x}catch(e){return uuid()}}
                  function source(){return new URLSearchParams(location.search).get('lq_source')||''}
                  function utm(name,max){var v=new URLSearchParams(location.search).get(name);return v?String(v).slice(0,max||64):''}
                  function send(type,name,value,order){var p={siteKey:k,sessionId:session(),pageUrl:location.href,pagePath:location.pathname+location.search,referer:d.referrer||'',source:source(),utmSource:utm('utm_source'),utmMedium:utm('utm_medium'),utmCampaign:utm('utm_campaign'),utmContent:utm('utm_content',128),eventType:type,eventName:name||'',eventId:uuid(),eventValue:Number(value||0),currency:'CNY',orderId:order||''};try{fetch(endpoint,{method:'POST',mode:'no-cors',keepalive:true,headers:{'Content-Type':'text/plain;charset=UTF-8'},body:JSON.stringify(p)})}catch(e){}}
                  function convert(name,value,order){send('conversion',name||'custom_conversion',value,order)}
                  w.LingqueAttribution={trackConversion:convert};send('pageview','page_view');
                  d.addEventListener('submit',function(e){var f=e.target;if(f&&f.matches&&f.matches('form'))convert(f.getAttribute('data-lq-conversion')||'form_submit')},true);
                  d.addEventListener('click',function(e){var n=e.target&&e.target.closest?e.target.closest('[data-lq-conversion],a[href^="tel:"],a[href^="mailto:"],a[href*="weixin"],a[href*="contact"],a[href*="consult"]'):null;if(!n)return;var h=n.getAttribute('href')||'';var name=n.getAttribute('data-lq-conversion')||(h.indexOf('tel:')===0?'phone_click':h.indexOf('mailto:')===0?'email_click':'contact_click');convert(name)},true);
                })(window,document);
                """;
    }

    private SiteItem mapItem(Map<String, Object> row) {
        return toItem(number(row.get("id")), String.valueOf(row.get("domain")), String.valueOf(row.get("site_key")),
                String.valueOf(row.get("status")), offsetDateTime(row.get("last_event_at")),
                row.get("last_event_type") == null ? null : String.valueOf(row.get("last_event_type")));
    }

    private SiteItem toItem(long id, String domain, String siteKey, String status,
                            OffsetDateTime lastEventAt, String lastEventType) {
        String base = backendBaseUrl.replaceAll("/+$", "");
        String snippet = "<script async src=\"" + base
                + "/api/v1/public/analytics/referral/tracker.js\" data-site-key=\""
                + siteKey + "\"></script>";
        return new SiteItem(id, domain, siteKey, status, lastEventAt != null, lastEventAt, lastEventType, snippet);
    }

    static String normalizeDomain(String raw) {
        if (raw == null || raw.isBlank()) return "";
        String value = raw.trim();
        if (!value.matches("^[a-zA-Z][a-zA-Z0-9+.-]*://.*")) value = "https://" + value;
        try {
            String host = URI.create(value).getHost();
            return host == null ? "" : host.toLowerCase(Locale.ROOT).replaceFirst("^www\\.", "");
        } catch (Exception e) {
            return "";
        }
    }

    private boolean domainMatches(String configured, String actual) {
        return configured.equals(actual) || actual.endsWith("." + configured);
    }

    private String domainOf(String raw) { return normalizeDomain(raw); }
    private OffsetDateTime offsetDateTime(Object value) {
        if (value instanceof OffsetDateTime offsetDateTime) return offsetDateTime;
        if (value instanceof Timestamp timestamp) return timestamp.toInstant().atOffset(ZoneOffset.UTC);
        return null;
    }
    private boolean blank(String value) { return value == null || value.isBlank(); }
    private String trim(String value, int max) { if (value == null) return null; String v=value.trim(); return v.length()>max?v.substring(0,max):v; }
    private long number(Object value) { return value instanceof Number n ? n.longValue() : Long.parseLong(String.valueOf(value)); }
    private BigDecimal eventValue(BigDecimal value, boolean conversion) { return conversion && value != null && value.signum() >= 0 ? value.min(new BigDecimal("9999999999.99")) : BigDecimal.ZERO; }
    private String currency(String value) { return value != null && value.matches("(?i)[a-z]{3}") ? value.toUpperCase(Locale.ROOT) : "CNY"; }
}
