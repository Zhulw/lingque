<template>
  <div class="settings-page">
    <!-- 页面头部 -->
    <div class="page-header">
      <div class="header-glow"></div>
      <div class="page-title-area">
        <div class="page-title-icon">⚙️</div>
        <div>
          <h1>个人设置</h1>
          <p>配置你自己的 AI 模型、邮箱通知与运行参数；所有配置仅对当前账号生效</p>
        </div>
      </div>
      <div class="header-stats">
        <div class="header-stat">
          <strong>{{ enabledCount }}</strong>
          <span>已启用引擎</span>
        </div>
        <div class="header-stat">
          <strong>{{ providers.length }}</strong>
          <span>可用引擎</span>
        </div>
        <div class="header-stat">
          <strong>{{ configuredKeyCount }}</strong>
          <span>已配置 Key</span>
        </div>
      </div>
    </div>

    <!-- Tab 导航 -->
    <div class="settings-tabs">
      <button
        v-for="tab in tabs"
        :key="tab.key"
        :class="['tab-btn', { active: activeTab === tab.key }]"
        @click="switchTab(tab.key)"
      >
        <span class="tab-icon">{{ tab.icon }}</span>
        <span>{{ tab.label }}</span>
      </button>
    </div>

    <div class="settings-content">
      <!-- ===== AI 引擎配置 ===== -->
      <template v-if="activeTab === 'ai-engines'">
        <div class="section-head">
          <div>
            <h2>AI 引擎配置</h2>
            <p>配置各 AI 服务商的 API Key、模型与调用参数，配置后可测试连通性</p>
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
                    class="status-badge"
                    :class="provider.enabled ? 'enabled' : 'disabled'"
                  >
                    {{ provider.enabled ? '已启用' : '已停用' }}
                  </span>
                </div>
                <div class="engine-meta">
                  <span>每日限额 {{ provider.dailyLimit ?? '不限制' }}</span>
                  <span>并发 {{ provider.concurrencyLimit ?? 1 }}</span>
                  <span>超时 {{ provider.timeoutSeconds ?? 60 }}s</span>
                  <span>重试 {{ provider.maxRetries ?? 2 }} 次</span>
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
                  class="enable-toggle"
                  :class="{ on: provider.enabled }"
                  :disabled="togglingCode === provider.code"
                  @click="toggleProviderEnabled(provider)"
                >
                  <span class="toggle-dot"></span>
                  {{ provider.enabled ? '已启用' : '已停用' }}
                </button>
                <button
                  class="config-btn"
                  :class="{ active: editingCode === provider.code }"
                  @click="toggleConfig(provider.code)"
                >
                  {{ editingCode === provider.code ? '收起配置' : '配置' }}
                </button>
              </div>
            </div>

            <div v-if="editingCode === provider.code" class="engine-config">
              <div class="config-grid">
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
                <div class="config-row">
                  <label>Base URL</label>
                  <input
                    type="text"
                    v-model="getFormItem(provider.code).baseUrl"
                    placeholder="https://api.example.com"
                  />
                </div>
                <div class="config-row">
                  <label>模型</label>
                  <input
                    type="text"
                    v-model="getFormItem(provider.code).model"
                    placeholder="例如: deepseek-chat"
                  />
                </div>
                <div class="config-row">
                  <label>超时时间(秒)</label>
                  <input
                    type="number"
                    v-model.number="getFormItem(provider.code).timeoutSeconds"
                    min="10"
                    max="300"
                  />
                </div>
                <div class="config-row">
                  <label>重试次数</label>
                  <input
                    type="number"
                    v-model.number="getFormItem(provider.code).maxRetries"
                    min="0"
                    max="5"
                  />
                </div>
                <div class="config-row">
                  <label>每日限额(次)</label>
                  <input
                    type="number"
                    v-model.number="getFormItem(provider.code).dailyLimit"
                    min="0"
                    placeholder="0 表示不限制"
                  />
                </div>
                <div class="config-row">
                  <label>并发限制</label>
                  <input
                    type="number"
                    v-model.number="getFormItem(provider.code).concurrencyLimit"
                    min="1"
                    max="50"
                  />
                </div>
                <div class="config-row">
                  <label>启用引擎</label>
                  <button
                    class="enable-toggle config-enable"
                    :class="{ on: getFormItem(provider.code).enabled }"
                    @click="getFormItem(provider.code).enabled = !getFormItem(provider.code).enabled"
                  >
                    <span class="toggle-dot"></span>
                    {{ getFormItem(provider.code).enabled ? '启用' : '停用' }}
                  </button>
                </div>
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
                  {{ savingCode === provider.code ? '保存中...' : '保存配置' }}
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

        <!-- 新建/编辑计划表单 -->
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

        <!-- 空状态 -->
        <div v-if="plans.length === 0 && !planFormVisible" class="empty-state">
          <div class="empty-icon">🗓️</div>
          <p>还没有监测计划，点击「新建监测计划」开始配置自动监测</p>
        </div>

        <!-- 计划列表 -->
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
            <p>调整平台运行参数，以下选项会同步到服务器并保留浏览器降级备份</p>
          </div>
          <button
            class="save-btn"
            :disabled="savingAdvanced"
            @click="saveAdvancedSettings"
          >
            <span v-if="savingAdvanced" class="spinner light"></span>
            {{ savingAdvanced ? '保存中...' : '保存高级设置' }}
          </button>
        </div>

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
              />
            </div>
          </div>
          <div class="setting-item">
            <div class="setting-info">
              <h3>竞品替代敏感度</h3>
              <p>竞品排名变化幅度超过此百分比时触发通知</p>
            </div>
            <div class="setting-control">
              <select v-model="advancedSettings.competitorSensitivity" class="select-input">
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
              <select v-model.number="advancedSettings.dataRetentionDays" class="select-input">
                <option :value="30">30 天</option>
                <option :value="90">90 天</option>
                <option :value="180">180 天</option>
                <option :value="365">365 天</option>
              </select>
            </div>
          </div>
        </div>
      </template>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, ref, reactive, onMounted } from 'vue'
import { listAiProviders, testAiProvider, updateAiProvider, type AiProviderConfig, type ProviderUpdateRequest } from '@/api/ai-providers'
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
import { useUnsavedChangesGuard } from '@/composables/useUnsavedChangesGuard'
import { notifyError, notifySuccess } from '@/utils/feedback'
import { useSettingsStore } from '@/stores/settings'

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

const tabs = [
  { key: 'ai-engines', label: 'AI引擎配置', icon: '🤖' },
  { key: 'notifications', label: '通知设置', icon: '🔔' },
  { key: 'monitoring', label: '监测计划', icon: '🗓️' },
  { key: 'market', label: '市场设置', icon: '🌍' },
  { key: 'advanced', label: '高级设置', icon: '🚀' }
]

const settingsStore = useSettingsStore()

const activeTab = ref('ai-engines')
const providers = ref<AiProviderConfig[]>([])
const editingCode = ref<string | null>(null)
const editForm = reactive<Record<string, ProviderEditForm>>({})
const testingMail = ref(false)
const savingNotifications = ref(false)
const savingAdvanced = ref(false)
const testingCode = ref<string | null>(null)
const savingCode = ref<string | null>(null)
const togglingCode = ref<string | null>(null)
const smtpPasswordConfigured = ref(false)

const enabledCount = computed(() => providers.value.filter(p => p.enabled).length)
const configuredKeyCount = computed(() => providers.value.filter(p => p.apiKeyStatus === 'configured').length)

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
  smtpPassword: ''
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
    || (!!advancedBaseline.value
      && JSON.stringify(advancedSettings) !== advancedBaseline.value)
})

useUnsavedChangesGuard(hasUnsavedChanges)

function switchTab(key: string) {
  activeTab.value = key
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
      smtpPasswordConfigured.value = Boolean(result.smtpPasswordConfigured)
    }
    notificationBaseline.value = JSON.stringify(notificationSettings)
  } catch (error) {
    notifyError(error, '通知设置加载失败')
  }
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
      smtpPassword: notificationSettings.smtpPassword || undefined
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
  } catch (error) {
    notifyError(error, '高级设置加载失败')
  } finally {
    advancedBaseline.value = JSON.stringify(advancedSettings)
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
    delete editForm[code]
    getFormItem(code)
  }
}

/** 卡片上的启用/停用快捷开关 */
async function toggleProviderEnabled(provider: AiProviderConfig) {
  if (!provider.enabled && provider.apiKeyStatus !== 'configured') {
    editingCode.value = provider.code
    delete editForm[provider.code]
    getFormItem(provider.code)
    notifyError('', '请先填写并保存 API Key，再启用该模型')
    return
  }
  togglingCode.value = provider.code
  try {
    await updateAiProvider(provider.code, { enabled: !provider.enabled })
    await loadProviders()
    notifySuccess(`${provider.name} 已${provider.enabled ? '停用' : '启用'}`)
  } catch (error) {
    notifyError(error, '切换引擎状态失败')
  } finally {
    togglingCode.value = null
  }
}

async function testProvider(code: string) {
  const form = editForm[code]
  const request: ProviderUpdateRequest = {
    enabled: true,
    baseUrl: form?.baseUrl || undefined,
    model: form?.model || undefined,
    apiKey: form?.apiKey || undefined,
    timeoutSeconds: form?.timeoutSeconds || undefined,
    maxRetries: form?.maxRetries || undefined
  }

  testingCode.value = code
  try {
    const result = await testAiProvider(code, request)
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

  const validationError = validateProviderForm(form)
  if (validationError) {
    notifyError('', validationError)
    return
  }

  const request: ProviderUpdateRequest = {
    enabled: form.enabled,
    baseUrl: form.baseUrl || undefined,
    model: form.model || undefined,
    apiKey: form.apiKey || undefined,
    timeoutSeconds: form.timeoutSeconds || undefined,
    maxRetries: form.maxRetries || undefined,
    dailyLimit: form.dailyLimit,
    concurrencyLimit: form.concurrencyLimit || undefined
  }

  savingCode.value = code
  try {
    await updateAiProvider(code, request)
    editingCode.value = null
    delete editForm[code]
    await loadProviders()
    notifySuccess('AI 引擎配置已保存')
  } catch (error) {
    notifyError(error, 'AI 引擎配置保存失败')
  } finally {
    savingCode.value = null
  }
}

function validateProviderForm(form: ProviderEditForm) {
  if ((form.timeoutSeconds ?? 60) < 10 || (form.timeoutSeconds ?? 60) > 300) {
    return 'AI 引擎超时时间必须在 10–300 秒之间'
  }
  if ((form.maxRetries ?? 2) < 0 || (form.maxRetries ?? 2) > 5) {
    return 'AI 引擎重试次数必须在 0–5 次之间'
  }
  if ((form.dailyLimit ?? 0) < 0) return '每日限额不能小于 0'
  if ((form.concurrencyLimit ?? 1) < 1 || (form.concurrencyLimit ?? 1) > 50) {
    return '单引擎并发限制必须在 1–50 之间'
  }
  return ''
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

function formatTime(value?: string) {
  if (!value) return '-'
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
  loadProviders()
  loadNotificationSettings()
  loadAdvancedSettings()
  loadPlans()
  loadMarketSetting()
})
</script>

<style scoped>
.settings-page {
  padding: 24px;
  max-width: 1200px;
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
  background: linear-gradient(120deg, #0f172a 0%, #1e3a8a 60%, #2563eb 100%);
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

/* ===== Tab 导航 ===== */
.settings-tabs {
  display: flex;
  gap: 10px;
  margin-bottom: 20px;
  padding: 6px;
  background: #f1f5f9;
  border-radius: 14px;
  border: 1px solid #eef0f4;
}

.tab-btn {
  display: flex;
  align-items: center;
  gap: 8px;
  flex: 1;
  justify-content: center;
  padding: 11px 16px;
  border: none;
  border-radius: 10px;
  background: transparent;
  font-size: 14px;
  font-weight: 600;
  color: #64748b;
  cursor: pointer;
  transition: all 0.2s;
}

.tab-btn:hover {
  color: #2563eb;
}

.tab-btn.active {
  background: #fff;
  color: #2563eb;
  box-shadow: 0 2px 8px rgba(37, 99, 235, 0.15);
}

.tab-icon {
  font-size: 16px;
}

/* ===== 内容区 ===== */
.settings-content {
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.section-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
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
  background: #dbeafe;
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
}

.status-badge {
  font-size: 11px;
  font-weight: 600;
  padding: 3px 10px;
  border-radius: 20px;
}

.status-badge.key-ready {
  background: #ecfdf5;
  color: #059669;
}

.status-badge.key-missing {
  background: #fff7ed;
  color: #ea580c;
}

.status-badge.enabled {
  background: #eff6ff;
  color: #2563eb;
}

.status-badge.disabled {
  background: #f3f4f6;
  color: #6b7280;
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
  background: #eff6ff;
  border-color: #bfdbfe;
  color: #2563eb;
}

.enable-toggle.on .toggle-dot {
  background: #2563eb;
}

.enable-toggle:disabled {
  opacity: 0.6;
  cursor: not-allowed;
}

.config-btn {
  padding: 8px 16px;
  border: 1px solid #d1d5db;
  background: #fff;
  color: #374151;
  border-radius: 8px;
  cursor: pointer;
  font-size: 13px;
  font-weight: 600;
  transition: all 0.2s;
  white-space: nowrap;
}

.config-btn:hover {
  border-color: #2563eb;
  color: #2563eb;
  background: #eff6ff;
}

.config-btn.active {
  background: #2563eb;
  border-color: #2563eb;
  color: #fff;
}

/* ===== 引擎配置表单 ===== */
.engine-config {
  padding: 20px 22px;
  border-top: 1px solid #f1f5f9;
  background: #fafbff;
}

.config-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 14px 24px;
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
  border: 1px solid #e2e8f0;
  border-radius: 8px;
  font-size: 13px;
  outline: none;
  transition: border-color 0.2s;
}

.config-row input:focus {
  border-color: #2563eb;
  box-shadow: 0 0 0 3px rgba(37, 99, 235, 0.1);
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
  color: #059669;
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
  border-top: 1px dashed #e2e8f0;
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
  border: 1px solid #e2e8f0;
}

.test-btn:hover:not(:disabled) {
  background: #e2e8f0;
}

.save-btn {
  background: #2563eb;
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

/* ===== 通知/高级设置分组 ===== */
.settings-group {
  background: #fff;
  border: 1px solid #e5e7eb;
  border-radius: 16px;
  padding: 8px 24px;
  box-shadow: 0 2px 12px rgba(15, 23, 42, 0.04);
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
  border: 1px solid #e2e8f0;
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
  background: #2563eb;
  border-color: #2563eb;
  color: #fff;
}

.toggle.on .toggle-dot {
  background: #fff;
}

.number-input {
  width: 120px;
  padding: 9px 12px;
  border: 1px solid #e2e8f0;
  border-radius: 8px;
  font-size: 13px;
  text-align: center;
  outline: none;
  transition: border-color 0.2s;
}

.number-input:focus,
.select-input:focus,
.text-input:focus {
  border-color: #2563eb;
  box-shadow: 0 0 0 3px rgba(37, 99, 235, 0.1);
}

.select-input {
  padding: 9px 12px;
  border: 1px solid #e2e8f0;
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
  border: 1px solid #e2e8f0;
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
  background: #ecfdf5;
  color: #047857;
  font-size: 12px;
  font-weight: 700;
}

.spinner {
  width: 13px;
  height: 13px;
  border: 2px solid rgba(37, 99, 235, 0.25);
  border-top-color: #2563eb;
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
  border: 1px solid #e2e8f0;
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
  border-color: #2563eb;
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
  border: 1px solid #e2e8f0;
  border-radius: 20px;
  background: #f8fafc;
  font-size: 12px;
  color: #475569;
  cursor: pointer;
  transition: all 0.2s;
  user-select: none;
}

.provider-option:has(input:checked) {
  border-color: #2563eb;
  background: #eff6ff;
  color: #2563eb;
}

.provider-option input {
  accent-color: #2563eb;
}

.empty-state {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 12px;
  padding: 56px 24px;
  border: 1px dashed #e2e8f0;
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
  background: #eff6ff;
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
  border: 1px solid #e2e8f0;
  border-radius: 8px;
  font-size: 13px;
  outline: none;
  transition: border-color 0.2s;
}

.chip-input-row input:focus {
  border-color: #2563eb;
  box-shadow: 0 0 0 3px rgba(37, 99, 235, 0.1);
}

.quick-options {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
}

.quick-option {
  padding: 4px 10px;
  border: 1px solid #e2e8f0;
  border-radius: 999px;
  background: #f8fafc;
  color: #64748b;
  font-size: 12px;
  cursor: pointer;
  transition: all 0.2s;
}

.quick-option:hover {
  border-color: #2563eb;
  color: #2563eb;
}

.quick-option.active {
  background: #2563eb;
  border-color: #2563eb;
  color: #fff;
}

.goals-item {
  align-items: flex-start;
}

.goals-item .setting-info {
  padding-top: 8px;
}

@media (max-width: 900px) {
  .chip-editor {
    max-width: 100%;
  }
}
</style>
