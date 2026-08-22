<template>
  <main class="referral-analytics">
    <!-- ===== 页头 ===== -->
    <header class="page-header">
      <div class="header-text">
        <h1>AI 引用引流分析</h1>
        <p class="subtitle">
          统计 AI 回答引用带来的落地页访问、会话与转化，区分来源平台，直接衡量 GEO 内容在 AI 生态中的引流效果。
        </p>
      </div>
      <div class="header-actions">
        <div class="range-switch" aria-label="统计时间范围">
          <button
            v-for="range in timeRanges"
            :key="range"
            :class="{ 'is-active': days === range }"
            type="button"
            @click="loadOverview(range)"
          >
            {{ range }}天
          </button>
        </div>
      </div>
    </header>

    <section class="integration-panel">
      <div class="integration-head">
        <div>
          <span class="integration-kicker">ZERO-CODE TRACKING</span>
          <h2>零门槛接入，数据自动获取</h2>
          <p>平台内发布的文章<b class="hl"> 0 代码 </b>自动统计 AI 引用；自有官网只需复制一段代码，粘贴到任意页面即可开始采集。</p>
        </div>
        <span :class="['integration-health', { active: sites.some((item) => item.installed) }]">
          <i></i>{{ sites.some((item) => item.installed) ? '归因链路运行中' : '等待接入官网' }}
        </span>
      </div>

      <div class="integration-steps">
        <div><b>01</b><span><strong>平台文章 0 代码</strong><small>已内置自动埋点，无需任何操作</small></span></div>
        <i>→</i>
        <div><b>02</b><span><strong>官网粘贴一行代码</strong><small>整段复制粘贴即完成</small></span></div>
        <i>→</i>
        <div><b>03</b><span><strong>自动检测生效</strong><small>点击「立即验证」确认状态</small></span></div>
      </div>

      <form class="site-create" @submit.prevent="handleCreateSite">
        <el-input v-model="siteDomain" size="large" placeholder="自有官网：输入域名，例如 https://www.example.com" />
        <el-button type="primary" size="large" native-type="submit" :loading="creatingSite">生成接入代码</el-button>
      </form>

      <div v-if="siteLoading" class="integration-loading">正在读取站点接入状态...</div>
      <div v-else-if="sites.length" class="site-list">
        <article v-for="site in sites" :key="site.id" class="site-card">
          <div class="site-card__top">
            <span class="site-logo">{{ site.domain.slice(0, 1).toUpperCase() }}</span>
            <span><strong>{{ site.domain }}</strong><small>站点 ID · {{ site.siteKey.slice(0, 10) }}</small></span>
            <span :class="['site-status', { active: site.installed }]">
              <i></i>{{ site.installed ? '已自动接入' : '等待首次访问' }}
            </span>
          </div>
          <div class="snippet-row">
            <code>{{ trackerSnippet(site) }}</code>
            <el-button type="primary" plain @click="copySnippet(site)">复制代码</el-button>
          </div>
          <div class="site-card__foot">
            <span v-if="site.lastEventAt">最近事件：{{ formatSiteTime(site.lastEventAt) }} · {{ site.lastEventType === 'conversion' ? '转化' : '页面访问' }}</span>
            <span v-else>将上面代码粘贴到官网公共模板的 &lt;head&gt; 中即可完成接入。</span>
            <div class="site-actions">
              <button
                type="button"
                class="verify-btn"
                :disabled="verifyingSiteId === site.id"
                @click="handleVerifySite(site)"
              >
                {{ verifyingSiteId === site.id ? '验证中...' : '立即验证' }}
              </button>
              <button type="button" @click="handleDeleteSite(site)">移除</button>
            </div>
          </div>
        </article>
      </div>
    </section>

    <!-- ===== 智能摘要解读 ===== -->
    <section class="smart-summary" :class="`tone-${smartSummary.tone}`">
      <div class="smart-summary__icon">
        <svg v-if="smartSummary.tone === 'good'" width="22" height="22" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M22 11.08V12a10 10 0 1 1-5.93-9.14"/><polyline points="22 4 12 14.01 9 11.01"/></svg>
        <svg v-else-if="smartSummary.tone === 'warn'" width="22" height="22" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M10.29 3.86 1.82 18a2 2 0 0 0 1.71 3h16.94a2 2 0 0 0 1.71-3L13.71 3.86a2 2 0 0 0-3.42 0z"/><line x1="12" y1="9" x2="12" y2="13"/><line x1="12" y1="17" x2="12.01" y2="17"/></svg>
        <svg v-else width="22" height="22" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><circle cx="12" cy="12" r="10"/><line x1="12" y1="16" x2="12" y2="12"/><line x1="12" y1="8" x2="12.01" y2="8"/></svg>
      </div>
      <div class="smart-summary__body">
        <span class="smart-summary__kicker">SMART INSIGHT</span>
        <h3>{{ smartSummary.title }}</h3>
        <p>{{ smartSummary.desc }}</p>
      </div>
    </section>

    <!-- ===== 统计面板 ===== -->
    <section class="stats-row">
      <div class="stat-card">
        <div class="stat-icon-wrap" style="background:#eef2ff;color:#4f46e5">
          <svg width="22" height="22" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><rect x="3" y="3" width="18" height="18" rx="2"/><path d="M12 8v8"/><path d="m8 12 4 4 4-4"/></svg>
        </div>
        <div class="stat-body">
          <span class="stat-label">AI 引用会话</span>
          <span class="stat-value">{{ totals.aiSessions }}</span>
          <span class="stat-hint">总会话 {{ totals.sessions }}</span>
        </div>
      </div>
      <div class="stat-card">
        <div class="stat-icon-wrap" style="background:#d1fae5;color:#059669">
          <svg width="22" height="22" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><circle cx="12" cy="12" r="10"/><path d="M2 12h20"/><path d="M12 2a15 15 0 0 1 0 20 15 15 0 0 1 0-20Z"/></svg>
        </div>
        <div class="stat-body">
          <span class="stat-label">页面浏览</span>
          <span class="stat-value green">{{ totals.pageviews }}</span>
          <span class="stat-hint">来自 AI 引用落地</span>
        </div>
      </div>
      <div class="stat-card">
        <div class="stat-icon-wrap" style="background:#fee2e2;color:#dc2626">
          <svg width="22" height="22" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M22 11.08V12a10 10 0 1 1-5.93-9.14"/><polyline points="22 4 12 14.01 9 11.01"/></svg>
        </div>
        <div class="stat-body">
          <span class="stat-label">转化</span>
          <span class="stat-value red">{{ totals.conversions }}</span>
          <span class="stat-hint">CTA 与咨询意向</span>
        </div>
      </div>
      <div class="stat-card">
        <div class="stat-icon-wrap" style="background:#e0e7ff;color:#4338ca">
          <svg width="22" height="22" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><circle cx="12" cy="12" r="10"/><path d="M8 12l3 3 5-6"/></svg>
        </div>
        <div class="stat-body">
          <span class="stat-label">会话转化率</span>
          <span class="stat-value indigo">{{ formatRate(totals.conversionRate) }}%</span>
          <span class="stat-hint">按会话口径</span>
        </div>
      </div>
      <div class="stat-card">
        <div class="stat-icon-wrap" style="background:#fff7ed;color:#c2410c">
          <svg width="22" height="22" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M6 2h9a4 4 0 0 1 0 8H6z"/><path d="M6 10h10a4 4 0 0 1 0 8H6z"/><path d="M10 2v20"/></svg>
        </div>
        <div class="stat-body">
          <span class="stat-label">转化金额</span>
          <span class="stat-value money">{{ formatMoney(totals.conversionValue) }}</span>
          <span class="stat-hint">CNY 已归因收入</span>
        </div>
      </div>
    </section>

    <!-- ===== AI 影响力洞察 ===== -->
    <section class="panel" v-if="impact">
      <div class="panel-head">
        <div>
          <h3>AI 影响力洞察</h3>
          <p>对比 AI 引用与全站的转化效率与金额贡献，直接衡量 AI 流量带来的增量价值。</p>
        </div>
      </div>
      <div class="impact-grid">
        <div class="impact-metric">
          <span class="impact-label">会话转化率对比</span>
          <div class="impact-bars">
            <div class="impact-bar-row">
              <span class="impact-key">AI 引用</span>
              <div class="impact-bar-track">
                <div class="impact-bar" :style="{ width: rateBarWidth(impact.aiConversionRate, impact.allConversionRate) + '%' }"></div>
              </div>
              <b :class="{ 'impact-good': Number(impact.aiConversionRate) >= Number(impact.allConversionRate) }">{{ formatRate(impact.aiConversionRate) }}%</b>
            </div>
            <div class="impact-bar-row">
              <span class="impact-key">全站</span>
              <div class="impact-bar-track">
                <div class="impact-bar impact-bar--all" :style="{ width: rateBarWidth(impact.allConversionRate, impact.allConversionRate) + '%' }"></div>
              </div>
              <b>{{ formatRate(impact.allConversionRate) }}%</b>
            </div>
          </div>
          <span class="impact-hint">AI 会话转化率 {{ Number(impact.aiConversionRate) >= Number(impact.allConversionRate) ? '高于' : '低于' }} 全站平均</span>
        </div>
        <div class="impact-metric">
          <span class="impact-label">归因金额 (CNY)</span>
          <div class="impact-money">
            <div>
              <span class="impact-key">AI 引用</span>
              <b>{{ formatMoney(impact.aiConversionValue) }}</b>
            </div>
            <div>
              <span class="impact-key">全站</span>
              <b>{{ formatMoney(impact.allConversionValue) }}</b>
            </div>
          </div>
          <span class="impact-hint">AI 引用贡献的转化金额</span>
        </div>
        <div class="impact-metric">
          <span class="impact-label">单转化均价 (CNY)</span>
          <div class="impact-money">
            <div>
              <span class="impact-key">AI 引用</span>
              <b :class="{ 'impact-good': Number(impact.aiAvgValuePerConversion) >= Number(impact.allAvgValuePerConversion) }">{{ formatMoney(impact.aiAvgValuePerConversion) }}</b>
            </div>
            <div>
              <span class="impact-key">全站</span>
              <b>{{ formatMoney(impact.allAvgValuePerConversion) }}</b>
            </div>
          </div>
          <span class="impact-hint">每次转化的平均价值对比</span>
        </div>
        <div class="impact-metric">
          <span class="impact-label">AI 转化占比</span>
          <b class="impact-big">{{ formatRate(impact.aiConversionShare) }}%</b>
          <span class="impact-hint">全部转化中由 AI 引用带来的比例</span>
        </div>
      </div>
    </section>

    <!-- ===== 趋势图 ===== -->
    <section class="panel">
      <div class="panel-head">
        <div>
          <h3>引流趋势</h3>
          <p>AI 引用带来的页面浏览、会话、转化与转化金额的日变化。</p>
        </div>
      </div>
      <div v-if="trend.some((t) => t.pageviews > 0 || t.conversions > 0)" class="chart-wrap">
        <VChart :option="chartOption" autoresize />
      </div>
      <div v-else class="panel-empty">
        暂无 AI 引用引流数据。在「内容创作」中发布文章后，将公开文章页埋点（已在落地页自动接入）即可开始采集，或在问答平台引用文章链接。
      </div>
    </section>

    <div class="grid-2col">
      <!-- ===== 平台来源 ===== -->
      <section class="panel">
        <div class="panel-head">
          <div>
            <h3>来源平台明细</h3>
            <p>按 AI 平台识别的会话来源分布与转化表现。</p>
          </div>
        </div>
        <div v-if="platforms.length === 0" class="panel-empty">暂无来源数据，AI 引用落地页访问后即可在此查看。</div>
        <table v-else class="data-table">
          <thead>
            <tr><th>平台</th><th>会话</th><th>浏览</th><th>转化</th><th>转化率</th><th>转化金额</th><th>占比</th></tr>
          </thead>
          <tbody>
            <tr v-for="item in platforms" :key="item.code">
              <td>
                <div class="platform-name">
                  <span :class="['dot', { ai: item.ai }]"></span>
                  <b>{{ item.name }}</b>
                  <span v-if="item.ai" class="tag tag-blue">AI</span>
                </div>
              </td>
              <td>{{ item.sessions }}</td>
              <td>{{ item.pageviews }}</td>
              <td>{{ item.conversions }}</td>
              <td>{{ formatRate(item.conversionRate) }}%</td>
              <td>
                <b v-if="Number(item.conversionValue) > 0" class="money-value">{{ formatMoney(item.conversionValue) }}</b>
                <span v-else class="muted">—</span>
              </td>
              <td>
                <div class="share-cell"><span :style="{ width: `${Math.min(item.share, 100)}%` }"></span></div>
                {{ formatRate(item.share) }}%
              </td>
            </tr>
          </tbody>
        </table>
      </section>

      <!-- ===== 引流落地页 TOP ===== -->
      <section class="panel">
        <div class="panel-head">
          <div>
            <h3>引流落地页 TOP</h3>
            <p>被 AI 引用后带来会话最多的文章页面。</p>
          </div>
        </div>
        <div v-if="topArticles.length === 0" class="panel-empty">暂无落地页数据，文章被 AI 引用访问后即可在此查看。</div>
        <table v-else class="data-table">
          <thead>
            <tr><th>文章</th><th>会话</th><th>浏览</th><th>转化</th></tr>
          </thead>
          <tbody>
            <tr v-for="article in topArticles" :key="`${article.articleId || 'site'}-${article.title}`">
              <td>
                <div class="article-cell">
                  <b :title="article.title">{{ article.title }}</b>
                  <span class="article-id">{{ article.articleId ? `#${article.articleId}` : '企业官网' }}</span>
                </div>
              </td>
              <td>{{ article.sessions }}</td>
              <td>{{ article.pageviews }}</td>
              <td><span :class="['tag', article.conversions > 0 ? 'tag-green' : 'tag-muted']">{{ article.conversions }}</span></td>
            </tr>
          </tbody>
        </table>
      </section>
    </div>

    <!-- ===== 转化归因漏斗 ===== -->
    <section class="panel">
      <div class="panel-head">
        <div>
          <h3>转化归因漏斗</h3>
          <p>AI 会话 → 页面浏览 → 转化 的链路转化率，衡量内容承接与转化承接效果。</p>
        </div>
      </div>
      <div v-if="funnel" class="funnel-wrap">
        <div class="funnel-stage" :style="{ width: funnelWidth(funnel.aiSessions) + '%' }">
          <div class="funnel-row">
            <span class="funnel-label">AI 会话</span>
            <b>{{ funnel.aiSessions }}</b>
          </div>
          <div class="funnel-bar"></div>
          <span class="funnel-rate">起点</span>
        </div>
        <div class="funnel-stage" :style="{ width: funnelWidth(funnel.aiPageviews) + '%' }">
          <div class="funnel-row">
            <span class="funnel-label">页面浏览</span>
            <b>{{ funnel.aiPageviews }}</b>
          </div>
          <div class="funnel-bar"></div>
          <span class="funnel-rate">浏览率 {{ funnelStepRate(funnel.aiSessions, funnel.aiPageviews) }}%</span>
        </div>
        <div class="funnel-stage" :style="{ width: funnelWidth(funnel.aiConversions) + '%' }">
          <div class="funnel-row">
            <span class="funnel-label">转化</span>
            <b>{{ funnel.aiConversions }}</b>
          </div>
          <div class="funnel-bar funnel-bar--conversion"></div>
          <span class="funnel-rate">会话转化率 {{ formatRate(funnel.aiConversionRate) }}%</span>
        </div>
      </div>
      <div v-else class="panel-empty">暂无归因数据，产生 AI 引用流量后即可在此查看。</div>
      <div v-if="funnel" class="funnel-compare">
        <span>全来源对比：{{ funnel.allSessions }} 会话 / {{ funnel.allPageviews }} 浏览 / {{ funnel.allConversions }} 转化 · 转化率 {{ formatRate(funnel.allConversionRate) }}%</span>
      </div>
    </section>

    <!-- ===== UTM 渠道归因 ===== -->
    <section class="panel">
      <div class="panel-head">
        <div>
          <h3>UTM 渠道归因</h3>
          <p>按 utm_source 分组衡量各投放渠道带来的会话、转化与归因金额，未携带 UTM 的流量归入「direct 直接访问」。</p>
        </div>
      </div>
      <div v-if="channels.length === 0" class="panel-empty">
        暂无渠道数据。在落地页 URL 中附加 utm_source / utm_medium 等参数（如 ?utm_source=ai_brand&utm_campaign=q2）后即可按渠道归因。
      </div>
      <table v-else class="data-table">
        <thead>
          <tr><th>渠道</th><th>会话</th><th>转化</th><th>转化率</th><th>归因金额 (CNY)</th></tr>
        </thead>
        <tbody>
          <tr v-for="item in channels" :key="item.channel">
            <td>
              <div class="channel-cell">
                <b :title="item.channel">{{ item.channel }}</b>
              </div>
            </td>
            <td>{{ item.sessions }}</td>
            <td><span :class="['tag', item.conversions > 0 ? 'tag-green' : 'tag-muted']">{{ item.conversions }}</span></td>
            <td>{{ channelRate(item) }}%</td>
            <td>
              <b v-if="Number(item.conversionValue) > 0" class="money-value">{{ formatMoney(item.conversionValue) }}</b>
              <span v-else class="muted">—</span>
            </td>
          </tr>
        </tbody>
      </table>
    </section>

    <div class="grid-2col">
      <!-- ===== 关键词归因 ===== -->
      <section class="panel">
        <div class="panel-head">
          <div>
            <h3>关键词转化归因</h3>
            <p>用户在 AI 引擎中的提问（≈文章关键词）带来落地页访问后的转化表现，帮您定位高价值问题。</p>
          </div>
        </div>
        <div v-if="keywords.length === 0" class="panel-empty">
          暂无关键词归因数据。为文章配置关键词后，AI 引用流量即可归因到具体问题。
        </div>
        <table v-else class="data-table">
          <thead>
            <tr><th>关键词</th><th>AI 会话</th><th>总会话</th><th>浏览</th><th>转化</th><th>转化率</th><th>转化金额</th><th>主要来源</th></tr>
          </thead>
          <tbody>
            <tr v-for="item in keywords" :key="item.keyword">
              <td>
                <div class="keyword-cell">
                  <b :title="item.keyword">{{ item.keyword }}</b>
                </div>
              </td>
              <td>{{ item.aiSessions }}</td>
              <td>{{ item.sessions }}</td>
              <td>{{ item.pageviews }}</td>
              <td><span :class="['tag', item.conversions > 0 ? 'tag-green' : 'tag-muted']">{{ item.conversions }}</span></td>
              <td><b class="rate-num">{{ formatRate(item.conversionRate) }}%</b></td>
              <td>
                <b v-if="Number(item.conversionValue) > 0" class="money-value">{{ formatMoney(item.conversionValue) }}</b>
                <span v-else class="muted">—</span>
              </td>
              <td>
                <span v-if="item.platformCode" class="platform-source">
                  <span class="source-dot" :class="'sd-' + item.platformCode"></span>
                  {{ item.platformName }}
                </span>
                <span v-else class="muted">—</span>
              </td>
            </tr>
          </tbody>
        </table>
      </section>

      <!-- ===== 转化明细 ===== -->
      <section class="panel">
        <div class="panel-head">
          <div>
            <h3>转化明细</h3>
            <p>最近发生的转化事件，可追溯来源平台与落地入口。</p>
          </div>
        </div>
        <div v-if="conversions.length === 0" class="panel-empty">暂无转化事件，落地页产生 CTA/咨询意向转化后即可在此查看。</div>
        <table v-else class="data-table">
          <thead>
            <tr><th>时间</th><th>平台</th><th>事件</th><th>价值</th><th>文章</th><th>入口</th></tr>
          </thead>
          <tbody>
            <tr v-for="evt in conversions" :key="evt.id">
              <td class="nowrap muted">{{ evt.occurredAt }}</td>
              <td>
                <div class="platform-name">
                  <span :class="['dot', { ai: evt.ai }]"></span>
                  <b>{{ evt.platformName }}</b>
                </div>
              </td>
              <td>{{ evt.eventName }}</td>
              <td class="nowrap">
                <b v-if="Number(evt.eventValue) > 0" class="money-value">{{ evt.currency }} {{ formatAmount(evt.eventValue) }}</b>
                <span v-else class="muted">—</span>
              </td>
              <td>
                <div class="article-cell">
                  <b :title="evt.articleTitle">{{ evt.articleTitle }}</b>
                  <span v-if="evt.articleId" class="article-id">#{{ evt.articleId }}</span>
                </div>
              </td>
              <td class="path-cell" :title="evt.entryPath">{{ evt.entryPath || '—' }}</td>
            </tr>
          </tbody>
        </table>
      </section>
    </div>

    <!-- ===== 数据订阅 ===== -->
    <section class="panel digest-panel">
      <div class="panel-head">
        <div>
          <h3>数据订阅 · 摘要自动发送</h3>
          <p>开启后系统会按所选频率，把 AI 流量摘要（会话 / 转化 / 金额 / 平台亮点）发送到收件邮箱，无需每天登录查看。</p>
        </div>
      </div>
      <div v-if="digestLoading" class="panel-empty">正在读取订阅状态...</div>
      <div v-else class="digest-form">
        <div class="digest-row">
          <div class="digest-field">
            <label>订阅摘要</label>
            <el-switch
              v-model="digest.enabled"
              inline-prompt
              active-text="开"
              inactive-text="关"
              @change="saveDigestSetting"
            />
          </div>
          <div class="digest-field">
            <label>发送频率</label>
            <el-radio-group
              v-model="digest.frequency"
              :disabled="!digest.enabled"
              @change="saveDigestSetting"
            >
              <el-radio-button value="DAILY">日报</el-radio-button>
              <el-radio-button value="WEEKLY">周报</el-radio-button>
            </el-radio-group>
          </div>
          <div class="digest-field digest-field--grow">
            <label>收件邮箱</label>
            <el-input
              v-model="digest.email"
              placeholder="用于接收摘要邮件（留空则使用通知设置中的邮箱）"
              :disabled="!digest.enabled"
              @change="saveDigestSetting"
            />
          </div>
          <div class="digest-field digest-field--actions">
            <label>&nbsp;</label>
            <el-button
              type="primary"
              plain
              :loading="digestTesting"
              :disabled="!digest.enabled"
              @click="handleSendDigestTest"
            >
              发送测试
            </el-button>
          </div>
        </div>
        <p class="digest-tip">
          摘要通过「系统设置 → 通知设置」中配置的 SMTP 发件账号发送；测试邮件立即发送，正式摘要按频率定时发送。
        </p>
      </div>
    </section>
  </main>
</template>

<script setup lang="ts">
import { computed, onMounted, onUnmounted, ref } from 'vue'
import VChart from 'vue-echarts'
import { use } from 'echarts/core'
import { CanvasRenderer } from 'echarts/renderers'
import { LineChart, BarChart } from 'echarts/charts'
import { GridComponent, TooltipComponent, LegendComponent } from 'echarts/components'
import {
  createAttributionSite,
  deleteAttributionSite,
  getReferralAttribution,
  getReferralDigestSetting,
  getReferralOverview,
  listAttributionSites,
  sendReferralDigestTest,
  updateReferralDigestSetting,
  verifyAttributionSite,
  type AttributionSite,
  type AttributionChannelItem,
  type AttributionFunnel,
  type AttributionKeywordItem,
  type ConversionEventItem,
  type ReferralDigestSetting,
  type ReferralImpact,
  type ReferralOverview
} from '@/api/referral'
import { notifyError } from '@/utils/feedback'
import { ElMessage, ElMessageBox } from 'element-plus'

use([CanvasRenderer, LineChart, BarChart, GridComponent, TooltipComponent, LegendComponent])

const timeRanges = [7, 30, 90] as const
const days = ref<number>(30)
const overview = ref<ReferralOverview | null>(null)
const attribution = ref<{
  funnel: AttributionFunnel | null
  channels: AttributionChannelItem[]
  keywords: AttributionKeywordItem[]
  conversions: ConversionEventItem[]
}>({ funnel: null, channels: [], keywords: [], conversions: [] })
const sites = ref<AttributionSite[]>([])
const siteDomain = ref('')
const siteLoading = ref(false)
const creatingSite = ref(false)
const verifyingSiteId = ref<number | null>(null)
let siteCheckTimer: ReturnType<typeof setInterval> | null = null

// ─── 摘要订阅（日报/周报） ─────────────────────────────
const digest = ref<ReferralDigestSetting>({ enabled: false, frequency: 'WEEKLY', email: null })
const digestLoading = ref(false)
const digestSaving = ref(false)
const digestTesting = ref(false)

const totals = computed(() => overview.value?.totals ?? {
  sessions: 0,
  aiSessions: 0,
  pageviews: 0,
  conversions: 0,
  conversionRate: 0,
  conversionValue: 0
})
const impact = computed<ReferralImpact | null>(() => overview.value?.impact ?? null)
const platforms = computed(() => overview.value?.platforms ?? [])
const trend = computed(() => overview.value?.trend ?? [])
const topArticles = computed(() => overview.value?.topArticles ?? [])

/** 智能摘要解读：把复杂指标翻译成一句话结论 */
const smartSummary = computed(() => {
  const t = totals.value
  const im = impact.value
  if (!t.sessions) {
    return {
      tone: 'muted' as const,
      title: '还没有 AI 引用数据',
      desc: '内容被 AI 引用后，会话、转化与金额会自动出现在这里，无需任何配置。'
    }
  }
  const aiRate = Number(t.aiSessions ? (t.conversions / t.aiSessions) * 100 : 0)
  const allRate = Number(t.conversionRate || 0)
  const aiBetter = im ? Number(im.aiConversionRate) >= Number(im.allConversionRate) : aiRate >= allRate
  const topPlatform = [...platforms.value].sort((a, b) => b.sessions - a.sessions)[0]
  const money = Number(t.conversionValue || 0)
  const parts: string[] = []
  if (aiBetter) {
    parts.push('AI 引用的转化率高于全站，说明 GEO 内容正在高效带来有效客户')
  } else {
    parts.push('AI 引用的转化率低于全站，可优化落地页的 CTA 与内容承接')
  }
  if (topPlatform && topPlatform.sessions > 0) {
    parts.push(`主要流量来自 ${topPlatform.name}（${topPlatform.sessions} 次会话）`)
  }
  if (money > 0) {
    parts.push(`已归因金额 ${formatMoney(money)}`)
  }
  return {
    tone: aiBetter ? 'good' : ('warn' as const),
    title: aiBetter ? 'AI 流量表现良好' : 'AI 流量还有优化空间',
    desc: parts.join('，') + '。'
  }
})

function formatRate(value?: number) {
  return Number(value || 0).toFixed(2)
}

function formatAmount(value?: number) {
  return Number(value || 0).toLocaleString('zh-CN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })
}

function formatMoney(value?: number) {
  return `¥${formatAmount(value)}`
}

function rateBarWidth(value: number, base: number) {
  if (!base || !value) return 0
  return Math.min(100, Math.round((value / base) * 100))
}

const chartOption = computed(() => ({
  animationDuration: 520,
  grid: { top: 28, right: 18, bottom: 26, left: 9, containLabel: true },
  tooltip: {
    trigger: 'axis',
    backgroundColor: 'rgba(255,255,255,0.98)',
    borderColor: '#dfe4ee',
    textStyle: { color: '#374151' }
  },
  legend: { top: 0, data: ['页面浏览', '转化', '会话', '转化金额'] },
  xAxis: {
    type: 'category',
    data: trend.value.map((item) => item.date.slice(5)),
    axisLine: { lineStyle: { color: '#e4e9f2' } },
    axisTick: { show: false },
    axisLabel: { color: '#8490a4' }
  },
  yAxis: [
    {
      type: 'value',
      minInterval: 1,
      splitLine: { lineStyle: { color: '#edf0f5' } },
      axisLabel: { color: '#8490a4' }
    },
    {
      type: 'value',
      minInterval: 1,
      splitLine: { show: false },
      axisLabel: { color: '#c2410c' }
    }
  ],
  series: [
    {
      name: '页面浏览',
      type: 'bar',
      data: trend.value.map((item) => item.pageviews),
      itemStyle: { color: '#4f7cff', borderRadius: [4, 4, 0, 0] },
      barMaxWidth: 22
    },
    {
      name: '转化',
      type: 'line',
      data: trend.value.map((item) => item.conversions),
      smooth: true,
      symbolSize: 6,
      itemStyle: { color: '#059669' },
      lineStyle: { width: 2 }
    },
    {
      name: '会话',
      type: 'line',
      data: trend.value.map((item) => item.sessions),
      smooth: true,
      symbolSize: 6,
      itemStyle: { color: '#f59e0b' },
      lineStyle: { width: 2, type: 'dashed' }
    },
    {
      name: '转化金额',
      type: 'line',
      yAxisIndex: 1,
      data: trend.value.map((item) => Number(item.conversionValue || 0)),
      smooth: true,
      symbolSize: 5,
      itemStyle: { color: '#c2410c' },
      lineStyle: { width: 1.5, type: 'dotted' }
    }
  ]
}))

async function loadOverview(range?: number) {
  if (range) days.value = range
  try {
    overview.value = await getReferralOverview(days.value)
  } catch (error) {
    notifyError(error, '加载 AI 引用引流数据失败')
  }
  try {
    const data = await getReferralAttribution(days.value)
    attribution.value = {
      funnel: data.funnel,
      channels: data.channels,
      keywords: data.keywords,
      conversions: data.conversions
    }
  } catch (error) {
    notifyError(error, '加载归因报表数据失败')
  }
}

async function loadSites() {
  siteLoading.value = true
  try {
    sites.value = await listAttributionSites()
  } catch (error) {
    notifyError(error, '读取官网接入状态失败')
  } finally {
    siteLoading.value = false
  }
}

async function handleCreateSite() {
  if (!siteDomain.value.trim()) return ElMessage.warning('请先输入企业官网域名')
  creatingSite.value = true
  try {
    const site = await createAttributionSite(siteDomain.value.trim())
    if (!sites.value.some((item) => item.id === site.id)) sites.value.unshift(site)
    siteDomain.value = ''
    ElMessage.success('接入代码已生成，请安装到官网公共模板')
  } catch (error) {
    notifyError(error, '生成接入代码失败')
  } finally {
    creatingSite.value = false
  }
}

function trackerSnippet(site: AttributionSite) {
  return `<script async src="${window.location.origin}/api/v1/public/analytics/referral/tracker.js" data-site-key="${site.siteKey}"><\/script>`
}

async function copySnippet(site: AttributionSite) {
  try {
    await navigator.clipboard.writeText(trackerSnippet(site))
    ElMessage.success('接入代码已复制')
  } catch {
    ElMessage.error('复制失败，请手动选择代码复制')
  }
}

async function handleDeleteSite(site: AttributionSite) {
  try {
    await ElMessageBox.confirm(`确认移除 ${site.domain} 的归因接入吗？`, '移除官网', { type: 'warning' })
    await deleteAttributionSite(site.id)
    sites.value = sites.value.filter((item) => item.id !== site.id)
    ElMessage.success('官网接入已移除')
  } catch (error: any) {
    if (error !== 'cancel' && error !== 'close') notifyError(error, '移除官网失败')
  }
}

/** 立即验证：探测官网是否已产生归因事件 */
async function handleVerifySite(site: AttributionSite) {
  verifyingSiteId.value = site.id
  try {
    const result = await verifyAttributionSite(site.id)
    const index = sites.value.findIndex((item) => item.id === site.id)
    if (index >= 0) {
      sites.value[index] = { ...sites.value[index], installed: result.installed, lastEventAt: result.lastEventAt, lastEventType: result.lastEventType, status: result.status as AttributionSite['status'] }
    }
    if (result.installed) {
      ElMessage.success('检测到归因事件，接入已生效')
    } else {
      ElMessage.info('暂未检测到访问事件，请确认代码已发布到官网后稍后再试')
    }
  } catch (error) {
    notifyError(error, '验证失败')
  } finally {
    verifyingSiteId.value = null
  }
}

// ─── 摘要订阅（日报/周报） ─────────────────────────────
async function loadDigestSetting() {
  digestLoading.value = true
  try {
    digest.value = await getReferralDigestSetting()
  } catch (error) {
    notifyError(error, '读取摘要订阅设置失败')
  } finally {
    digestLoading.value = false
  }
}

async function saveDigestSetting() {
  digestSaving.value = true
  try {
    digest.value = await updateReferralDigestSetting({
      enabled: digest.value.enabled,
      frequency: digest.value.frequency,
      email: digest.value.email
    })
    ElMessage.success(digest.value.enabled ? '已订阅 AI 流量归因摘要' : '已取消摘要订阅')
  } catch (error) {
    notifyError(error, '保存订阅设置失败')
  } finally {
    digestSaving.value = false
  }
}

async function handleSendDigestTest() {
  digestTesting.value = true
  try {
    await sendReferralDigestTest()
    ElMessage.success('测试摘要邮件已发送，请查收收件箱')
  } catch (error) {
    notifyError(error, '发送测试邮件失败')
  } finally {
    digestTesting.value = false
  }
}

function formatSiteTime(value: string) {
  return value ? value.replace('T', ' ').slice(0, 16) : ''
}

onMounted(() => {
  loadOverview()
  loadSites()
  loadDigestSetting()
  siteCheckTimer = setInterval(() => {
    if (sites.value.some((item) => !item.installed)) loadSites()
  }, 10000)
})

onUnmounted(() => {
  if (siteCheckTimer) clearInterval(siteCheckTimer)
})

const funnel = computed(() => attribution.value.funnel)
const channels = computed(() => attribution.value.channels)
const keywords = computed(() => attribution.value.keywords)
const conversions = computed(() => attribution.value.conversions)

function funnelStepRate(prev: number, curr: number) {
  if (!prev) return 0
  return Number((curr / prev) * 100).toFixed(1)
}

function funnelWidth(value: number) {
  if (!funnel.value || !funnel.value.aiSessions) return 100
  return Math.max(18, Math.round((value / funnel.value.aiSessions) * 100))
}

function channelRate(item: AttributionChannelItem) {
  if (!item.sessions) return '0.00'
  return Number((item.conversions / item.sessions) * 100).toFixed(2)
}
</script>

<style scoped>
.integration-panel {
  position: relative; margin-bottom: 18px; padding: 24px; overflow: hidden;
  border: 1px solid rgba(62, 187, 158, .22); border-radius: 20px;
  background: radial-gradient(circle at 92% 5%, rgba(74, 226, 190, .16), transparent 30%), linear-gradient(135deg, #071f29, #0a4141 64%, #0a5f54);
  box-shadow: 0 26px 55px -35px rgba(3, 59, 61, .85); color: #fff;
}
.integration-head { display: flex; justify-content: space-between; gap: 24px; align-items: flex-start; }
.integration-kicker { color: #73e7cb; font-size: 9px; font-weight: 850; letter-spacing: .15em; }
.integration-head h2 { margin: 7px 0 5px; font-size: 23px; letter-spacing: -.035em; }
.integration-head p { margin: 0; color: rgba(232, 255, 249, .62); font-size: 12px; }
.integration-health { display: inline-flex; align-items: center; gap: 7px; padding: 7px 10px; border: 1px solid rgba(255,255,255,.12); border-radius: 999px; color: rgba(255,255,255,.62); background: rgba(255,255,255,.05); font-size: 10px; white-space: nowrap; }
.integration-health i,.site-status i { width: 6px; height: 6px; border-radius: 50%; background: #9ca9aa; }
.integration-health.active { color: #9af3dc; }.integration-health.active i,.site-status.active i { background: #58e0bd; box-shadow: 0 0 9px #58e0bd; }
.integration-steps { display: flex; align-items: center; gap: 14px; margin: 20px 0; padding: 15px; border: 1px solid rgba(255,255,255,.09); border-radius: 15px; background: rgba(255,255,255,.045); }
.integration-steps > div { min-width: 0; flex: 1; display: flex; align-items: center; gap: 9px; }
.integration-steps > div b { width: 30px; height: 30px; flex: 0 0 30px; display: grid; place-items: center; border-radius: 9px; color: #81e9d0; background: rgba(86,220,188,.11); font-size: 9px; }
.integration-steps span,.integration-steps strong,.integration-steps small { display: block; }.integration-steps strong { font-size: 11px; }.integration-steps small { margin-top: 2px; color: rgba(225,247,242,.44); font-size: 8px; }.integration-steps > i { color: rgba(255,255,255,.2); font-style: normal; }
.site-create { display: grid; grid-template-columns: minmax(0,1fr) auto; gap: 10px; }.site-create :deep(.el-input__wrapper) { background: rgba(255,255,255,.96); }.site-create :deep(.el-button) { min-width: 138px; }
.integration-loading { padding: 20px; color: rgba(255,255,255,.55); text-align: center; font-size: 11px; }
.site-list { display: grid; gap: 10px; margin-top: 14px; }.site-card { padding: 14px; border: 1px solid rgba(255,255,255,.1); border-radius: 15px; background: rgba(255,255,255,.07); backdrop-filter: blur(10px); }
.site-card__top { display: flex; align-items: center; gap: 10px; }.site-logo { width: 34px; height: 34px; display: grid; place-items: center; border-radius: 10px; color: #073f3a; background: #8cebd5; font-weight: 850; }.site-card__top > span:nth-child(2) { min-width: 0; flex: 1; }.site-card__top strong,.site-card__top small { display: block; }.site-card__top strong { overflow: hidden; font-size: 12px; text-overflow: ellipsis; }.site-card__top small { margin-top: 3px; color: rgba(255,255,255,.4); font-size: 8px; }
.site-status { display: inline-flex; align-items: center; gap: 6px; color: rgba(255,255,255,.5); font-size: 9px; }.site-status.active { color: #8eead3; }
.snippet-row { display: grid; grid-template-columns: minmax(0,1fr) auto; gap: 8px; margin-top: 11px; }.snippet-row code { padding: 10px 11px; overflow: auto; border: 1px solid rgba(255,255,255,.08); border-radius: 10px; color: #a9ded2; background: rgba(1,17,22,.38); font-size: 9px; white-space: nowrap; }
.site-card__foot { display: flex; justify-content: space-between; gap: 12px; margin-top: 9px; color: rgba(255,255,255,.44); font-size: 9px; }
.site-card__foot button { border: 0; color: rgba(255,176,168,.72); background: none; cursor: pointer; }
.site-card__foot button:disabled { opacity: .5; cursor: default; }
.site-actions { display: flex; align-items: center; gap: 10px; flex-shrink: 0; }
.site-actions .verify-btn { padding: 4px 10px; border: 1px solid rgba(141,235,212,.4); border-radius: 7px; color: #8cebd5; background: rgba(141,235,212,.1); }
.site-actions .verify-btn:hover:not(:disabled) { background: rgba(141,235,212,.2); }
.integration-head p .hl { padding: 0 4px; border-radius: 4px; color: #071f29; background: #8cebd5; }
/* ===== 智能摘要解读 ===== */
.smart-summary {
  display: flex; align-items: flex-start; gap: 14px;
  margin-bottom: 18px; padding: 18px 20px;
  border: 1px solid #e8edf5; border-radius: 14px; background: #fff;
}
.smart-summary__icon { width: 42px; height: 42px; flex: 0 0 42px; display: grid; place-items: center; border-radius: 12px; }
.smart-summary__body { min-width: 0; }
.smart-summary__kicker { color: #94a3b8; font-size: 9px; font-weight: 850; letter-spacing: .15em; }
.smart-summary__body h3 { margin: 4px 0 3px; font-size: 15px; }
.smart-summary__body p { margin: 0; color: #64748b; font-size: 13px; line-height: 1.7; }
.smart-summary.tone-good .smart-summary__icon { color: #047857; background: #ecfdf5; }
.smart-summary.tone-good .smart-summary__body h3 { color: #047857; }
.smart-summary.tone-warn .smart-summary__icon { color: #c2410c; background: #fff7ed; }
.smart-summary.tone-warn .smart-summary__body h3 { color: #c2410c; }
.smart-summary.tone-muted .smart-summary__icon { color: #64748b; background: #f1f5f9; }
.smart-summary.tone-muted .smart-summary__body h3 { color: #334155; }
/* ===== 数据订阅 ===== */
.digest-form { display: flex; flex-direction: column; gap: 10px; }
.digest-row { display: flex; align-items: flex-end; gap: 22px; flex-wrap: wrap; }
.digest-field { display: flex; flex-direction: column; gap: 7px; }
.digest-field label { color: #64748b; font-size: 12px; font-weight: 600; }
.digest-field--grow { flex: 1 1 240px; }
.digest-field--grow :deep(.el-input) { max-width: 320px; }
.digest-field--actions { flex-shrink: 0; }
.digest-tip { margin: 2px 0 0; color: #94a3b8; font-size: 12px; }
.page-header {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  gap: 16px;
  margin-bottom: 20px;
}
.header-text h1 { margin: 0 0 4px; font-size: 22px; }
.subtitle { margin: 0; color: var(--muted, #64748b); font-size: 13px; }
.header-actions { display: flex; align-items: center; gap: 12px; }
.range-switch { display: flex; gap: 4px; padding: 4px; background: #f1f5f9; border-radius: 10px; }
.range-switch button {
  border: none; background: transparent; color: #64748b;
  padding: 6px 12px; border-radius: 8px; cursor: pointer; font: inherit; font-size: 13px;
}
.range-switch button.is-active { background: #fff; color: #1e293b; font-weight: 600; box-shadow: 0 1px 3px rgba(0,0,0,0.08); }

.stats-row { display: grid; grid-template-columns: repeat(auto-fit, minmax(190px, 1fr)); gap: 14px; margin-bottom: 18px; }
.stat-card {
  display: flex; align-items: center; gap: 12px;
  background: #fff; border: 1px solid #e8edf5; border-radius: 14px; padding: 16px;
}
.stat-icon-wrap { width: 44px; height: 44px; border-radius: 12px; display: grid; place-items: center; flex-shrink: 0; }
.stat-body { display: flex; flex-direction: column; gap: 2px; }
.stat-label { color: #94a3b8; font-size: 12px; }
.stat-value { font-size: 22px; font-weight: 700; color: #1e293b; }
.stat-value.green { color: #059669; }
.stat-value.red { color: #dc2626; }
.stat-value.indigo { color: #4338ca; }
.stat-value.money { color: #c2410c; font-size: 20px; }
.stat-hint { color: #94a3b8; font-size: 11px; }

.panel { background: #fff; border: 1px solid #e8edf5; border-radius: 14px; padding: 18px; margin-bottom: 18px; }
.panel-head { display: flex; justify-content: space-between; align-items: flex-start; margin-bottom: 14px; }
.panel-head h3 { margin: 0 0 3px; font-size: 16px; }
.panel-head p { margin: 0; color: #94a3b8; font-size: 12px; }
.chart-wrap { height: 260px; }
.panel-empty { padding: 28px; text-align: center; color: #94a3b8; background: #fafbfc; border-radius: 10px; font-size: 13px; }

.grid-2col { display: grid; grid-template-columns: 1fr 1fr; gap: 18px; }

.data-table { width: 100%; border-collapse: collapse; font-size: 13px; }
.data-table th, .data-table td { padding: 11px 12px; border-bottom: 1px solid #edf0f5; text-align: left; }
.data-table th { color: #8490a4; font-weight: 500; background: #fafbfc; }

.platform-name { display: flex; align-items: center; gap: 8px; }
.platform-name b { color: #1e293b; }
.dot { width: 8px; height: 8px; border-radius: 50%; background: #94a3b8; }
.dot.ai { background: #4f7cff; box-shadow: 0 0 0 3px #eef2ff; }
.tag { display: inline-block; padding: 3px 8px; border-radius: 999px; font-size: 11px; }
.tag-blue { color: #2563eb; background: #eff6ff; }
.tag-green { color: #047857; background: #ecfdf5; }
.tag-muted { color: #64748b; background: #f1f5f9; }
.share-cell { display: inline-block; width: 60px; height: 5px; margin-right: 8px; border-radius: 5px; background: #e8edf5; vertical-align: middle; overflow: hidden; }
.share-cell span { display: block; height: 100%; background: #4f7cff; }

.article-cell b { display: block; max-width: 260px; color: #1e293b; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.article-id { color: #94a3b8; font-size: 11px; }

/* ===== 转化归因 ===== */
.funnel-wrap { display: flex; flex-direction: column; gap: 14px; padding: 8px 0; }
.funnel-stage { display: flex; flex-direction: column; gap: 6px; transition: width 0.4s ease; }
.funnel-row { display: flex; justify-content: space-between; align-items: baseline; }
.funnel-label { color: #64748b; font-size: 13px; }
.funnel-row b { font-size: 18px; color: #1e293b; }
.funnel-bar { height: 10px; border-radius: 6px; background: linear-gradient(90deg, #4f7cff, #8b5cf6); }
.funnel-bar--conversion { background: linear-gradient(90deg, #059669, #10b981); }
.funnel-rate { color: #94a3b8; font-size: 12px; }
.funnel-compare { margin-top: 16px; padding: 10px 14px; background: #f8fafc; border-radius: 10px; color: #64748b; font-size: 12px; }
.keyword-cell b { display: block; max-width: 220px; color: #1e293b; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.channel-cell { display: flex; align-items: center; gap: 8px; }
.channel-cell b { display: block; max-width: 220px; color: #1e293b; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.rate-num { color: #059669; font-size: 13px; }
.nowrap { white-space: nowrap; }
.muted { color: #94a3b8; }
.path-cell { max-width: 180px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; color: #64748b; font-size: 12px; }
.money-value { color: #c2410c; font-size: 12px; }

/* ===== AI 影响力洞察 ===== */
.impact-grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 14px;
}
.impact-metric {
  padding: 16px;
  border: 1px solid #eef2f7;
  border-radius: 14px;
  background: #fafbfc;
}
.impact-label { display: block; font-size: 12px; color: #64748b; font-weight: 700; margin-bottom: 10px; }
.impact-bars { display: flex; flex-direction: column; gap: 8px; margin-bottom: 8px; }
.impact-bar-row { display: flex; align-items: center; gap: 8px; }
.impact-key { flex: 0 0 52px; font-size: 11px; color: #94a3b8; }
.impact-bar-track { flex: 1; height: 8px; border-radius: 6px; background: #e8edf5; overflow: hidden; }
.impact-bar { height: 100%; border-radius: 6px; background: linear-gradient(90deg, #4f7cff, #8b5cf6); transition: width 0.4s ease; }
.impact-bar--all { background: linear-gradient(90deg, #94a3b8, #cbd5e1); }
.impact-bar-row b { font-size: 12px; min-width: 48px; text-align: right; color: #1e293b; }
.impact-bar-row b.impact-good { color: #059669; }
.impact-money { display: flex; flex-direction: column; gap: 8px; margin-bottom: 8px; }
.impact-money > div { display: flex; justify-content: space-between; align-items: baseline; }
.impact-money .impact-key { flex: 0 0 52px; }
.impact-money b { font-size: 15px; color: #c2410c; }
.impact-money b.impact-good { color: #059669; }
.impact-big { display: block; font-size: 34px; line-height: 1.1; color: #4338ca; margin-bottom: 6px; }
.impact-hint { display: block; font-size: 11px; color: #94a3b8; }
.platform-source { display: inline-flex; align-items: center; gap: 6px; font-size: 12px; color: #475569; white-space: nowrap; }
.source-dot { width: 8px; height: 8px; border-radius: 50%; background: #94a3b8; }
.sd-deepseek { background: #0d9488; }
.sd-doubao { background: #f43f5e; }
.sd-qwen { background: #6366f1; }
.sd-kimi { background: #0891b2; }
.sd-baidu { background: #2563eb; }
.sd-hunyuan { background: #7c3aed; }
.sd-chatgpt { background: #10a37f; }
.sd-gemini { background: #8b5cf6; }
.sd-perplexity { background: #475569; }
.sd-claude { background: #d97706; }
.sd-copilot { background: #334155; }
.sd-meta_ai { background: #0ea5e9; }
.sd-grok { background: #1f2937; }
.sd-zhipu { background: #14b8a6; }
@media (max-width: 1100px) {
  .impact-grid { grid-template-columns: repeat(2, 1fr); }
}

@media (max-width: 1100px) {
  .stats-row { grid-template-columns: repeat(2, 1fr); }
  .grid-2col { grid-template-columns: 1fr; }
}
@media (max-width: 640px) {
  .page-header { flex-direction: column; }
  .stats-row { grid-template-columns: 1fr; }
  .integration-head { flex-direction: column; }.integration-steps { align-items: stretch; flex-direction: column; }.integration-steps > i { display: none; }.site-create,.snippet-row { grid-template-columns: 1fr; }.site-card__foot { flex-direction: column; }
}
</style>
