ALTER TABLE acquisition_platform_template
    ADD COLUMN IF NOT EXISTS token_method VARCHAR(8) NOT NULL DEFAULT 'POST',
    ADD COLUMN IF NOT EXISTS official_doc_url VARCHAR(1000),
    ADD COLUMN IF NOT EXISTS integration_note VARCHAR(1000);

UPDATE acquisition_platform_template SET
    enabled = TRUE,
    authorization_url = 'https://open.douyin.com/platform/oauth/connect/',
    token_url = 'https://open.douyin.com/oauth/access_token/',
    token_method = 'GET', scopes = 'user_info',
    client_id_parameter = 'client_key', client_secret_parameter = 'client_secret',
    access_token_field = 'data.access_token', refresh_token_field = 'data.refresh_token',
    expires_in_field = 'data.expires_in',
    official_doc_url = 'https://open.douyin.com/platform/resource/docs/develop/permission/web/permission/',
    integration_note = '已按抖音开放平台网站应用 OAuth 配置。评论、视频搜索和企业私信等能力需在开放平台单独申请权限后再追加 Scope。',
    updated_at = NOW()
WHERE platform = 'douyin';

UPDATE acquisition_platform_template SET
    enabled = TRUE,
    authorization_url = 'https://open.kuaishou.com/oauth2/authorize',
    token_url = 'https://open.kuaishou.com/oauth2/access_token',
    token_method = 'GET', scopes = 'user_info',
    client_id_parameter = 'app_id', client_secret_parameter = 'app_secret',
    access_token_field = 'access_token', refresh_token_field = 'refresh_token',
    expires_in_field = 'expires_in',
    official_doc_url = 'https://open.kuaishou.com/platform/openApi?menu=12',
    integration_note = '已按快手开放平台网站应用 OAuth 配置。发布、互动等扩展能力需先由应用申请对应 Scope。',
    updated_at = NOW()
WHERE platform = 'kuaishou';

UPDATE acquisition_platform_template SET
    enabled = FALSE, authorization_url = NULL, token_url = NULL, token_method = 'POST', scopes = NULL,
    client_id_parameter = 'app-key', client_secret_parameter = 'app-secret',
    access_token_field = 'access_token', refresh_token_field = 'refresh_token', expires_in_field = 'expires_in',
    official_doc_url = 'https://school.xiaohongshu.com/en/open/quick-start/workflow.html',
    integration_note = '小红书公开开放接口采用 App Key + 请求签名及商务联调，不是通用用户 OAuth。取得对应开放能力后再按获批文档启用。',
    updated_at = NOW()
WHERE platform = 'xiaohongshu';

UPDATE acquisition_platform_template SET
    enabled = FALSE, authorization_url = NULL, token_url = NULL, token_method = 'POST', scopes = NULL,
    client_id_parameter = 'corp_id', client_secret_parameter = 'corp_secret',
    access_token_field = 'access_token', refresh_token_field = 'refresh_token', expires_in_field = 'expires_in',
    official_doc_url = 'https://developer.work.weixin.qq.com/document/path/90664',
    integration_note = '微信视频号内容/私信能力不能使用普通网页 OAuth 代替；企业微信自建应用与第三方服务商也属于不同授权协议，需按实际获批能力专项接入。',
    updated_at = NOW()
WHERE platform = 'wechat_channels';

ALTER TABLE acquisition_platform_template DROP CONSTRAINT IF EXISTS chk_acquisition_token_method;
ALTER TABLE acquisition_platform_template
    ADD CONSTRAINT chk_acquisition_token_method CHECK (token_method IN ('GET', 'POST'));
