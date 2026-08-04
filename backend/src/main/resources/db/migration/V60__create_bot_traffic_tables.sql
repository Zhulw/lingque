-- Bot/CDN 流量识别与转化归因
-- site_page：租户登记站点页面，用于按页归属 Bot 访问与转化
CREATE TABLE IF NOT EXISTS site_page (
    id            BIGINT PRIMARY KEY,
    tenant_id     BIGINT NOT NULL,
    title         VARCHAR(200),
    url           VARCHAR(1000) NOT NULL,
    url_path      VARCHAR(500),
    is_conversion BOOLEAN NOT NULL DEFAULT FALSE,
    is_active     BOOLEAN NOT NULL DEFAULT TRUE,
    created_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    deleted       INT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_site_page_tenant
    ON site_page (tenant_id, deleted);

CREATE INDEX IF NOT EXISTS idx_site_page_active
    ON site_page (tenant_id, is_active);

-- bot_traffic_event：每次识别为 Bot 的访问/转化一条记录
CREATE TABLE IF NOT EXISTS bot_traffic_event (
    id           BIGINT PRIMARY KEY,
    tenant_id    BIGINT NOT NULL,
    page_id      BIGINT,
    page_url     VARCHAR(1000),
    bot_name     VARCHAR(64) NOT NULL DEFAULT 'unknown',
    bot_category VARCHAR(32) NOT NULL DEFAULT 'other',
    bot_label    VARCHAR(64),
    event_type   VARCHAR(16) NOT NULL DEFAULT 'pageview',
    path         VARCHAR(500),
    referer      VARCHAR(500),
    user_agent   VARCHAR(500),
    ip           VARCHAR(64),
    status_code  INT,
    created_at   TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_bot_traffic_tenant_date
    ON bot_traffic_event (tenant_id, created_at);

CREATE INDEX IF NOT EXISTS idx_bot_traffic_tenant_bot
    ON bot_traffic_event (tenant_id, bot_name);

CREATE INDEX IF NOT EXISTS idx_bot_traffic_page
    ON bot_traffic_event (page_id);
