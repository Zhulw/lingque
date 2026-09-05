-- 个人号发布助手：仅保存一次性配对凭据和状态，不保存平台密码、Cookie 或浏览器会话。
CREATE TABLE IF NOT EXISTS omnichannel_assistant_pairing (
    pairing_id VARCHAR(80) PRIMARY KEY,
    tenant_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    account_id BIGINT NOT NULL REFERENCES omnichannel_account(id) ON DELETE CASCADE,
    platform VARCHAR(32) NOT NULL REFERENCES omnichannel_platform_config(platform),
    pairing_token_hash VARCHAR(128) NOT NULL UNIQUE,
    status VARCHAR(32) NOT NULL DEFAULT 'WAITING',
    official_url TEXT NOT NULL,
    expires_at TIMESTAMPTZ NOT NULL,
    claimed_at TIMESTAMPTZ,
    last_error VARCHAR(500),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE INDEX IF NOT EXISTS idx_omnichannel_assistant_pairing_tenant
    ON omnichannel_assistant_pairing(tenant_id, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_omnichannel_assistant_pairing_account
    ON omnichannel_assistant_pairing(account_id, status);

-- 今日头条下线并由快手替代；保留旧配置和历史任务以保证数据可追溯。
INSERT INTO omnichannel_platform_config
    (platform, display_name, enabled, capability, capability_note, docs_url, auth_url, token_url,
     api_base_url, scopes, max_accounts_per_tenant)
VALUES
    ('KUAISHOU', '快手', TRUE, 'ASSISTED',
     '个人号使用本地发布助手登录快手创作者中心，内容由你确认后发布；平台会话只保留在本机。',
     'https://open.kuaishou.com/platform/openApi?menu=12', NULL, NULL, NULL, NULL, 5)
ON CONFLICT (platform) DO UPDATE SET
    display_name=EXCLUDED.display_name,
    enabled=TRUE,
    capability='ASSISTED',
    capability_note=EXCLUDED.capability_note,
    docs_url=EXCLUDED.docs_url,
    updated_at=NOW();

UPDATE omnichannel_platform_config
SET enabled=FALSE,
    capability='ASSISTED',
    capability_note='今日头条已下线，历史任务仍可查询；新任务请使用快手。',
    updated_at=NOW()
WHERE platform='TOUTIAO';

UPDATE omnichannel_platform_config
SET enabled=TRUE,
    capability='ASSISTED',
    capability_note='个人号使用本地发布助手登录抖音创作者中心，内容由你确认后发布；平台会话只保留在本机。',
    docs_url='https://creator.douyin.com/',
    updated_at=NOW()
WHERE platform='DOUYIN';

UPDATE omnichannel_platform_config
SET capability_note='个人号使用本地发布助手登录小红书创作者中心，内容由你确认后发布；平台会话只保留在本机。',
    docs_url='https://creator.xiaohongshu.com/',
    updated_at=NOW()
WHERE platform='XIAOHONGSHU';
