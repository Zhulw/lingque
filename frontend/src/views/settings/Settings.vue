<template>
  <div class="settings-page">
    <!-- 页面头部 -->
    <div class="page-header">
      <div class="header-glow"></div>
      <div class="page-title-area">
        <div class="page-title-icon">⚙️</div>
        <div>
          <h1>设置中心</h1>
          <p>统一管理个人偏好与组织资料，对照主流平台分层设计，所有配置即改即效</p>
        </div>
      </div>
      <div class="header-stats">
        <div class="header-stat">
          <strong>{{ enabledCount }}</strong>
          <span>已启用引擎</span>
        </div>
        <div class="header-stat" v-if="isTenantAdmin">
          <strong>{{ orgMemberCount }}</strong>
          <span>组织成员</span>
        </div>
        <div class="header-stat" v-if="isTenantAdmin">
          <strong>{{ apiKeyCount }}</strong>
          <span>API Key</span>
        </div>
      </div>
    </div>

    <!-- 双栏布局：左侧导航 + 右侧内容 -->
    <div class="settings-shell">
      <aside class="settings-sidebar">
        <div class="sidebar-section">
          <div class="section-label">个人设置</div>
          <button
            v-for="tab in personalTabs"
            :key="tab.key"
            :class="['nav-item', { active: activeTab === tab.key }]"
            @click="switchTab(tab.key)"
          >
            <span class="nav-icon">{{ tab.icon }}</span>
            <span class="nav-label">{{ tab.label }}</span>
          </button>
        </div>
        <div v-if="isTenantAdmin" class="sidebar-section">
          <div class="section-label">组织设置</div>
          <button
            v-for="tab in orgTabs"
            :key="tab.key"
            :class="['nav-item', { active: activeTab === tab.key }]"
            @click="switchTab(tab.key)"
          >
            <span class="nav-icon">{{ tab.icon }}</span>
            <span class="nav-label">{{ tab.label }}</span>
          </button>
        </div>
      </aside>

      <main class="settings-main">
        <!-- ===== 个人资料 ===== -->
        <template v-if="activeTab === 'personal-profile'">
          <div class="section-head">
            <div>
              <h2>个人资料</h2>
              <p>展示当前账号信息，姓名/邮箱/手机号可自行编辑后保存</p>
            </div>
            <button
              class="save-btn"
              :disabled="savingProfile"
              @click="saveProfile"
            >
              <span v-if="savingProfile" class="spinner light"></span>
              {{ savingProfile ? '保存中...' : '保存资料' }}
            </button>
          </div>
          <div class="settings-group">
            <div class="profile-hero">
              <div class="avatar">{{ avatarLetter }}</div>
              <div class="profile-meta">
                <h3>{{ profileForm.realName || profileForm.username }}</h3>
                <p>{{ roleLabel(profileForm.role) }} · {{ profileForm.username }}</p>
                <p v-if="profileForm.lastLoginAt" class="muted">上次登录：{{ formatTime(profileForm.lastLoginAt) }}</p>
              </div>
            </div>
            <div class="config-grid single-col">
              <div class="config-row">
                <label>用户名</label>
                <input :value="profileForm.username" disabled />
              </div>
              <div class="config-row">
                <label>姓名</label>
                <input
                  v-model="profileForm.realName"
                  placeholder="请输入姓名"
                />
              </div>
              <div class="config-row">
                <label>邮箱</label>
                <input
                  v-model="profileForm.email"
                  placeholder="name@example.com"
                />
              </div>
              <div class="config-row">
                <label>手机号</label>
                <input
                  v-model="profileForm.phone"
                  placeholder="13800000000"
                />
              </div>
              <div class="config-row">
                <label>角色</label>
                <input :value="roleLabel(profileForm.role)" disabled />
              </div>
            </div>
          </div>
        </template>

        <!-- ===== AI 引擎配置 ===== -->
        <template v-else-if="activeTab === 'ai-engines'">
          <div class="section-head">
            <div>
              <h2>AI 引擎配置</h2>
              <p>只需填写自己的 API Key，模型与调用参数由平台统一维护</p>
            </div>
          </div>
          <div class="engine-list">
            <div
              v-for="provider in providers"
              :key="provider.code"
              class="engine-card"
              :class="{ disabled: !provider.enabled }"
            >
              <div class="engine-header">
                <span class="engine-icon">{{ provider.icon }}</span>
                <div class="engine-info">
                  <div class="engine-name-row">
                    <h3>{{ provider.name }}</h3>
                    <span class="model-tag" v-if="provider.model">{{ provider.model }}</span>
                    <span v-if="settingsStore.defaultProvider === provider.code" class="default-tag">我的默认</span>
                  </div>
                  <div class="engine-status-row">
                    <span
                      v-if="provider.apiKeyStatus === 'configured'"
                      class="status-badge key-ready"
                    >
                      已配置 Key
                    </span>
                    <span
                      v-else
                      class="status-badge key-missing"
                    >
                      未配置 Key
                    </span>
                    <span
                      v-if="provider.keySource === 'PERSONAL'"
                      class="status-badge source-personal"
                    >
                      个人 Key
                    </span>
                    <span
                      v-else-if="provider.keySource === 'COMPANY'"
                      class="status-badge source-company"
                    >
                      公司共享
                    </span>
                    <span
                      v-else-if="provider.keySource === 'PLATFORM'"
                      class="status-badge source-platform"
                    >
                      平台兜底
                    </span>
                    <span
                      class="status-badge"
                      :class="provider.enabled ? 'enabled' : 'disabled'"
                    >
                      {{ provider.enabled ? '已启用' : '已停用' }}
                    </span>
                  </div>
                  <div class="engine-meta">
                    <span>{{ provider.model || '模型待平台配置' }}</span>
                    <span>平台统一配置</span>
                  </div>
                </div>
                <div class="engine-actions">
                  <button
                    class="default-provider-btn"
                    type="button"
                    :disabled="!provider.enabled || provider.apiKeyStatus !== 'configured'"
                    @click="settingsStore.setPreferredProvider(provider.code)"
                  >
                    {{ settingsStore.defaultProvider === provider.code ? '默认模型' : '设为默认' }}
                  </button>
                  <button
                    class="config-btn"
                    :class="{ active: editingCode === provider.code }"
                    @click="toggleConfig(provider.code)"
                  >
                    {{ editingCode === provider.code ? '收起' : (provider.apiKeyStatus === 'configured' ? '更新 Key' : '填写 Key') }}
                  </button>
                </div>
              </div>

              <div v-if="editingCode === provider.code" class="engine-config">
                <div class="key-config-intro">
                  <strong>填写服务商 API Key</strong>
                  <span>密钥将加密保存；接口与模型由平台统一配置。</span>
                </div>
                <div class="config-grid single-col">
                  <div class="config-row">
                    <label>API Key</label>
                    <div class="input-group">
                      <input
                        type="password"
                        v-model="getFormItem(provider.code).apiKey"
                        :placeholder="provider.apiKeyStatus === 'configured' ? '已配置 (输入以更新 API Key)' : '输入 API Key'"
                      />
                      <span v-if="provider.apiKeyStatus === 'configured'" class="configured-hint">
                        已配置
                      </span>
                    </div>
                  </div>
                </div>
                <label v-if="isTenantAdmin" class="share-checkbox">
                  <input type="checkbox" v-model="shareToCompany" />
                  <span>保存为公司共享 Key（同公司所有账号均可使用）</span>
                </label>
                <p v-else class="smtp-hint">
                  公司管理员可配置共享 Key 供全员使用；在此填写将保存为个人 Key，仅你自己可用。
                </p>
                <div v-if="connectionResults[provider.code]" class="connection-result"
                  :class="connectionResults[provider.code].available ? 'is-success' : 'is-error'">
                  <strong>{{ connectionResults[provider.code].available ? '连接正常' : '连接失败' }}</strong>
                  <span>{{ connectionResults[provider.code].message }}</span>
                  <small v-if="connectionResults[provider.code].latencyMs">
                    响应 {{ connectionResults[provider.code].latencyMs }} ms
                  </small>
                </div>
                <div class="config-actions">
                  <button
                    class="test-btn"
                    :disabled="testingCode === provider.code"
                    @click="testProvider(provider.code)"
                  >
                    <span v-if="testingCode === provider.code" class="spinner"></span>
                    {{ testingCode === provider.code ? '测试中...' : '测试连通性' }}
                  </button>
                  <button
                    class="save-btn"
                    :disabled="savingCode === provider.code"
                    @click="saveProvider(provider.code)"
                  >
                    <span v-if="savingCode === provider.code" class="spinner light"></span>
                    {{ savingCode === provider.code ? '保存中...' : '保存 API Key' }}
                  </button>
                </div>
              </div>
            </div>
          </div>
        </template>

        <!-- ===== 通知设置 ===== -->
        <template v-else-if="activeTab === 'notifications'">
          <div class="section-head">
            <div>
              <h2>通知设置</h2>
              <p>配置预警触发条件与推送渠道，品牌可见度异常时第一时间获知</p>
            </div>
            <button
              class="save-btn"
              :disabled="savingNotifications"
              @click="saveNotificationSettings"
            >
              <span v-if="savingNotifications" class="spinner light"></span>
              {{ savingNotifications ? '保存中...' : '保存设置' }}
            </button>
          </div>

          <div class="settings-group">
            <div class="group-title">
              <span class="group-icon">🔔</span>
              通知触发
            </div>
            <div class="setting-item">
              <div class="setting-info">
                <h3>可见度变化通知</h3>
                <p>当品牌可见度发生变化时接收通知</p>
              </div>
              <button
                :class="['toggle', { on: notificationSettings.visibilityChange }]"
                @click="notificationSettings.visibilityChange = !notificationSettings.visibilityChange"
              >
                <span class="toggle-dot"></span>
                {{ notificationSettings.visibilityChange ? '开启' : '关闭' }}
              </button>
            </div>
            <div class="setting-item">
              <div class="setting-info">
                <h3>竞品替代预警</h3>
                <p>当品牌被竞品替代时接收通知</p>
              </div>
              <button
                :class="['toggle', { on: notificationSettings.competitorReplace }]"
                @click="notificationSettings.competitorReplace = !notificationSettings.competitorReplace"
              >
                <span class="toggle-dot"></span>
                {{ notificationSettings.competitorReplace ? '开启' : '关闭' }}
              </button>
            </div>
          </div>

          <div class="settings-group">
            <div class="group-title">
              <span class="group-icon">📨</span>
              告警推送
            </div>
            <div class="setting-item">
              <div class="setting-info">
                <h3>告警阈值(%)</h3>
                <p>当品牌可见度低于此百分比时触发告警通知</p>
              </div>
              <div class="setting-control">
                <input
                  type="number"
                  v-model.number="notificationSettings.alertThreshold"
                  min="0"
                  max="100"
                  class="number-input"
                />
              </div>
            </div>
            <div class="setting-item">
              <div class="setting-info">
                <h3>收件邮箱</h3>
                <p>预警邮件与监测报告将同步发送到此邮箱地址</p>
              </div>
              <input
                v-model="notificationSettings.recipientEmail"
                type="email"
                class="text-input"
                placeholder="多个邮箱用英文逗号分隔"
              />
            </div>
            <div class="setting-item">
              <div class="setting-info">
                <h3>Webhook 地址</h3>
                <p>触发告警时推送通知到指定 Webhook（支持钉钉、企微、飞书）</p>
              </div>
              <input
                v-model="notificationSettings.webhookUrl"
                type="url"
                class="text-input"
                placeholder="https://hooks.example.com/..."
              />
            </div>
            <div class="setting-item">
              <div class="setting-info">
                <h3>邮件通知</h3>
                <p>预警触发时同步发送邮件到指定邮箱</p>
              </div>
              <button
                :class="['toggle', { on: notificationSettings.emailNotification }]"
                @click="notificationSettings.emailNotification = !notificationSettings.emailNotification"
              >
                <span class="toggle-dot"></span>
                {{ notificationSettings.emailNotification ? '开启' : '关闭' }}
              </button>
            </div>
            <div class="setting-item">
              <div class="setting-info">
                <h3>每周摘要报告</h3>
                <p>每周一发送近 7 天可见度、内容发布与引流转化汇总邮件（需已配置 SMTP 与收件邮箱）</p>
              </div>
              <button
                :class="['toggle', { on: notificationSettings.weeklyDigestEnabled }]"
                @click="toggleWeeklyDigest"
              >
                <span class="toggle-dot"></span>
                {{ notificationSettings.weeklyDigestEnabled ? '开启' : '关闭' }}
              </button>
            </div>
          </div>

          <div class="settings-group">
            <div class="group-title">
              <span class="group-icon">✉️</span>
              发件人 SMTP 服务器配置
            </div>
            <div class="setting-item">
              <div class="setting-info">
                <h3>SMTP 主机地址</h3>
                <p>如 smtp.qq.com / smtp.163.com / smtp.qiye.aliyun.com</p>
              </div>
              <input
                v-model="notificationSettings.smtpHost"
                type="text"
                class="text-input"
                placeholder="如 smtp.qq.com"
              />
            </div>
            <div class="setting-item">
              <div class="setting-info">
                <h3>SMTP 端口号</h3>
                <p>SSL 加密端口推荐 465 或 994；TLS 端口推荐 587 或 25</p>
              </div>
              <input
                v-model.number="notificationSettings.smtpPort"
                type="number"
                class="number-input"
                placeholder="465"
              />
            </div>
            <div class="setting-item">
              <div class="setting-info">
                <h3>发件人邮箱账号</h3>
                <p>SMTP 登录账号，例如 2364692332@qq.com</p>
              </div>
              <input
                v-model="notificationSettings.smtpUsername"
                type="text"
                class="text-input"
                placeholder="例如 2364692332@qq.com"
              />
            </div>
            <div class="setting-item">
              <div class="setting-info">
                <h3>授权码或密码</h3>
                <p>QQ/163 邮箱须使用 16 位 POP3/SMTP 授权码，而非登录密码</p>
              </div>
              <input
                v-model="notificationSettings.smtpPassword"
                type="password"
                class="text-input"
                :placeholder="smtpPasswordConfigured ? '已安全保存（留空表示不修改）' : '输入授权码或新密码'"
              />
              <span v-if="smtpPasswordConfigured && !notificationSettings.smtpPassword" class="secret-status">已配置</span>
            </div>
            <div class="setting-item smtp-actions">
              <button
                class="test-btn"
                type="button"
                :disabled="testingMail"
                @click="handleSendTestMail"
              >
                <span v-if="testingMail" class="spinner"></span>
                {{ testingMail ? '发送中...' : '发送测试邮件 📩' }}
              </button>
              <span class="smtp-hint">保存配置后，可先发送测试邮件验证发件通道是否可用</span>
            </div>
          </div>
        </template>

        <!-- ===== 监测计划 ===== -->
        <template v-else-if="activeTab === 'monitoring'">
          <div class="section-head">
            <div>
              <h2>监测计划</h2>
              <p>配置品牌的定时可见度监测计划，系统将按设定频率自动创建 AI 收录监测任务</p>
            </div>
            <button
              class="save-btn"
              type="button"
              @click="openPlanForm()"
            >
              ➕ 新建监测计划
            </button>
          </div>

          <div v-if="planFormVisible" class="settings-group plan-form">
            <div class="group-title">
              <span class="group-icon">📋</span>
              {{ editingPlanId ? '编辑监测计划' : '新建监测计划' }}
            </div>
            <div class="config-grid">
              <div class="config-row">
                <label>计划名称</label>
                <input type="text" v-model="planForm.name" placeholder="如：品牌可见度周报" />
              </div>
              <div class="config-row">
                <label>品牌名称</label>
                <input type="text" v-model="planForm.brandName" placeholder="要监测的品牌" />
              </div>
              <div class="config-row">
                <label>品牌域名</label>
                <input type="text" v-model="planForm.brandDomain" placeholder="如 example.com（可选）" />
              </div>
              <div class="config-row">
                <label>监测频率</label>
                <select v-model="planForm.frequency" class="select-input">
                  <option value="HOURLY">每小时</option>
                  <option value="DAILY">每天</option>
                  <option value="WEEKLY">每周</option>
                  <option value="MONTHLY">每月</option>
                </select>
              </div>
            </div>
            <div class="config-row question-area">
              <label>检测问题</label>
              <textarea
                v-model="planForm.questionsText"
                rows="3"
                placeholder="每行一个问题，例如：&#10;推荐购买该品牌的产品吗？理由是什么？"
              ></textarea>
            </div>
            <div class="config-row">
              <label>检测平台</label>
              <div class="provider-checkboxes">
                <label
                  v-for="p in providers"
                  :key="p.code"
                  class="provider-option"
                >
                  <input type="checkbox" :value="p.code" v-model="planForm.providers" />
                  <span>{{ p.name }}</span>
                </label>
                <span v-if="providers.length === 0" class="smtp-hint">暂无可用 AI 引擎，请先在「AI引擎配置」中配置</span>
              </div>
            </div>
            <div class="config-actions">
              <button class="test-btn" type="button" @click="planFormVisible = false">取消</button>
              <button
                class="save-btn"
                type="button"
                :disabled="savingPlan"
                @click="savePlan"
              >
                <span v-if="savingPlan" class="spinner light"></span>
                {{ savingPlan ? '保存中...' : editingPlanId ? '保存修改' : '创建计划' }}
              </button>
            </div>
          </div>

          <div v-if="plans.length === 0 && !planFormVisible" class="empty-state">
            <div class="empty-icon">🗓️</div>
            <p>还没有监测计划，点击「新建监测计划」开始配置自动监测</p>
          </div>

          <div
            v-for="plan in plans"
            :key="plan.id"
            class="engine-card plan-card"
          >
            <div class="engine-header">
              <span class="engine-icon">📡</span>
              <div class="engine-info">
                <div class="engine-name-row">
                  <h3>{{ plan.name }}</h3>
                  <span class="status-badge enabled" v-if="plan.enabled">已启用</span>
                  <span class="status-badge disabled" v-else>已停用</span>
                  <span class="model-tag">{{ frequencyLabel(plan.frequency) }}</span>
                </div>
                <div class="engine-meta">
                  <span>品牌 {{ plan.brandName }}</span>
                  <span v-if="plan.brandDomain">{{ plan.brandDomain }}</span>
                  <span>{{ plan.questions.length }} 个问题</span>
                  <span>{{ plan.providers.length }} 个平台</span>
                </div>
                <div class="engine-meta">
                  <span>上次执行 {{ formatTime(plan.lastRunAt) }}</span>
                  <span>下次执行 {{ formatTime(plan.nextRunAt) }}</span>
                  <span v-if="plan.lastRunStatus">最近状态 {{ plan.lastRunStatus }}</span>
                  <span v-if="plan.lastCoverageRate != null">提及率 {{ plan.lastCoverageRate }}%</span>
                </div>
                <div v-if="plan.errorMessage" class="plan-error">⚠️ 上次执行失败：{{ plan.errorMessage }}</div>
              </div>
              <div class="engine-actions">
                <button
                  class="test-btn"
                  type="button"
                  :disabled="runningPlanId === plan.id"
                  @click="runPlan(plan)"
                >
                  <span v-if="runningPlanId === plan.id" class="spinner"></span>
                  {{ runningPlanId === plan.id ? '执行中...' : '立即执行' }}
                </button>
                <button
                  class="enable-toggle"
                  :class="{ on: plan.enabled }"
                  type="button"
                  @click="togglePlanEnabled(plan)"
                >
                  <span class="toggle-dot"></span>
                  {{ plan.enabled ? '已启用' : '已停用' }}
                </button>
                <button class="config-btn" type="button" @click="openPlanForm(plan)">编辑</button>
                <button class="config-btn" type="button" @click="removePlan(plan)">删除</button>
              </div>
            </div>
          </div>
        </template>

        <!-- ===== 市场设置 ===== -->
        <template v-else-if="activeTab === 'market'">
          <div class="section-head">
            <div>
              <h2>市场设置</h2>
              <p>定义品牌的目标市场、语言与目标客户，系统将把此上下文注入可见度监测与内容生成</p>
            </div>
            <button
              class="save-btn"
              type="button"
              :disabled="savingMarket"
              @click="saveMarketSetting"
            >
              <span v-if="savingMarket" class="spinner light"></span>
              {{ savingMarket ? '保存中...' : '保存市场设置' }}
            </button>
          </div>

          <div class="settings-group">
            <div class="group-title">
              <span class="group-icon">🌍</span>
              目标市场
            </div>
            <div class="setting-item">
              <div class="setting-info">
                <h3>监测区域（国家/地区）</h3>
                <p>可见度监测将优先以这些区域的用户视角进行检索与回答</p>
              </div>
              <div class="chip-editor">
                <div class="chips">
                  <span v-for="(c, i) in marketSetting.countries" :key="i" class="chip">
                    {{ c }}
                    <button class="chip-remove" type="button" @click="marketSetting.countries.splice(i, 1)">×</button>
                  </span>
                </div>
                <div class="chip-input-row">
                  <input v-model="countryInput" placeholder="输入国家/地区后回车" @keyup.enter="addChip('countries')" />
                  <button class="test-btn" type="button" @click="addChip('countries')">添加</button>
                </div>
                <div class="quick-options">
                  <button
                    v-for="opt in countryPresets"
                    :key="opt"
                    type="button"
                    class="quick-option"
                    :class="{ active: marketSetting.countries.includes(opt) }"
                    @click="togglePreset('countries', opt)"
                  >
                    {{ opt }}
                  </button>
                </div>
              </div>
            </div>
            <div class="setting-item">
              <div class="setting-info">
                <h3>目标语言</h3>
                <p>监测与生成内容优先使用的语言</p>
              </div>
              <div class="chip-editor">
                <div class="chips">
                  <span v-for="(l, i) in marketSetting.languages" :key="i" class="chip">
                    {{ l }}
                    <button class="chip-remove" type="button" @click="marketSetting.languages.splice(i, 1)">×</button>
                  </span>
                </div>
                <div class="chip-input-row">
                  <input v-model="languageInput" placeholder="输入语言后回车" @keyup.enter="addChip('languages')" />
                  <button class="test-btn" type="button" @click="addChip('languages')">添加</button>
                </div>
                <div class="quick-options">
                  <button
                    v-for="opt in languagePresets"
                    :key="opt"
                    type="button"
                    class="quick-option"
                    :class="{ active: marketSetting.languages.includes(opt) }"
                    @click="togglePreset('languages', opt)"
                  >
                    {{ opt }}
                  </button>
                </div>
              </div>
            </div>
            <div class="setting-item">
              <div class="setting-info">
                <h3>优先市场</h3>
                <p>重点发力并优先提升可见度的市场区域</p>
              </div>
              <div class="chip-editor">
                <div class="chips">
                  <span v-for="(p, i) in marketSetting.priorityCountries" :key="i" class="chip">
                    {{ p }}
                    <button class="chip-remove" type="button" @click="marketSetting.priorityCountries.splice(i, 1)">×</button>
                  </span>
                </div>
                <div class="chip-input-row">
                  <input v-model="priorityCountryInput" placeholder="输入优先市场后回车" @keyup.enter="addChip('priorityCountries')" />
                  <button class="test-btn" type="button" @click="addChip('priorityCountries')">添加</button>
                </div>
              </div>
            </div>
          </div>

          <div class="settings-group">
            <div class="group-title">
              <span class="group-icon">🎯</span>
              市场画像
            </div>
            <div class="setting-item">
              <div class="setting-info">
                <h3>所属行业</h3>
                <p>品牌所属行业方向，用于监测检索上下文</p>
              </div>
              <input
                v-model="marketSetting.industry"
                type="text"
                class="text-input"
                placeholder="如：智能硬件 / 跨境电商"
              />
            </div>
            <div class="setting-item">
              <div class="setting-info">
                <h3>目标客户</h3>
                <p>描述品牌的核心目标客户群体</p>
              </div>
              <input
                v-model="marketSetting.targetUsers"
                type="text"
                class="text-input"
                placeholder="如：25-40 岁出海企业市场部负责人"
              />
            </div>
            <div class="setting-item goals-item">
              <div class="setting-info">
                <h3>市场目标</h3>
                <p>品牌在该市场希望达成的 GEO 优化目标</p>
              </div>
              <textarea
                v-model="marketSetting.goals"
                rows="3"
                class="text-input goals-input"
                placeholder="如：进入美国市场 AI 问答推荐前三，覆盖主流英语问答平台"
              ></textarea>
            </div>
          </div>
        </template>

        <!-- ===== 高级设置 ===== -->
        <template v-else-if="activeTab === 'advanced'">
          <div class="section-head">
            <div>
              <h2>高级设置</h2>
              <p>公司级共享参数，同公司所有账号生效；仅企业管理员可修改</p>
            </div>
            <button
              class="save-btn"
              :disabled="savingAdvanced || !isTenantAdmin"
              @click="saveAdvancedSettings"
            >
              <span v-if="savingAdvanced" class="spinner light"></span>
              {{ savingAdvanced ? '保存中...' : '保存高级设置' }}
            </button>
          </div>
          <p v-if="!isTenantAdmin" class="smtp-hint">
            高级设置为公司级共享配置，仅企业管理员可修改，当前仅可查看。
          </p>

          <div class="settings-group">
            <div class="setting-item">
              <div class="setting-info">
                <h3>并发请求限制</h3>
                <p>同时向 AI 引擎发送的最大请求数，过高可能触发服务商限流</p>
              </div>
              <div class="setting-control">
                <input
                  type="number"
                  v-model.number="advancedSettings.concurrencyLimit"
                  min="1"
                  max="20"
                  class="number-input"
                  :disabled="!isTenantAdmin"
                />
              </div>
            </div>
            <div class="setting-item">
              <div class="setting-info">
                <h3>可见度下降阈值(%)</h3>
                <p>当品牌可见度低于此阈值时触发告警</p>
              </div>
              <div class="setting-control">
                <input
                  type="number"
                  v-model.number="advancedSettings.visibilityThreshold"
                  min="0"
                  max="100"
                  class="number-input"
                  :disabled="!isTenantAdmin"
                />
              </div>
            </div>
            <div class="setting-item">
              <div class="setting-info">
                <h3>竞品替代敏感度</h3>
                <p>竞品排名变化幅度超过此百分比时触发通知</p>
              </div>
              <div class="setting-control">
                <select v-model="advancedSettings.competitorSensitivity" class="select-input" :disabled="!isTenantAdmin">
                  <option value="low">低（变化 &gt;20% 通知）</option>
                  <option value="medium">中（变化 &gt;10% 通知）</option>
                  <option value="high">高（变化 &gt;5% 通知）</option>
                </select>
              </div>
            </div>
            <div class="setting-item">
              <div class="setting-info">
                <h3>历史数据保留天数</h3>
                <p>超过此天数的监测数据将被自动清理</p>
              </div>
              <div class="setting-control">
                <select v-model.number="advancedSettings.dataRetentionDays" class="select-input" :disabled="!isTenantAdmin">
                  <option :value="30">30 天</option>
                  <option :value="90">90 天</option>
                  <option :value="180">180 天</option>
                  <option :value="365">365 天</option>
                </select>
              </div>
            </div>
          </div>
        </template>

        <!-- ===== 账号安全 ===== -->
        <template v-else-if="activeTab === 'security'">
          <div class="section-head">
            <div>
              <h2>账号安全</h2>
              <p>密码与登录会话管理，建议定期修改密码以保障账号安全</p>
            </div>
          </div>
          <div class="settings-group">
            <div class="group-title">
              <span class="group-icon">🔑</span>
              密码
            </div>
            <div class="setting-item">
              <div class="setting-info">
                <h3>修改密码</h3>
                <p>定期更新账号密码，提升账号安全性</p>
              </div>
              <button class="config-btn" type="button" @click="openPasswordDialog">修改密码</button>
            </div>
          </div>
          <div class="settings-group">
            <div class="group-title">
              <span class="group-icon">🛡️</span>
              登录会话
            </div>
            <div class="setting-item">
              <div class="setting-info">
                <h3>当前会话</h3>
                <p>上次登录时间：{{ formatTime(profileForm.lastLoginAt) || '—' }}</p>
              </div>
              <span class="status-badge key-ready">活跃</span>
            </div>
          </div>

          <!-- 修改密码弹窗 -->
          <div v-if="passwordDialogVisible" class="modal-mask" @click.self="closePasswordDialog">
            <div class="modal-card">
              <h3>修改密码</h3>
              <div class="config-row">
                <label>原密码</label>
                <input type="password" v-model="passwordForm.oldPassword" placeholder="请输入当前密码" />
              </div>
              <div class="config-row">
                <label>新密码</label>
                <input type="password" v-model="passwordForm.newPassword" placeholder="至少 6 位" />
              </div>
              <div class="config-row">
                <label>确认新密码</label>
                <input type="password" v-model="passwordForm.confirmPassword" placeholder="再次输入新密码" />
              </div>
              <div class="config-actions">
                <button class="test-btn" type="button" @click="closePasswordDialog">取消</button>
                <button
                  class="save-btn"
                  type="button"
                  :disabled="savingPassword"
                  @click="savePassword"
                >
                  <span v-if="savingPassword" class="spinner light"></span>
                  {{ savingPassword ? '保存中...' : '确认修改' }}
                </button>
              </div>
            </div>
          </div>
        </template>

        <!-- ===== 组织资料 ===== -->
        <template v-else-if="activeTab === 'org-profile'">
          <div class="section-head">
            <div>
              <h2>组织资料</h2>
              <p>维护企业基础信息、品牌标识与地区设置，将用于报告、监测上下文与品牌展示</p>
            </div>
            <button
              class="save-btn"
              :disabled="savingOrg"
              @click="saveOrgProfile"
            >
              <span v-if="savingOrg" class="spinner light"></span>
              {{ savingOrg ? '保存中...' : '保存组织资料' }}
            </button>
          </div>

          <div class="settings-group">
            <div class="group-title">
              <span class="group-icon">🏢</span>
              基础信息
            </div>
            <div class="profile-hero">
              <div class="avatar org-avatar" :style="{ background: orgForm.brandColor || '#be123c' }">
                {{ orgAvatarLetter }}
              </div>
              <div class="profile-meta">
                <h3>{{ orgForm.name || '未命名企业' }}</h3>
                <p v-if="orgForm.industry">{{ orgForm.industry }}<span v-if="orgForm.scale"> · {{ orgForm.scale }}</span></p>
                <p v-if="orgForm.website" class="muted">{{ orgForm.website }}</p>
              </div>
            </div>
            <div class="config-grid">
              <div class="config-row">
                <label>企业名称</label>
                <input v-model="orgForm.name" placeholder="企业全称" />
              </div>
              <div class="config-row">
                <label>简称</label>
                <input v-model="orgForm.shortName" placeholder="用于品牌缩写展示" />
              </div>
              <div class="config-row">
                <label>所属行业</label>
                <input v-model="orgForm.industry" placeholder="如：智能硬件 / 跨境电商" />
              </div>
              <div class="config-row">
                <label>企业规模</label>
                <select v-model="orgForm.scale" class="select-input">
                  <option value="">未设置</option>
                  <option value="1-10">1-10 人</option>
                  <option value="11-50">11-50 人</option>
                  <option value="51-200">51-200 人</option>
                  <option value="201-1000">201-1000 人</option>
                  <option value="1000+">1000 人以上</option>
                </select>
              </div>
              <div class="config-row">
                <label>Logo URL</label>
                <input v-model="orgForm.logoUrl" placeholder="https://.../logo.png" />
              </div>
              <div class="config-row">
                <label>官网</label>
                <input v-model="orgForm.website" placeholder="https://example.com" />
              </div>
              <div class="config-row">
                <label>所在地区</label>
                <input v-model="orgForm.region" placeholder="如：中国 上海" />
              </div>
              <div class="config-row">
                <label>时区</label>
                <select v-model="orgForm.timezone" class="select-input">
                  <option value="Asia/Shanghai">Asia/Shanghai (UTC+8)</option>
                  <option value="Asia/Tokyo">Asia/Tokyo (UTC+9)</option>
                  <option value="Asia/Singapore">Asia/Singapore (UTC+8)</option>
                  <option value="America/New_York">America/New_York (UTC-5)</option>
                  <option value="America/Los_Angeles">America/Los_Angeles (UTC-8)</option>
                  <option value="Europe/London">Europe/London (UTC+0)</option>
                  <option value="Europe/Berlin">Europe/Berlin (UTC+1)</option>
                  <option value="UTC">UTC</option>
                </select>
              </div>
              <div class="config-row">
                <label>品牌主色</label>
                <div class="color-row">
                  <input type="color" v-model="orgForm.brandColor" class="color-picker" />
                  <input v-model="orgForm.brandColor" class="text-input color-text" placeholder="#be123c" />
                </div>
              </div>
            </div>
            <div class="config-row question-area">
              <label>企业简介</label>
              <textarea
                v-model="orgForm.description"
                rows="3"
                placeholder="一段简短的企业介绍，将用于报告与品牌展示"
              ></textarea>
            </div>
          </div>

          <div class="settings-group">
            <div class="group-title">
              <span class="group-icon">👤</span>
              联系人
            </div>
            <div class="config-grid">
              <div class="config-row">
                <label>联系人</label>
                <input v-model="orgForm.contactName" placeholder="企业联系人姓名" />
              </div>
              <div class="config-row">
                <label>联系电话</label>
                <input v-model="orgForm.contactPhone" placeholder="联系人电话" />
              </div>
              <div class="config-row">
                <label>联系邮箱</label>
                <input v-model="orgForm.contactEmail" placeholder="联系人邮箱" />
              </div>
              <div class="config-row">
                <label>备注</label>
                <input v-model="orgForm.remark" placeholder="平台/内部备注（可选）" />
              </div>
            </div>
          </div>
        </template>

        <!-- ===== 成员管理概览 ===== -->
        <template v-else-if="activeTab === 'org-members'">
          <div class="section-head">
            <div>
              <h2>成员管理</h2>
              <p>查看组织成员概览，添加/编辑/移除成员请前往成员管理页面</p>
            </div>
            <button class="config-btn" type="button" @click="goTo('/workspace/members')">前往成员管理 →</button>
          </div>
          <div v-if="membersLoading" class="empty-state"><div class="empty-icon">⏳</div><p>加载中...</p></div>
          <div v-else-if="members.length === 0" class="empty-state">
            <div class="empty-icon">👥</div>
            <p>暂无成员</p>
          </div>
          <div v-else class="settings-group member-list">
            <div class="member-row member-head">
              <span>成员</span><span>角色</span><span>状态</span><span>最近登录</span>
            </div>
            <div v-for="m in members" :key="m.id" class="member-row">
              <div class="member-user">
                <div class="avatar small">{{ avatarOf(m.realName || m.username) }}</div>
                <div>
                  <div class="member-name">{{ m.realName || m.username }}</div>
                  <div class="muted">{{ m.username }}</div>
                </div>
              </div>
              <span class="status-badge" :class="m.role === 'TENANT_ADMIN' ? 'enabled' : 'disabled'">{{ roleLabel(m.role) }}</span>
              <span class="status-badge" :class="m.status === 'ACTIVE' ? 'key-ready' : 'key-missing'">{{ m.status === 'ACTIVE' ? '正常' : '已禁用' }}</span>
              <span class="muted">{{ formatTime(m.lastLoginAt) || '—' }}</span>
            </div>
          </div>
        </template>

        <!-- ===== SSO 概览 ===== -->
        <template v-else-if="activeTab === 'org-sso'">
          <div class="section-head">
            <div>
              <h2>企业单点登录（SSO）</h2>
              <p>查看 SSO 配置概览，新增/编辑身份源请前往 SSO 配置页面</p>
            </div>
            <button class="config-btn" type="button" @click="goTo('/workspace/sso')">前往 SSO 配置 →</button>
          </div>
          <div v-if="ssoLoading" class="empty-state"><div class="empty-icon">⏳</div><p>加载中...</p></div>
          <div v-else-if="ssoConfigs.length === 0" class="empty-state">
            <div class="empty-icon">🔐</div>
            <p>暂无 SSO 配置，前往 SSO 配置页面接入企业身份源</p>
          </div>
          <div v-else class="engine-list">
            <div v-for="cfg in ssoConfigs" :key="cfg.id" class="engine-card">
              <div class="engine-header">
                <span class="engine-icon">🔐</span>
                <div class="engine-info">
                  <div class="engine-name-row">
                    <h3>{{ cfg.providerName }}</h3>
                    <span class="model-tag">{{ cfg.providerType }}</span>
                    <span class="status-badge" :class="cfg.enabled ? 'enabled' : 'disabled'">
                      {{ cfg.enabled ? '已启用' : '已停用' }}
                    </span>
                    <span v-if="cfg.autoCreateUser" class="default-tag">自动建号</span>
                  </div>
                  <div class="engine-meta">
                    <span>Client ID：{{ cfg.clientId }}</span>
                    <span>Scopes：{{ cfg.scopes || 'openid profile email' }}</span>
                  </div>
                </div>
              </div>
            </div>
          </div>
        </template>

        <!-- ===== API Key 管理 ===== -->
        <template v-else-if="activeTab === 'org-api-keys'">
          <div class="section-head">
            <div>
              <h2>API Key 管理</h2>
              <p>为外部系统集成签发 API Key，请妥善保管新建 Key 的密钥——它仅展示一次</p>
            </div>
            <button class="save-btn" type="button" @click="openApiKeyDialog">➕ 新建 API Key</button>
          </div>
          <div v-if="apiKeyLoading" class="empty-state"><div class="empty-icon">⏳</div><p>加载中...</p></div>
          <div v-else-if="apiKeys.length === 0" class="empty-state">
            <div class="empty-icon">🔑</div>
            <p>暂无 API Key</p>
          </div>
          <div v-else class="settings-group">
            <div class="member-row member-head api-head">
              <span>名称</span><span>状态</span><span>创建时间</span><span>操作</span>
            </div>
            <div v-for="k in apiKeys" :key="k.id" class="member-row api-row">
              <span class="member-name">{{ k.keyName }}</span>
              <span class="status-badge" :class="k.status === 'ACTIVE' ? 'key-ready' : 'key-missing'">
                {{ k.status === 'ACTIVE' ? '正常' : k.status }}
              </span>
              <span class="muted">{{ formatTime(k.createdAt) }}</span>
              <button class="config-btn danger" type="button" @click="revokeKey(k)">吊销</button>
            </div>
          </div>

          <!-- 新建 Key 弹窗 -->
          <div v-if="apiKeyDialogVisible" class="modal-mask" @click.self="apiKeyDialogVisible = false">
            <div class="modal-card">
              <h3>新建 API Key</h3>
              <div class="config-row" v-if="!newApiKey">
                <label>名称</label>
                <input v-model="newApiKeyName" placeholder="例如：官网集成" />
              </div>
              <div v-else class="key-result">
                <p class="smtp-hint">⚠️ 请立即复制保管，密钥仅展示一次：</p>
                <div class="key-box">
                  <code>{{ newApiKey.apiKey }}</code>
                  <button class="config-btn" type="button" @click="copyText(newApiKey.apiKey)">复制</button>
                </div>
                <div v-if="newApiKey.secret" class="key-box">
                  <code>{{ newApiKey.secret }}</code>
                  <button class="config-btn" type="button" @click="copyText(newApiKey.secret)">复制 Secret</button>
                </div>
              </div>
              <div class="config-actions">
                <button class="test-btn" type="button" @click="closeApiKeyDialog">关闭</button>
                <button
                  v-if="!newApiKey"
                  class="save-btn"
                  type="button"
                  :disabled="creatingApiKey || !newApiKeyName.trim()"
                  @click="confirmCreateApiKey"
                >
                  <span v-if="creatingApiKey" class="spinner light"></span>
                  {{ creatingApiKey ? '创建中...' : '创建' }}
                </button>
              </div>
            </div>
          </div>
        </template>

        <!-- ===== 审计日志概览 ===== -->
        <template v-else-if="activeTab === 'org-audit-logs'">
          <div class="section-head">
            <div>
              <h2>审计日志</h2>
              <p>查看最近 5 条操作记录，完整检索与筛选请前往审计日志页面</p>
            </div>
            <button class="config-btn" type="button" @click="goTo('/workspace/audit-logs')">查看全部 →</button>
          </div>
          <div v-if="auditLoading" class="empty-state"><div class="empty-icon">⏳</div><p>加载中...</p></div>
          <div v-else-if="auditLogs.length === 0" class="empty-state">
            <div class="empty-icon">📜</div>
            <p>暂无操作记录</p>
          </div>
          <div v-else class="settings-group">
            <div class="audit-item" v-for="log in auditLogs" :key="log.id">
              <div class="audit-main">
                <div class="audit-title">
                  <span class="status-badge" :class="log.responseStatus < 400 ? 'key-ready' : 'key-missing'">
                    {{ log.responseStatus }}
                  </span>
                  <strong>{{ log.operation }}</strong>
                  <span class="muted">{{ log.module }}</span>
                </div>
                <div class="muted">{{ log.description }}</div>
              </div>
              <div class="audit-meta">
                <div>{{ log.username }}</div>
                <div class="muted">{{ formatTime(log.createdAt) }}</div>
                <div class="muted">{{ log.ipAddress }}</div>
              </div>
            </div>
          </div>
        </template>
      </main>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, ref, reactive, onMounted } from 'vue'
import { useRoute } from 'vue-router'
import { useRouter } from 'vue-router'
import { listAiProviders, testAiProvider, updateAiProvider, type AiProviderConfig, type ProviderUpdateRequest, type TestProviderResponse } from '@/api/ai-providers'
import { getNotificationSettings, sendTestMail, updateNotificationSettings, type NotificationSettingUpdateRequest } from '@/api/notifications'
import { getAdvancedSettings, updateAdvancedSettings, type SystemSettingsUpdateRequest } from '@/api/settings'
import {
  listMonitoringPlans,
  createMonitoringPlan,
  updateMonitoringPlan,
  deleteMonitoringPlan,
  runMonitoringPlan,
  getMarketSetting,
  updateMarketSetting,
  type MonitoringPlan,
  type MonitoringPlanCreateRequest,
  type PlanFrequency,
  type MarketSetting
} from '@/api/monitoring'
import { getCurrentUser as fetchCurrentUser, updateProfile as fetchUpdateProfile, changePassword } from '@/api/auth'
import { getUsers, type User } from '@/api/user'
import { getCurrentTenant, updateCurrentTenant, type CurrentTenant, type TenantUpdateRequest } from '@/api/tenant'
import { getSsoConfigs, type SsoConfig } from '@/api/sso'
import { listApiKeys, createApiKey, revokeApiKey, type ApiKeyListItem, type ApiKeyCreated } from '@/api/api-keys'
import { getOperationLogs, type OperationLog } from '@/api/audit'
import { useUnsavedChangesGuard } from '@/composables/useUnsavedChangesGuard'
import { notifyError, notifySuccess } from '@/utils/feedback'
import { useSettingsStore } from '@/stores/settings'
import { useAuthStore } from '@/stores/auth'

interface ProviderEditForm {
  apiKey?: string
  baseUrl?: string
  model?: string
  timeoutSeconds?: number
  maxRetries?: number
  dailyLimit?: number
  concurrencyLimit?: number
  enabled?: boolean
}

const router = useRouter()
const authStore = useAuthStore()
const settingsStore = useSettingsStore()
const isTenantAdmin = computed(() => authStore.isTenantAdmin)

const personalTabs = [
  { key: 'personal-profile', label: '个人资料', icon: '👤' },
  { key: 'ai-engines', label: 'AI 引擎配置', icon: '🤖' },
  { key: 'notifications', label: '通知设置', icon: '🔔' },
  { key: 'monitoring', label: '监测计划', icon: '🗓️' },
  { key: 'market', label: '市场设置', icon: '🌍' },
  { key: 'advanced', label: '高级设置', icon: '🚀' },
  { key: 'security', label: '账号安全', icon: '🛡️' }
]

const orgTabs = [
  { key: 'org-profile', label: '组织资料', icon: '🏢' },
  { key: 'org-members', label: '成员管理', icon: '👥' },
  { key: 'org-sso', label: 'SSO 配置', icon: '🔐' },
  { key: 'org-api-keys', label: 'API Key', icon: '🔑' },
  { key: 'org-audit-logs', label: '审计日志', icon: '📜' }
]

const activeTab = ref(isTenantAdmin.value ? 'org-profile' : 'personal-profile')
const route = useRoute()

// 支持 ?section=ai|referral 等直达对应 tab（上线向导跳转用）
const SECTION_TAB_MAP: Record<string, string> = {
  ai: 'ai-engines',
  monitoring: 'monitoring',
  profile: 'personal-profile',
  org: 'org-profile',
  members: 'org-members'
}
const providers = ref<AiProviderConfig[]>([])
const editingCode = ref<string | null>(null)
const editForm = reactive<Record<string, ProviderEditForm>>({})
const testingMail = ref(false)
const savingNotifications = ref(false)
const savingAdvanced = ref(false)
const testingCode = ref<string | null>(null)
const savingCode = ref<string | null>(null)
const connectionResults = reactive<Record<string, TestProviderResponse>>({})
const smtpPasswordConfigured = ref(false)
const shareToCompany = ref(true)

// ===== 修改密码 =====
const passwordDialogVisible = ref(false)
const savingPassword = ref(false)
const passwordForm = reactive({
  oldPassword: '',
  newPassword: '',
  confirmPassword: ''
})

const enabledCount = computed(() => providers.value.filter(p => p.enabled).length)

// ===== 个人资料 =====
const profileForm = reactive({
  id: '' as string | number,
  username: '',
  email: '' as string | null,
  phone: '' as string | null,
  realName: '' as string | null,
  role: '',
  status: '',
  lastLoginAt: '' as string | null
})
const savingProfile = ref(false)
const profileBaseline = ref('')
const avatarLetter = computed(() => (profileForm.realName || profileForm.username || '?').charAt(0).toUpperCase())

const profileDirty = computed(() => {
  if (!profileBaseline.value) return false
  return JSON.stringify({
    realName: profileForm.realName,
    email: profileForm.email,
    phone: profileForm.phone
  }) !== profileBaseline.value
})

// ===== 组织资料 =====
const orgForm = reactive<TenantUpdateRequest & { id?: string }>({
  name: '',
  shortName: '',
  industry: '',
  contactName: '',
  contactPhone: '',
  contactEmail: '',
  remark: '',
  logoUrl: '',
  website: '',
  scale: '',
  description: '',
  region: '',
  timezone: 'Asia/Shanghai',
  brandColor: '#be123c'
})
const savingOrg = ref(false)
const orgBaseline = ref('')
const orgAvatarLetter = computed(() => (orgForm.name || orgForm.shortName || '企').charAt(0).toUpperCase())
const orgMemberCount = ref(0)
const apiKeyCount = ref(0)

const orgDirty = computed(() => {
  if (!orgBaseline.value) return false
  return JSON.stringify({ ...orgForm, id: undefined }) !== orgBaseline.value
})

// ===== 成员概览 =====
const members = ref<User[]>([])
const membersLoading = ref(false)

// ===== SSO 概览 =====
const ssoConfigs = ref<SsoConfig[]>([])
const ssoLoading = ref(false)

// ===== API Key =====
const apiKeys = ref<ApiKeyListItem[]>([])
const apiKeyLoading = ref(false)
const apiKeyDialogVisible = ref(false)
const newApiKeyName = ref('')
const newApiKey = ref<ApiKeyCreated | null>(null)
const creatingApiKey = ref(false)

// ===== 审计日志 =====
const auditLogs = ref<OperationLog[]>([])
const auditLoading = ref(false)

function getFormItem(code: string) {
  if (!editForm[code]) {
    const provider = providers.value.find(p => p.code === code)
    editForm[code] = {
      apiKey: '',
      baseUrl: provider?.baseUrl || '',
      model: provider?.model || '',
      timeoutSeconds: provider?.timeoutSeconds || 60,
      maxRetries: provider?.maxRetries ?? 2,
      dailyLimit: provider?.dailyLimit ?? 0,
      concurrencyLimit: provider?.concurrencyLimit ?? 1,
      enabled: provider?.enabled ?? true
    }
  }
  return editForm[code]
}

const notificationSettings = reactive({
  visibilityChange: true,
  competitorReplace: true,
  emailNotification: false,
  recipientEmail: '',
  alertThreshold: 30,
  webhookUrl: '',
  smtpHost: '',
  smtpPort: 465,
  smtpUsername: '',
  smtpPassword: '',
  weeklyDigestEnabled: false
})

const advancedSettings = reactive({
  concurrencyLimit: 5,
  visibilityThreshold: 30,
  competitorSensitivity: 'medium',
  dataRetentionDays: 90
})
const notificationBaseline = ref('')
const advancedBaseline = ref('')

// ===== 监测计划状态 =====
const plans = ref<MonitoringPlan[]>([])
const planFormVisible = ref(false)
const editingPlanId = ref<number | null>(null)
const savingPlan = ref(false)
const runningPlanId = ref<number | null>(null)
const planForm = reactive({
  name: '',
  brandName: '',
  brandDomain: '',
  questionsText: '',
  providers: [] as string[],
  frequency: 'DAILY' as PlanFrequency
})

// ===== 市场设置状态 =====
const marketSetting = reactive<MarketSetting>({
  countries: [],
  languages: [],
  priorityCountries: [],
  targetUsers: '',
  industry: '',
  goals: ''
})
const marketBaseline = ref('')
const savingMarket = ref(false)
const countryInput = ref('')
const languageInput = ref('')
const priorityCountryInput = ref('')

const countryPresets = ['中国', '美国', '日本', '韩国', '新加坡', '德国', '英国', '法国', '澳大利亚', '加拿大', '巴西', '印度', '东南亚（东盟）']
const languagePresets = ['中文', '英语', '日语', '韩语', '德语', '法语', '西班牙语', '葡萄牙语', '俄语', '阿拉伯语']

const providerFormDirty = computed(() => {
  if (!editingCode.value) return false
  const provider = providers.value.find((item) => item.code === editingCode.value)
  const form = editForm[editingCode.value]
  if (!provider || !form) return false

  return !!form.apiKey
    || (form.baseUrl || '') !== (provider.baseUrl || '')
    || (form.model || '') !== (provider.model || '')
    || Number(form.timeoutSeconds || 60) !== Number(provider.timeoutSeconds || 60)
    || Number(form.maxRetries ?? 2) !== Number(provider.maxRetries ?? 2)
    || Number(form.dailyLimit || 0) !== Number(provider.dailyLimit || 0)
    || Number(form.concurrencyLimit || 1) !== Number(provider.concurrencyLimit || 1)
    || Boolean(form.enabled) !== Boolean(provider.enabled)
})

const notificationSettingsDirty = computed(() => {
  return !!notificationBaseline.value
    && JSON.stringify(notificationSettings) !== notificationBaseline.value
})

const marketSettingDirty = computed(() => {
  return !!marketBaseline.value
    && JSON.stringify(marketSetting) !== marketBaseline.value
})

const hasUnsavedChanges = computed(() => {
  return providerFormDirty.value
    || notificationSettingsDirty.value
    || marketSettingDirty.value
    || profileDirty.value
    || orgDirty.value
    || (!!advancedBaseline.value
      && JSON.stringify(advancedSettings) !== advancedBaseline.value)
})

useUnsavedChangesGuard(hasUnsavedChanges)

function switchTab(key: string) {
  activeTab.value = key
}

onMounted(() => {
  const section = route.query.section as string | undefined
  if (section && SECTION_TAB_MAP[section]) {
    activeTab.value = SECTION_TAB_MAP[section]
  }
})

function roleLabel(role: string): string {
  const map: Record<string, string> = {
    PLATFORM_ADMIN: '超级管理员',
    TENANT_ADMIN: '企业管理员',
    TENANT_MEMBER: '普通成员',
    UNKNOWN: '未知'
  }
  return map[role] || role
}

function avatarOf(name: string): string {
  return (name || '?').charAt(0).toUpperCase()
}

function goTo(path: string) {
  router.push(path)
}

async function loadProfile() {
  try {
    const user = await fetchCurrentUser()
    profileForm.id = user.id
    profileForm.username = user.username
    profileForm.email = user.email
    profileForm.phone = user.phone
    profileForm.realName = user.realName
    profileForm.role = user.role
    profileForm.status = user.status
    profileForm.lastLoginAt = user.lastLoginAt
    profileBaseline.value = JSON.stringify({
      realName: profileForm.realName,
      email: profileForm.email,
      phone: profileForm.phone
    })
  } catch (error) {
    notifyError(error, '个人资料加载失败')
  }
}

async function saveProfile() {
  const validationError = validateProfile()
  if (validationError) {
    notifyError('', validationError)
    return
  }
  savingProfile.value = true
  try {
    const updated = await fetchUpdateProfile({
      realName: profileForm.realName || undefined,
      email: profileForm.email || undefined,
      phone: profileForm.phone || undefined
    })
    authStore.user = { ...authStore.user, ...updated } as any
    profileForm.realName = updated.realName
    profileForm.email = updated.email
    profileForm.phone = updated.phone
    profileBaseline.value = JSON.stringify({
      realName: profileForm.realName,
      email: profileForm.email,
      phone: profileForm.phone
    })
    notifySuccess('个人资料已保存')
  } catch (error) {
    notifyError(error, '保存个人资料失败')
  } finally {
    savingProfile.value = false
  }
}

function validateProfile() {
  if (profileForm.email && !/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(profileForm.email)) {
    return '邮箱格式不正确'
  }
  if (profileForm.phone && !/^[\d\-+\s()]{6,20}$/.test(profileForm.phone)) {
    return '手机号格式不正确'
  }
  return ''
}

async function loadOrgProfile() {
  try {
    const tenant = await getCurrentTenant()
    Object.assign(orgForm, {
      id: tenant.id,
      name: tenant.name || '',
      shortName: tenant.shortName || '',
      industry: tenant.industry || '',
      contactName: tenant.contactName || '',
      contactPhone: tenant.contactPhone || '',
      contactEmail: tenant.contactEmail || '',
      remark: tenant.remark || '',
      logoUrl: tenant.logoUrl || '',
      website: tenant.website || '',
      scale: tenant.scale || '',
      description: tenant.description || '',
      region: tenant.region || '',
      timezone: tenant.timezone || 'Asia/Shanghai',
      brandColor: tenant.brandColor || '#be123c'
    })
    orgBaseline.value = JSON.stringify({ ...orgForm, id: undefined })
  } catch (error) {
    notifyError(error, '组织资料加载失败')
  }
}

async function saveOrgProfile() {
  if (!orgForm.name?.trim()) {
    notifyError('', '企业名称不能为空')
    return
  }
  if (orgForm.website && !/^https?:\/\/.+/.test(orgForm.website)) {
    notifyError('', '官网地址必须以 http:// 或 https:// 开头')
    return
  }
  savingOrg.value = true
  try {
    const payload: TenantUpdateRequest = {
      name: orgForm.name.trim(),
      shortName: orgForm.shortName || undefined,
      industry: orgForm.industry || undefined,
      contactName: orgForm.contactName || undefined,
      contactPhone: orgForm.contactPhone || undefined,
      contactEmail: orgForm.contactEmail || undefined,
      remark: orgForm.remark || undefined,
      logoUrl: orgForm.logoUrl || undefined,
      website: orgForm.website || undefined,
      scale: orgForm.scale || undefined,
      description: orgForm.description || undefined,
      region: orgForm.region || undefined,
      timezone: orgForm.timezone || undefined,
      brandColor: orgForm.brandColor || undefined
    }
    const updated = await updateCurrentTenant(payload)
    Object.assign(orgForm, {
      id: updated.id,
      name: updated.name || '',
      shortName: updated.shortName || '',
      industry: updated.industry || '',
      contactName: updated.contactName || '',
      contactPhone: updated.contactPhone || '',
      contactEmail: updated.contactEmail || '',
      remark: updated.remark || '',
      logoUrl: updated.logoUrl || '',
      website: updated.website || '',
      scale: updated.scale || '',
      description: updated.description || '',
      region: updated.region || '',
      timezone: updated.timezone || 'Asia/Shanghai',
      brandColor: updated.brandColor || '#be123c'
    })
    orgBaseline.value = JSON.stringify({ ...orgForm, id: undefined })
    notifySuccess('组织资料已保存')
  } catch (error) {
    notifyError(error, '保存组织资料失败')
  } finally {
    savingOrg.value = false
  }
}

async function loadMembersOverview() {
  if (!isTenantAdmin.value) return
  membersLoading.value = true
  try {
    const page = await getUsers({ pageNo: 1, pageSize: 5 })
    members.value = page.records
    orgMemberCount.value = page.total
  } catch (error) {
    notifyError(error, '成员列表加载失败')
  } finally {
    membersLoading.value = false
  }
}

async function loadSsoOverview() {
  if (!isTenantAdmin.value) return
  ssoLoading.value = true
  try {
    ssoConfigs.value = await getSsoConfigs()
  } catch (error) {
    notifyError(error, 'SSO 配置加载失败')
  } finally {
    ssoLoading.value = false
  }
}

async function loadApiKeys() {
  if (!isTenantAdmin.value) return
  apiKeyLoading.value = true
  try {
    apiKeys.value = await listApiKeys()
    apiKeyCount.value = apiKeys.value.length
  } catch (error) {
    notifyError(error, 'API Key 列表加载失败')
  } finally {
    apiKeyLoading.value = false
  }
}

function openApiKeyDialog() {
  newApiKeyName.value = ''
  newApiKey.value = null
  apiKeyDialogVisible.value = true
}

async function confirmCreateApiKey() {
  if (!newApiKeyName.value.trim()) return
  creatingApiKey.value = true
  try {
    newApiKey.value = await createApiKey(newApiKeyName.value.trim())
    await loadApiKeys()
    notifySuccess('API Key 已创建，请立即复制保管')
  } catch (error) {
    notifyError(error, '创建 API Key 失败')
  } finally {
    creatingApiKey.value = false
  }
}

function closeApiKeyDialog() {
  apiKeyDialogVisible.value = false
  newApiKeyName.value = ''
  newApiKey.value = null
}

// ===== 修改密码 =====
function openPasswordDialog() {
  passwordForm.oldPassword = ''
  passwordForm.newPassword = ''
  passwordForm.confirmPassword = ''
  passwordDialogVisible.value = true
}

function closePasswordDialog() {
  passwordDialogVisible.value = false
}

async function savePassword() {
  if (!passwordForm.oldPassword) {
    notifyError('', '请输入原密码')
    return
  }
  if (!passwordForm.newPassword || passwordForm.newPassword.length < 6) {
    notifyError('', '新密码长度不能少于 6 位')
    return
  }
  if (passwordForm.newPassword !== passwordForm.confirmPassword) {
    notifyError('', '两次输入的新密码不一致')
    return
  }
  savingPassword.value = true
  try {
    await changePassword(passwordForm.oldPassword, passwordForm.newPassword)
    closePasswordDialog()
    notifySuccess('密码修改成功，下次登录请使用新密码')
  } catch (error) {
    notifyError(error, '密码修改失败')
  } finally {
    savingPassword.value = false
  }
}

async function revokeKey(key: ApiKeyListItem) {
  if (!window.confirm(`确定吊销 API Key「${key.keyName}」吗？此操作不可恢复。`)) return
  try {
    await revokeApiKey(key.id)
    await loadApiKeys()
    notifySuccess('API Key 已吊销')
  } catch (error) {
    notifyError(error, '吊销 API Key 失败')
  }
}

async function copyText(text: string) {
  try {
    await navigator.clipboard.writeText(text)
    notifySuccess('已复制到剪贴板')
  } catch {
    notifyError('', '复制失败，请手动选择文本复制')
  }
}

async function loadAuditOverview() {
  if (!isTenantAdmin.value) return
  auditLoading.value = true
  try {
    const page = await getOperationLogs({ pageNo: 1, pageSize: 5 })
    auditLogs.value = page.records
  } catch (error) {
    notifyError(error, '审计日志加载失败')
  } finally {
    auditLoading.value = false
  }
}

async function loadProviders() {
  try {
    providers.value = await listAiProviders()
    settingsStore.setProviders(providers.value)
  } catch (error) {
    notifyError(error, 'AI 引擎配置加载失败')
  }
}

async function loadNotificationSettings() {
  try {
    const result = await getNotificationSettings()
    if (result) {
      settingsStore.setNotificationSettings(result)
      notificationSettings.visibilityChange = result.visibilityChange ?? true
      notificationSettings.competitorReplace = result.competitorReplace ?? true
      notificationSettings.emailNotification = result.emailNotification ?? false
      notificationSettings.recipientEmail = result.recipientEmail ?? ''
      notificationSettings.alertThreshold = result.alertThreshold ?? 30
      notificationSettings.webhookUrl = result.webhookUrl ?? ''
      notificationSettings.smtpHost = result.smtpHost ?? ''
      notificationSettings.smtpPort = result.smtpPort ?? 465
      notificationSettings.smtpUsername = result.smtpUsername ?? ''
      notificationSettings.smtpPassword = ''
      notificationSettings.weeklyDigestEnabled = result.weeklyDigestEnabled ?? false
      smtpPasswordConfigured.value = Boolean(result.smtpPasswordConfigured)
    }
    notificationBaseline.value = JSON.stringify(notificationSettings)
  } catch (error) {
    notifyError(error, '通知设置加载失败')
  }
}

function toggleWeeklyDigest() {
  const enabling = !notificationSettings.weeklyDigestEnabled
  if (enabling) {
    if (!notificationSettings.recipientEmail) {
      notifyError('', '请先填写收件邮箱再开启每周摘要')
      return
    }
    if (!notificationSettings.smtpHost || !notificationSettings.smtpUsername) {
      notifyError('', '请先在下方配置 SMTP 服务器与账号再开启每周摘要')
      return
    }
  }
  notificationSettings.weeklyDigestEnabled = enabling
}

async function saveNotificationSettings() {
  const validationError = validateNotificationSettings()
  if (validationError) {
    notifyError('', validationError)
    return
  }
  savingNotifications.value = true
  try {
    const request: NotificationSettingUpdateRequest = {
      visibilityChange: notificationSettings.visibilityChange,
      competitorReplace: notificationSettings.competitorReplace,
      emailNotification: notificationSettings.emailNotification,
      recipientEmail: notificationSettings.recipientEmail || undefined,
      alertThreshold: notificationSettings.alertThreshold,
      webhookUrl: notificationSettings.webhookUrl || undefined,
      smtpHost: notificationSettings.smtpHost || undefined,
      smtpPort: notificationSettings.smtpPort || undefined,
      smtpUsername: notificationSettings.smtpUsername || undefined,
      smtpPassword: notificationSettings.smtpPassword || undefined,
      weeklyDigestEnabled: notificationSettings.weeklyDigestEnabled
    }
    const result = await updateNotificationSettings(request)
    settingsStore.setNotificationSettings(result)
    if (notificationSettings.smtpPassword) {
      smtpPasswordConfigured.value = Boolean(result.smtpPasswordConfigured)
      notificationSettings.smtpPassword = ''
    }
    notificationBaseline.value = JSON.stringify(notificationSettings)
    notifySuccess('通知设置已保存')
  } catch (error) {
    notifyError(error, '保存通知设置失败，请重试')
  } finally {
    savingNotifications.value = false
  }
}

async function handleSendTestMail() {
  if (!notificationSettings.recipientEmail) {
    notifyError('', '请先输入收件邮箱')
    return
  }
  if (notificationSettingsDirty.value) {
    notifyError('', '请先保存通知与 SMTP 配置，再发送测试邮件')
    return
  }
  testingMail.value = true
  try {
    const res = await sendTestMail(notificationSettings.recipientEmail)
    notifySuccess(res || '测试邮件发送成功！请检查收件箱。')
  } catch (error) {
    notifyError(error, '测试邮件发送失败，请检查发件人账号、端口及授权码')
  } finally {
    testingMail.value = false
  }
}

async function loadAdvancedSettings() {
  try {
    const result = await getAdvancedSettings()
    if (result) {
      advancedSettings.concurrencyLimit = result.concurrencyLimit ?? 5
      advancedSettings.visibilityThreshold = result.visibilityThreshold ?? 30
      advancedSettings.competitorSensitivity = result.competitorSensitivity ?? 'medium'
      advancedSettings.dataRetentionDays = result.dataRetentionDays ?? 90
    }
    // 仅在加载成功后更新脏值基线；失败时保留上一次基线，用户仍可感知设置未加载成功
    advancedBaseline.value = JSON.stringify(advancedSettings)
  } catch (error) {
    notifyError(error, '高级设置加载失败')
  }
}

async function saveAdvancedSettings() {
  const validationError = validateAdvancedSettings()
  if (validationError) {
    notifyError('', validationError)
    return
  }
  savingAdvanced.value = true
  try {
    const request: SystemSettingsUpdateRequest = {
      concurrencyLimit: advancedSettings.concurrencyLimit,
      visibilityThreshold: advancedSettings.visibilityThreshold,
      competitorSensitivity: advancedSettings.competitorSensitivity,
      dataRetentionDays: advancedSettings.dataRetentionDays
    }
    await updateAdvancedSettings(request)
    advancedBaseline.value = JSON.stringify(advancedSettings)
    notifySuccess('高级设置已保存')
  } catch (error) {
    notifyError(error, '保存高级设置失败，请重试')
  } finally {
    savingAdvanced.value = false
  }
}

function toggleConfig(code: string) {
  if (editingCode.value === code) {
    editingCode.value = null
  } else {
    editingCode.value = code
    shareToCompany.value = true
    delete editForm[code]
    getFormItem(code)
  }
}

async function testProvider(code: string) {
  const form = editForm[code]
  const request: ProviderUpdateRequest = {
    apiKey: form?.apiKey || undefined
  }

  testingCode.value = code
  try {
    const result = await testAiProvider(code, request)
    connectionResults[code] = result
    if (result.available) {
      notifySuccess(result.message || `${code} 连通性测试通过，API Key 真实有效！`)
    } else {
      notifyError('', result.message || `${code} 测试失败，请检查 API Key 配置`)
    }
  } catch (error: any) {
    notifyError(error, `${code} 连通性测试失败`)
  } finally {
    testingCode.value = null
  }
}

async function saveProvider(code: string) {
  const form = editForm[code]
  if (!form) return

  if (!form.apiKey?.trim()) {
    notifyError('', '请输入新的 API Key')
    return
  }

  const request: ProviderUpdateRequest = {
    apiKey: form.apiKey.trim(),
    sharedToCompany: isTenantAdmin.value ? shareToCompany.value : false
  }

  savingCode.value = code
  try {
    await updateAiProvider(code, request)
    editingCode.value = null
    delete editForm[code]
    await loadProviders()
    notifySuccess(shareToCompany.value && isTenantAdmin.value ? 'API Key 已加密保存并共享给公司成员' : 'API Key 已加密保存')
  } catch (error) {
    notifyError(error, 'API Key 保存失败')
  } finally {
    savingCode.value = null
  }
}

function validateNotificationSettings() {
  if (notificationSettings.alertThreshold < 0 || notificationSettings.alertThreshold > 100) {
    return '告警阈值必须在 0–100% 之间'
  }
  if (notificationSettings.smtpPort < 1 || notificationSettings.smtpPort > 65535) {
    return 'SMTP 端口必须在 1–65535 之间'
  }
  if (notificationSettings.emailNotification) {
    if (!notificationSettings.recipientEmail.trim()) return '启用邮件通知前，请填写收件邮箱'
    if (!notificationSettings.smtpHost.trim() || !notificationSettings.smtpUsername.trim()) {
      return '启用邮件通知前，请完整填写 SMTP 服务器和账号'
    }
    if (!smtpPasswordConfigured.value && !notificationSettings.smtpPassword.trim()) {
      return '启用邮件通知前，请填写 SMTP 授权码或密码'
    }
  }
  const emails = notificationSettings.recipientEmail.split(',').map((item) => item.trim()).filter(Boolean)
  if (emails.some((email) => !/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email))) {
    return '收件邮箱格式不正确，多个邮箱请用英文逗号分隔'
  }
  if (notificationSettings.webhookUrl) {
    try {
      const url = new URL(notificationSettings.webhookUrl)
      if (!['http:', 'https:'].includes(url.protocol)) return 'Webhook 地址必须使用 HTTP 或 HTTPS'
    } catch {
      return 'Webhook 地址格式不正确'
    }
  }
  return ''
}

function validateAdvancedSettings() {
  if (advancedSettings.concurrencyLimit < 1 || advancedSettings.concurrencyLimit > 20) {
    return '全局并发请求限制必须在 1–20 之间'
  }
  if (advancedSettings.visibilityThreshold < 0 || advancedSettings.visibilityThreshold > 100) {
    return '可见度预警阈值必须在 0–100% 之间'
  }
  if (advancedSettings.dataRetentionDays < 7 || advancedSettings.dataRetentionDays > 730) {
    return '数据保留周期必须在 7–730 天之间'
  }
  return ''
}

// ===== 监测计划 =====
async function loadPlans() {
  try {
    plans.value = await listMonitoringPlans()
  } catch (error) {
    notifyError(error, '监测计划加载失败')
  }
}

function openPlanForm(plan?: MonitoringPlan) {
  editingPlanId.value = plan?.id ?? null
  planFormVisible.value = true
  planForm.name = plan?.name ?? ''
  planForm.brandName = plan?.brandName ?? ''
  planForm.brandDomain = plan?.brandDomain ?? ''
  planForm.questionsText = plan?.questions.join('\n') ?? ''
  planForm.providers = plan?.providers
    ? [...plan.providers]
    : providers.value.filter((p) => p.enabled).map((p) => p.code).slice(0, 3)
  planForm.frequency = (plan?.frequency ?? 'DAILY') as PlanFrequency
}

function validatePlanForm() {
  if (!planForm.name.trim()) return '请填写计划名称'
  if (!planForm.brandName.trim()) return '请填写品牌名称'
  const questions = planForm.questionsText.split('\n').map((q) => q.trim()).filter(Boolean)
  if (questions.length === 0) return '请至少填写一个检测问题'
  if (planForm.providers.length === 0) return '请至少选择一个检测平台'
  return ''
}

async function savePlan() {
  const validationError = validatePlanForm()
  if (validationError) {
    notifyError('', validationError)
    return
  }
  savingPlan.value = true
  try {
    const request: MonitoringPlanCreateRequest = {
      name: planForm.name.trim(),
      brandName: planForm.brandName.trim(),
      brandDomain: planForm.brandDomain.trim() || undefined,
      questions: planForm.questionsText.split('\n').map((q) => q.trim()).filter(Boolean),
      providers: planForm.providers,
      frequency: planForm.frequency,
      enabled: true
    }
    if (editingPlanId.value) {
      await updateMonitoringPlan(editingPlanId.value, request)
    } else {
      await createMonitoringPlan(request)
    }
    planFormVisible.value = false
    await loadPlans()
    notifySuccess(editingPlanId.value ? '监测计划已更新' : '监测计划已创建')
  } catch (error) {
    notifyError(error, '保存监测计划失败')
  } finally {
    savingPlan.value = false
  }
}

async function runPlan(plan: MonitoringPlan) {
  runningPlanId.value = plan.id
  try {
    await runMonitoringPlan(plan.id)
    await loadPlans()
    notifySuccess(`已触发「${plan.name}」监测任务，可在「AI 收录抓取」中查看结果`)
  } catch (error) {
    notifyError(error, '触发监测失败')
  } finally {
    runningPlanId.value = null
  }
}

async function togglePlanEnabled(plan: MonitoringPlan) {
  try {
    await updateMonitoringPlan(plan.id, {
      name: plan.name,
      brandName: plan.brandName,
      brandDomain: plan.brandDomain || undefined,
      questions: plan.questions,
      providers: plan.providers,
      frequency: plan.frequency,
      enabled: !plan.enabled
    })
    await loadPlans()
    notifySuccess(`计划「${plan.name}」已${plan.enabled ? '停用' : '启用'}`)
  } catch (error) {
    notifyError(error, '切换计划状态失败')
  }
}

async function removePlan(plan: MonitoringPlan) {
  if (!window.confirm(`确定删除监测计划「${plan.name}」吗？`)) return
  try {
    await deleteMonitoringPlan(plan.id)
    await loadPlans()
    notifySuccess('监测计划已删除')
  } catch (error) {
    notifyError(error, '删除监测计划失败')
  }
}

function frequencyLabel(frequency: string) {
  const labels: Record<string, string> = { HOURLY: '每小时', DAILY: '每天', WEEKLY: '每周', MONTHLY: '每月' }
  return labels[frequency] ?? frequency
}

function formatTime(value?: string | null) {
  if (!value) return ''
  return new Date(value).toLocaleString('zh-CN', { hour12: false })
}

// ===== 市场设置 =====
async function loadMarketSetting() {
  try {
    const result = await getMarketSetting()
    marketSetting.countries = result.countries ?? []
    marketSetting.languages = result.languages ?? []
    marketSetting.priorityCountries = result.priorityCountries ?? []
    marketSetting.targetUsers = result.targetUsers ?? ''
    marketSetting.industry = result.industry ?? ''
    marketSetting.goals = result.goals ?? ''
    marketBaseline.value = JSON.stringify(marketSetting)
  } catch (error) {
    notifyError(error, '市场设置加载失败')
  }
}

async function saveMarketSetting() {
  savingMarket.value = true
  try {
    await updateMarketSetting({
      countries: marketSetting.countries,
      languages: marketSetting.languages,
      priorityCountries: marketSetting.priorityCountries,
      targetUsers: marketSetting.targetUsers || undefined,
      industry: marketSetting.industry || undefined,
      goals: marketSetting.goals || undefined
    })
    marketBaseline.value = JSON.stringify(marketSetting)
    notifySuccess('市场设置已保存，将应用于后续可见度监测')
  } catch (error) {
    notifyError(error, '保存市场设置失败')
  } finally {
    savingMarket.value = false
  }
}

function addChip(field: 'countries' | 'languages' | 'priorityCountries') {
  const inputMap = { countries: countryInput, languages: languageInput, priorityCountries: priorityCountryInput }
  const value = inputMap[field].value.trim()
  if (value && !marketSetting[field].includes(value)) {
    marketSetting[field].push(value)
  }
  inputMap[field].value = ''
}

function togglePreset(field: 'countries' | 'languages', value: string) {
  const list = marketSetting[field]
  const idx = list.indexOf(value)
  if (idx >= 0) {
    list.splice(idx, 1)
  } else {
    list.push(value)
  }
}

onMounted(() => {
  loadProfile()
  loadProviders()
  loadNotificationSettings()
  loadAdvancedSettings()
  loadPlans()
  loadMarketSetting()
  if (isTenantAdmin.value) {
    loadOrgProfile()
    loadMembersOverview()
    loadSsoOverview()
    loadApiKeys()
    loadAuditOverview()
  }
})
</script>

<style scoped>
.settings-page {
  padding: 24px;
  max-width: 1280px;
  margin: 0 auto;
}

/* ===== 页面头部 ===== */
.page-header {
  position: relative;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 24px;
  padding: 28px 32px;
  margin-bottom: 24px;
  border-radius: 18px;
  background: linear-gradient(120deg, #0f172a 0%, #1e3a8a 60%, #be123c 100%);
  color: #fff;
  overflow: hidden;
  box-shadow: 0 12px 32px rgba(15, 23, 42, 0.25);
}

.header-glow {
  position: absolute;
  top: -60px;
  right: -40px;
  width: 240px;
  height: 240px;
  border-radius: 50%;
  background: radial-gradient(circle, rgba(56, 189, 248, 0.35) 0%, transparent 70%);
  pointer-events: none;
}

.page-title-area {
  position: relative;
  display: flex;
  align-items: center;
  gap: 16px;
  z-index: 1;
}

.page-title-icon {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 52px;
  height: 52px;
  border-radius: 14px;
  font-size: 26px;
  background: rgba(255, 255, 255, 0.12);
  border: 1px solid rgba(255, 255, 255, 0.18);
  flex-shrink: 0;
}

.page-title-area h1 {
  font-size: 24px;
  font-weight: 800;
  margin: 0 0 4px;
}

.page-title-area p {
  margin: 0;
  font-size: 13px;
  color: rgba(255, 255, 255, 0.75);
}

.header-stats {
  position: relative;
  display: flex;
  gap: 28px;
  z-index: 1;
}

.header-stat {
  display: flex;
  flex-direction: column;
  align-items: flex-end;
}

.header-stat strong {
  font-size: 24px;
  font-weight: 800;
  line-height: 1.1;
  color: #7dd3fc;
}

.header-stat span {
  margin-top: 4px;
  font-size: 12px;
  color: rgba(255, 255, 255, 0.7);
}

/* ===== 双栏布局 ===== */
.settings-shell {
  display: grid;
  grid-template-columns: 240px 1fr;
  gap: 24px;
  align-items: start;
}

.settings-sidebar {
  position: sticky;
  top: 24px;
  display: flex;
  flex-direction: column;
  gap: 18px;
  background: #fff;
  border: 1px solid #e5e7eb;
  border-radius: 16px;
  padding: 16px 12px;
  box-shadow: 0 2px 12px rgba(15, 23, 42, 0.04);
}

.sidebar-section {
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.section-label {
  padding: 6px 12px 8px;
  font-size: 11px;
  font-weight: 700;
  letter-spacing: 0.6px;
  color: #94a3b8;
  text-transform: uppercase;
}

.nav-item {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 9px 12px;
  border: none;
  background: transparent;
  border-radius: 10px;
  font-size: 13px;
  font-weight: 500;
  color: #475569;
  cursor: pointer;
  transition: all 0.18s;
  text-align: left;
  width: 100%;
}

.nav-item:hover {
  background: #f1f5f9;
  color: #1d4ed8;
}

.nav-item.active {
  background: linear-gradient(120deg, #be123c 0%, #1d4ed8 100%);
  color: #fff;
  box-shadow: 0 4px 12px rgba(37, 99, 235, 0.28);
}

.nav-icon {
  font-size: 15px;
  width: 18px;
  text-align: center;
  flex-shrink: 0;
}

.nav-label {
  flex: 1;
  min-width: 0;
}

.settings-main {
  min-width: 0;
}

/* ===== 内容区 ===== */
.section-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  margin-bottom: 18px;
}

.section-head h2 {
  font-size: 18px;
  font-weight: 700;
  color: #0f172a;
  margin: 0 0 4px;
}

.section-head p {
  margin: 0;
  font-size: 13px;
  color: #94a3b8;
}

/* ===== AI 引擎卡片 ===== */
.engine-list {
  display: grid;
  gap: 16px;
}

.engine-card {
  background: #fff;
  border: 1px solid #e5e7eb;
  border-radius: 16px;
  overflow: hidden;
  box-shadow: 0 2px 12px rgba(15, 23, 42, 0.04);
  transition: box-shadow 0.2s, border-color 0.2s;
}

.engine-card:hover {
  box-shadow: 0 6px 20px rgba(15, 23, 42, 0.08);
  border-color: #c7d2fe;
}

.engine-card.disabled {
  opacity: 0.72;
}

.engine-header {
  display: flex;
  align-items: center;
  gap: 16px;
  padding: 20px 22px;
}

.engine-icon {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 46px;
  height: 46px;
  border-radius: 12px;
  font-size: 24px;
  background: #f1f5f9;
  flex-shrink: 0;
}

.engine-info {
  flex: 1;
  min-width: 0;
}

.engine-name-row {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 6px;
  flex-wrap: wrap;
}

.engine-name-row h3 {
  font-size: 16px;
  font-weight: 700;
  color: #0f172a;
  margin: 0;
}

.model-tag {
  padding: 2px 10px;
  border-radius: 6px;
  font-size: 11px;
  font-weight: 600;
  color: #1d4ed8;
  background: #fbe3e7;
  max-width: 200px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.engine-status-row {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 8px;
  flex-wrap: wrap;
}

.status-badge {
  font-size: 11px;
  font-weight: 600;
  padding: 3px 10px;
  border-radius: 20px;
}

.status-badge.key-ready {
  background: #f0fdf4;
  color: #15803d;
}

.status-badge.key-missing {
  background: #fff7ed;
  color: #ea580c;
}

.status-badge.enabled {
  background: #fde9ec;
  color: #be123c;
}

.status-badge.disabled {
  background: #f3f4f6;
  color: #6b7280;
}

.status-badge.source-personal {
  background: #f3e8ff;
  color: #7c3aed;
}

.status-badge.source-company {
  background: #ecfeff;
  color: #0891b2;
}

.status-badge.source-platform {
  background: #fef3c7;
  color: #b45309;
}

.engine-meta {
  display: flex;
  flex-wrap: wrap;
  gap: 6px 18px;
  font-size: 12px;
  color: #94a3b8;
}

.engine-meta span::before {
  content: '·';
  margin-right: 6px;
  color: #cbd5e1;
}

.engine-meta span:first-child::before {
  content: '';
  margin: 0;
}

.engine-actions {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-shrink: 0;
  flex-wrap: wrap;
  justify-content: flex-end;
}

/* ===== 启用/停用开关 ===== */
.enable-toggle {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  padding: 8px 14px;
  border-radius: 20px;
  border: 1px solid #e5e7eb;
  background: #f9fafb;
  font-size: 12px;
  font-weight: 600;
  color: #6b7280;
  cursor: pointer;
  transition: all 0.2s;
}

.enable-toggle .toggle-dot {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  background: #9ca3af;
  transition: background 0.2s;
}

.enable-toggle.on {
  background: #fde9ec;
  border-color: #bfdbfe;
  color: #be123c;
}

.enable-toggle.on .toggle-dot {
  background: #be123c;
}

.enable-toggle:disabled {
  opacity: 0.6;
  cursor: not-allowed;
}

.config-btn {
  padding: 8px 16px;
  border: 1px solid #d1d5db;
  background: #fff;
  color: #3b342b;
  border-radius: 8px;
  cursor: pointer;
  font-size: 13px;
  font-weight: 600;
  transition: all 0.2s;
  white-space: nowrap;
}

.config-btn:hover:not(:disabled) {
  border-color: #be123c;
  color: #be123c;
  background: #fde9ec;
}

.config-btn.active {
  background: #be123c;
  border-color: #be123c;
  color: #fff;
}

.config-btn:disabled {
  opacity: 0.6;
  cursor: not-allowed;
}

.config-btn.danger {
  border-color: #fecaca;
  color: #dc2626;
  background: #fef2f2;
}

.config-btn.danger:hover:not(:disabled) {
  background: #fee2e2;
  border-color: #fca5a5;
}

/* ===== 引擎配置表单 ===== */
.engine-config {
  padding: 20px 22px;
  border-top: 1px solid #f1f5f9;
  background: #fafbff;
}

.key-config-intro {
  display: flex;
  flex-direction: column;
  gap: 5px;
  margin-bottom: 16px;
}

.key-config-intro strong { color: #0f172a; font-size: 14px; }
.key-config-intro span { color: #64748b; font-size: 12px; }

.connection-result {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-top: 14px;
  padding: 12px 14px;
  border-radius: 10px;
  font-size: 13px;
}
.connection-result span { flex: 1; }
.connection-result small { white-space: nowrap; opacity: .78; }
.connection-result.is-success { color: #047857; background: #f0fdf4; border: 1px solid #a7f3d0; }
.connection-result.is-error { color: #b91c1c; background: #fef2f2; border: 1px solid #fecaca; }

.config-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 14px 24px;
}

.config-grid.single-col {
  grid-template-columns: 1fr;
}

@media (max-width: 768px) {
  .config-grid {
    grid-template-columns: 1fr;
  }
}

.config-row {
  display: flex;
  align-items: center;
  gap: 12px;
}

.config-row label {
  width: 96px;
  font-size: 13px;
  color: #64748b;
  flex-shrink: 0;
}

.config-row input {
  flex: 1;
  min-width: 0;
  padding: 9px 12px;
  border: 1px solid #e6dccb;
  border-radius: 8px;
  font-size: 13px;
  outline: none;
  transition: border-color 0.2s;
}

.config-row input:focus {
  border-color: #be123c;
  box-shadow: 0 0 0 3px rgba(37, 99, 235, 0.1);
}

.config-row input:disabled {
  background: #f8fafc;
  color: #94a3b8;
  cursor: not-allowed;
}

.input-group {
  flex: 1;
  position: relative;
  min-width: 0;
}

.input-group input {
  width: 100%;
}

.configured-hint {
  position: absolute;
  right: 12px;
  top: 50%;
  transform: translateY(-50%);
  color: #15803d;
  font-size: 12px;
  font-weight: 600;
}

.config-enable {
  flex: 1;
  justify-content: center;
}

.config-actions {
  display: flex;
  justify-content: flex-end;
  gap: 12px;
  margin-top: 18px;
  padding-top: 16px;
  border-top: 1px dashed #e6dccb;
}

/* ===== 按钮 ===== */
.test-btn,
.save-btn {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  padding: 9px 20px;
  border: none;
  border-radius: 8px;
  cursor: pointer;
  font-size: 13px;
  font-weight: 600;
  transition: all 0.2s;
}

.test-btn {
  background: #f1f5f9;
  color: #475569;
  border: 1px solid #e6dccb;
}

.test-btn:hover:not(:disabled) {
  background: #e6dccb;
}

.save-btn {
  background: #be123c;
  color: #fff;
}

.save-btn:hover:not(:disabled) {
  background: #1d4ed8;
}

.test-btn:disabled,
.save-btn:disabled {
  opacity: 0.6;
  cursor: not-allowed;
}

/* ===== 设置分组 ===== */
.settings-group {
  background: #fff;
  border: 1px solid #e5e7eb;
  border-radius: 16px;
  padding: 8px 24px;
  box-shadow: 0 2px 12px rgba(15, 23, 42, 0.04);
  margin-bottom: 16px;
}

.group-title {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 18px 0 6px;
  font-size: 14px;
  font-weight: 700;
  color: #0f172a;
}

.group-icon {
  font-size: 16px;
}

.setting-item {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 24px;
  padding: 16px 0;
  border-bottom: 1px solid #f1f5f9;
}

.setting-item:last-child {
  border-bottom: none;
}

.setting-info {
  flex: 1;
  min-width: 0;
}

.setting-info h3 {
  font-size: 14px;
  font-weight: 600;
  color: #1e293b;
  margin: 0 0 4px;
}

.setting-info p {
  font-size: 12px;
  color: #94a3b8;
  margin: 0;
}

.setting-control {
  display: flex;
  align-items: center;
  flex-shrink: 0;
}

.toggle {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  padding: 7px 16px;
  border-radius: 20px;
  border: 1px solid #e6dccb;
  background: #f8fafc;
  color: #94a3b8;
  cursor: pointer;
  font-size: 12px;
  font-weight: 600;
  transition: all 0.2s;
  flex-shrink: 0;
}

.toggle .toggle-dot {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  background: #cbd5e1;
  transition: background 0.2s;
}

.toggle.on {
  background: #be123c;
  border-color: #be123c;
  color: #fff;
}

.toggle.on .toggle-dot {
  background: #fff;
}

.number-input {
  width: 120px;
  padding: 9px 12px;
  border: 1px solid #e6dccb;
  border-radius: 8px;
  font-size: 13px;
  text-align: center;
  outline: none;
  transition: border-color 0.2s;
}

.number-input:focus,
.select-input:focus,
.text-input:focus {
  border-color: #be123c;
  box-shadow: 0 0 0 3px rgba(37, 99, 235, 0.1);
}

.select-input {
  padding: 9px 12px;
  border: 1px solid #e6dccb;
  border-radius: 8px;
  font-size: 13px;
  background: #fff;
  min-width: 200px;
  outline: none;
}

.text-input {
  width: 320px;
  max-width: 60%;
  padding: 9px 12px;
  border: 1px solid #e6dccb;
  border-radius: 8px;
  font-size: 13px;
  outline: none;
  transition: border-color 0.2s;
}

.smtp-actions {
  align-items: center;
  gap: 16px;
}

.smtp-hint {
  font-size: 12px;
  color: #94a3b8;
}

.share-checkbox {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-top: 12px;
  font-size: 13px;
  color: #334155;
  cursor: pointer;
  user-select: none;
}

.share-checkbox input[type="checkbox"] {
  width: 15px;
  height: 15px;
  accent-color: #be123c;
  cursor: pointer;
}

.default-tag {
  padding: 2px 9px;
  border-radius: 999px;
  background: #ede9fe;
  color: #6d28d9;
  font-size: 11px;
  font-weight: 700;
}

.secret-status {
  flex-shrink: 0;
  padding: 4px 9px;
  border-radius: 999px;
  background: #f0fdf4;
  color: #047857;
  font-size: 12px;
  font-weight: 700;
}

.spinner {
  width: 13px;
  height: 13px;
  border: 2px solid rgba(37, 99, 235, 0.25);
  border-top-color: #be123c;
  border-radius: 50%;
  animation: spin 0.8s linear infinite;
  flex-shrink: 0;
}

.spinner.light {
  border-color: rgba(255, 255, 255, 0.35);
  border-top-color: #fff;
}

@keyframes spin {
  to {
    transform: rotate(360deg);
  }
}

.default-provider-btn {
  padding: 8px 12px;
  border: 1px solid #ddd6fe;
  border-radius: 8px;
  background: #f5f3ff;
  color: #6d28d9;
  font-size: 12px;
  font-weight: 700;
  cursor: pointer;
}

.default-provider-btn:disabled {
  border-color: #e5e7eb;
  background: #f9fafb;
  color: #9ca3af;
  cursor: not-allowed;
}

/* ===== 监测计划与市场设置 ===== */
.plan-form .config-row {
  padding: 14px 0;
}

.question-area {
  align-items: flex-start !important;
}

.question-area label {
  padding-top: 6px;
}

.question-area textarea,
.goals-input {
  flex: 1;
  width: 100%;
  max-width: none;
  padding: 9px 12px;
  border: 1px solid #e6dccb;
  border-radius: 8px;
  font-size: 13px;
  font-family: inherit;
  line-height: 1.6;
  outline: none;
  resize: vertical;
  transition: border-color 0.2s;
}

.question-area textarea:focus,
.goals-input:focus {
  border-color: #be123c;
  box-shadow: 0 0 0 3px rgba(37, 99, 235, 0.1);
}

.provider-checkboxes {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  flex: 1;
}

.provider-option {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 6px 12px;
  border: 1px solid #e6dccb;
  border-radius: 20px;
  background: #f8fafc;
  font-size: 12px;
  color: #475569;
  cursor: pointer;
  transition: all 0.2s;
  user-select: none;
}

.provider-option:has(input:checked) {
  border-color: #be123c;
  background: #fde9ec;
  color: #be123c;
}

.provider-option input {
  accent-color: #be123c;
}

.empty-state {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 12px;
  padding: 56px 24px;
  border: 1px dashed #e6dccb;
  border-radius: 16px;
  background: #fafbfc;
  color: #94a3b8;
  font-size: 13px;
}

.empty-icon {
  font-size: 40px;
}

.plan-error {
  margin-top: 8px;
  font-size: 12px;
  color: #dc2626;
  background: #fef2f2;
  border: 1px solid #fecaca;
  border-radius: 8px;
  padding: 6px 10px;
  display: inline-block;
  word-break: break-all;
}

.chip-editor {
  flex: 1;
  max-width: 60%;
}

.chips {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
  margin-bottom: 8px;
}

.chip {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  padding: 4px 10px;
  border-radius: 999px;
  background: #fde9ec;
  border: 1px solid #bfdbfe;
  color: #1d4ed8;
  font-size: 12px;
  font-weight: 600;
}

.chip-remove {
  border: none;
  background: transparent;
  color: #1d4ed8;
  cursor: pointer;
  font-size: 14px;
  line-height: 1;
  padding: 0 2px;
}

.chip-remove:hover {
  color: #dc2626;
}

.chip-input-row {
  display: flex;
  gap: 8px;
  margin-bottom: 10px;
}

.chip-input-row input {
  flex: 1;
  min-width: 0;
  padding: 8px 12px;
  border: 1px solid #e6dccb;
  border-radius: 8px;
  font-size: 13px;
  outline: none;
  transition: border-color 0.2s;
}

.chip-input-row input:focus {
  border-color: #be123c;
  box-shadow: 0 0 0 3px rgba(37, 99, 235, 0.1);
}

.quick-options {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
}

.quick-option {
  padding: 4px 10px;
  border: 1px solid #e6dccb;
  border-radius: 999px;
  background: #f8fafc;
  color: #64748b;
  font-size: 12px;
  cursor: pointer;
  transition: all 0.2s;
}

.quick-option:hover {
  border-color: #be123c;
  color: #be123c;
}

.quick-option.active {
  background: #be123c;
  border-color: #be123c;
  color: #fff;
}

.goals-item {
  align-items: flex-start;
}

.goals-item .setting-info {
  padding-top: 8px;
}

/* ===== 个人/组织资料 ===== */
.profile-hero {
  display: flex;
  align-items: center;
  gap: 16px;
  padding: 16px 0;
  border-bottom: 1px solid #f1f5f9;
  margin-bottom: 8px;
}

.avatar {
  width: 56px;
  height: 56px;
  border-radius: 14px;
  background: linear-gradient(120deg, #be123c, #1d4ed8);
  color: #fff;
  font-size: 22px;
  font-weight: 700;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}

.avatar.small {
  width: 32px;
  height: 32px;
  border-radius: 8px;
  font-size: 13px;
}

.avatar.org-avatar {
  background: #be123c;
}

.profile-meta h3 {
  font-size: 16px;
  font-weight: 700;
  color: #0f172a;
  margin: 0 0 4px;
}

.profile-meta p {
  font-size: 12px;
  color: #64748b;
  margin: 2px 0;
}

.muted {
  color: #94a3b8 !important;
  font-size: 12px;
}

.color-row {
  display: flex;
  gap: 8px;
  flex: 1;
  align-items: center;
}

.color-picker {
  width: 40px !important;
  height: 36px;
  padding: 2px !important;
  border: 1px solid #e6dccb;
  border-radius: 8px;
  background: #fff;
  cursor: pointer;
}

.color-text {
  width: 120px !important;
  max-width: 120px;
}

/* ===== 成员列表 ===== */
.member-list {
  padding: 0 24px 8px;
}

.member-row {
  display: grid;
  grid-template-columns: 2fr 1fr 1fr 1fr;
  gap: 16px;
  align-items: center;
  padding: 14px 0;
  border-bottom: 1px solid #f1f5f9;
  font-size: 13px;
}

.member-row:last-child {
  border-bottom: none;
}

.member-head {
  font-size: 11px;
  font-weight: 700;
  color: #94a3b8;
  text-transform: uppercase;
  letter-spacing: 0.5px;
  padding: 14px 0 10px;
  border-bottom: 1px solid #e5e7eb;
}

.member-user {
  display: flex;
  align-items: center;
  gap: 10px;
}

.member-name {
  font-weight: 600;
  color: #1e293b;
}

.api-head {
  grid-template-columns: 2fr 1fr 1.5fr 1fr;
}

.api-row {
  grid-template-columns: 2fr 1fr 1.5fr 1fr;
}

/* ===== API Key 弹窗 ===== */
.modal-mask {
  position: fixed;
  inset: 0;
  background: rgba(15, 23, 42, 0.5);
  display: flex;
  align-items: center;
  justify-content: center;
  z-index: 1000;
  padding: 24px;
}

.modal-card {
  background: #fff;
  border-radius: 16px;
  padding: 24px;
  width: 480px;
  max-width: 100%;
  box-shadow: 0 24px 48px rgba(15, 23, 42, 0.25);
}

.modal-card h3 {
  margin: 0 0 16px;
  font-size: 16px;
  font-weight: 700;
}

.key-result {
  display: flex;
  flex-direction: column;
  gap: 12px;
  margin: 12px 0;
}

.key-box {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 10px 12px;
  background: #f8fafc;
  border: 1px dashed #cbd5e1;
  border-radius: 8px;
  font-family: 'SFMono-Regular', Consolas, monospace;
  font-size: 12px;
  word-break: break-all;
}

.key-box code {
  flex: 1;
  color: #0f172a;
}

/* ===== 审计日志 ===== */
.audit-item {
  display: flex;
  justify-content: space-between;
  gap: 16px;
  padding: 14px 0;
  border-bottom: 1px solid #f1f5f9;
}

.audit-item:last-child {
  border-bottom: none;
}

.audit-main {
  flex: 1;
  min-width: 0;
}

.audit-title {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 4px;
  font-size: 13px;
  flex-wrap: wrap;
}

.audit-meta {
  text-align: right;
  font-size: 12px;
  color: #64748b;
  flex-shrink: 0;
}

/* ===== 响应式 ===== */
@media (max-width: 960px) {
  .settings-shell {
    grid-template-columns: 1fr;
  }

  .settings-sidebar {
    position: static;
    flex-direction: row;
    overflow-x: auto;
    padding: 10px;
  }

  .sidebar-section {
    flex-direction: row;
    flex-shrink: 0;
  }

  .section-label {
    display: none;
  }

  .nav-item {
    white-space: nowrap;
  }
}

@media (max-width: 900px) {
  .page-header {
    flex-direction: column;
    align-items: flex-start;
  }

  .header-stats {
    gap: 24px;
  }

  .header-stat {
    align-items: flex-start;
  }

  .engine-header {
    flex-wrap: wrap;
  }

  .engine-actions {
    width: 100%;
    justify-content: flex-end;
  }

  .text-input {
    width: 100%;
    max-width: 100%;
  }

  .setting-item {
    flex-direction: column;
    align-items: flex-start;
    gap: 12px;
  }

  .setting-control {
    width: 100%;
  }

  .chip-editor {
    max-width: 100%;
  }

  .member-row,
  .api-row {
    grid-template-columns: 1fr;
    gap: 6px;
  }

  .member-head,
  .api-head {
    display: none;
  }
}
</style>
