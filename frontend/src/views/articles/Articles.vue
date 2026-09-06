<template>
  <div class="content-page">
    <ArticlesHero
      @upload="openUploadDialog"
      @create="openCreatePanel"
      @select-preset="handleSelectPreset"
    />

    <ArticleStatsGrid :stats="stats" />
    <ContentPipelinePanel
      :articles="articles"
      :active-filter="activePipelineStage"
      @select-stage="handleSelectPipelineStage"
    />

    <section v-if="showCreatePanel" ref="createPanelRef" class="create-panel">
      <div class="panel-header">
        <div>
          <div class="eyebrow">AI CONTENT GENERATION</div>
          <h2>AI 创作文章</h2>
          <p>围绕品牌知识、关键词、用户问题和可见度风险，生成可沉淀为内容资产的 GEO 文章。</p>
          <div class="brand-context-strip" :class="{ 'is-loading': brandLoading }">
            <span class="brand-context-dot"></span>
            <span v-if="brandLoading">正在读取当前企业品牌档案...</span>
            <template v-else-if="currentBrand">
              <span>本次创作绑定：<strong>{{ currentBrand.brandName || currentBrand.companyName }}</strong></span>
              <span v-if="currentBrand.industry">· {{ currentBrand.industry }}</span>
              <span v-if="currentBrand.mainProducts">· 已加载产品与知识上下文</span>
            </template>
            <template v-else>
              <span>尚未配置企业品牌档案，生成前建议先补充真实品牌信息。</span>
            </template>
            <RouterLink class="brand-context-link" to="/workspace/brand">{{ currentBrand ? '查看档案' : '去配置' }}</RouterLink>
          </div>
        </div>
        <button class="ghost-btn" type="button" @click="showCreatePanel = false">收起</button>
      </div>

      <div v-if="fromVisibilityGap" class="gap-source-bar">
        <b>来自可见度报告缺口</b>
        <span>本次创作已自动关联监测报告中的具体问题，生成时会注入该问题的回答与风险上下文，针对性补足品牌可见度。</span>
      </div>

      <div class="form-grid">
        <label>
          <span>模型供应商</span>
          <select v-model="form.provider">
            <option
              v-for="provider in settingsStore.availableProviders"
              :key="provider.code"
              :value="provider.code"
            >{{ provider.name }} · {{ provider.model }}</option>
            <option v-if="settingsStore.availableProviders.length === 0" value="" disabled>请先到系统设置配置模型</option>
          </select>
        </label>

        <label>
          <span>内容类型</span>
          <select v-model="form.contentType">
            <option value="ARTICLE">GEO 优化文章</option>
            <option value="FAQ">FAQ 内容</option>
            <option value="CASE">案例文章</option>
            <option value="NEWS">新闻稿</option>
          </select>
        </label>

        <label>
          <span>内容模板</span>
          <select v-model="form.templateId">
            <option value="">默认（自由创作）</option>
            <option value="how-to">How-to 指南</option>
            <option value="comparison">对比评测</option>
            <option value="product-page">产品页</option>
            <option value="faq">FAQ 合集</option>
            <option value="listicle">清单 / Listicle</option>
            <option value="news">新闻稿</option>
            <option value="pillar-page">支柱页面</option>
            <option value="thought-leadership">思想领导力</option>
            <option value="case-study">案例研究</option>
            <option value="glossary">术语表</option>
          </select>
        </label>

        <label>
          <span>搜索意图</span>
          <select v-model="form.searchIntent">
            <option value="informational">信息型 — 寻求知识/答案</option>
            <option value="commercial">商业型 — 调研比较/决策前</option>
            <option value="navigational">导航型 — 查找品牌/产品</option>
            <option value="transactional">交易型 — 准备行动/购买</option>
          </select>
        </label>

        <label>
          <span>内容长度</span>
          <select v-model="form.options.length">
            <option value="short">短文</option>
            <option value="standard">标准文章</option>
            <option value="long">深度文章</option>
          </select>
        </label>

        <label>
          <span>语气风格</span>
          <select v-model="form.options.tone">
            <option value="professional">专业可信</option>
            <option value="concise">简洁直接</option>
            <option value="educational">科普解释</option>
            <option value="business">商务转化</option>
          </select>
        </label>
      </div>

      <label class="full-field">
        <span>创作主题</span>
        <input v-model="form.manualTopic" placeholder="例如：企业如何提升 AI 搜索结果中的品牌可见度" />
      </label>

      <label class="full-field">
        <span>创作要求</span>
        <textarea
          v-model="form.prompt"
          rows="5"
          placeholder="请说明文章目标、发布场景、内容结构、需要包含的 FAQ/CTA 等。"
        />
      </label>

      <div class="form-grid">
        <label>
          <span>目标关键词，逗号分隔</span>
          <input v-model="keywordInput" placeholder="例如：产品名称、行业痛点、客户常问问题" />
        </label>

        <label>
          <span>目标读者</span>
          <input v-model="form.targetAudience" placeholder="例如：采购负责人、门店老板、技术决策者" />
        </label>
      </div>

      <div class="option-row">
        <label><input v-model="form.options.includeSummary" type="checkbox" /> 生成摘要</label>
        <label><input v-model="form.options.includeFaq" type="checkbox" /> 生成 FAQ</label>
        <label><input v-model="form.options.includeCta" type="checkbox" /> 生成 CTA</label>
        <label><input v-model="form.options.avoidCompetitorAttack" type="checkbox" /> 避免攻击竞品</label>
        <label><input v-model="form.generateSchema" type="checkbox" /> 生成 Schema.org 标记</label>
        <label><input v-model="form.forceKnowledgeItems" type="checkbox" @change="onForceKnowledgeChange" /> 强制引用知识项</label>
        <label>
          <input v-model="form.options.generateImages" type="checkbox" @change="onImageGenChange" />
          生成文章配图（通义万相）
        </label>
      </div>

      <div v-if="form.options.generateImages" class="option-row">
        <label>
          <span>配图数量</span>
          <select v-model="form.options.imageCount">
            <option :value="1">1 张</option>
            <option :value="2">2 张</option>
            <option :value="3">3 张</option>
          </select>
        </label>
        <small class="option-hint">开启后 AI 将根据文章内容规划插图位置，使用通义万相生成并自动插入正文。</small>
      </div>

      <div v-if="form.forceKnowledgeItems" class="knowledge-select-panel">
        <div class="full-field">
          <span>选择必须引用的品牌知识项（最多 10 条）</span>
          <div class="knowledge-checkbox-list" :class="{ loading: knowledgeItemsLoading }">
            <label v-for="item in brandKnowledgeItems" :key="item.id" class="knowledge-checkbox">
              <input
                v-model="form.knowledgeItemIds"
                type="checkbox"
                :value="item.id"
              />
              <span>{{ categoryLabel(item.category) }} · {{ item.title }} · 引用 {{ item.citationCount ?? 0 }} 次</span>
            </label>
            <small v-if="knowledgeItemsLoading">加载中...</small>
            <small v-else-if="brandKnowledgeItems.length === 0">暂无可用知识项，请先到企业知识库添加。</small>
          </div>
        </div>
      </div>

      <section class="knowledge-context-preview">
        <div class="context-head">
          <div>
            <div class="eyebrow">KNOWLEDGE CONTEXT</div>
            <h3>知识上下文预检</h3>
            <p>生成前检查系统将调用哪些品牌事实、支撑资料和风险约束，避免 AI 脱离企业知识库自由发挥。</p>
          </div>
          <button class="secondary-btn" type="button" :disabled="contextLoading" @click="loadKnowledgeContext">
            {{ contextLoading ? '预检中...' : '预检知识上下文' }}
          </button>
        </div>

        <div v-if="contextError" class="context-error">{{ contextError }}</div>

        <div v-if="knowledgeContext" class="context-body">
          <div class="context-metrics">
            <article>
              <span>知识完整度</span>
              <strong>{{ knowledgeContext.summary.completeness }}%</strong>
            </article>
            <article>
              <span>召回知识项</span>
              <strong>{{ knowledgeContext.knowledgeItems.length }}</strong>
            </article>
            <article>
              <span>知识总量</span>
              <strong>{{ knowledgeContext.summary.total }}</strong>
            </article>
            <article>
              <span>预检关键词</span>
              <strong>{{ knowledgeContext.keyword || '未指定' }}</strong>
            </article>
          </div>

          <div class="context-columns">
            <div class="context-panel">
              <h4>品牌档案</h4>
              <p>
                <strong>{{ knowledgeContext.brandProfile?.brandName || '未设置品牌名称' }}</strong>
                <span v-if="knowledgeContext.brandProfile?.companyName"> · {{ knowledgeContext.brandProfile.companyName }}</span>
              </p>
              <p v-if="knowledgeContext.brandProfile?.industry">行业：{{ knowledgeContext.brandProfile.industry }}</p>
              <p v-if="knowledgeContext.brandProfile?.mainProducts">核心产品 / 服务：{{ knowledgeContext.brandProfile.mainProducts }}</p>
              <p v-if="knowledgeContext.brandProfile?.coreAdvantages">核心优势：{{ knowledgeContext.brandProfile.coreAdvantages }}</p>
              <p v-if="knowledgeContext.brandProfile?.forbiddenWords">禁用词 / 风险表达：{{ knowledgeContext.brandProfile.forbiddenWords }}</p>
              <p v-if="!knowledgeContext.brandProfile?.mainProducts && !knowledgeContext.brandProfile?.coreAdvantages" class="muted">
                品牌档案仍偏薄弱，建议回到企业知识库补充核心服务、优势和风险表达。
              </p>
            </div>

            <div class="context-panel">
              <h4>知识缺口</h4>
              <div v-if="knowledgeContext.missingHints.length === 0" class="muted">暂无明显缺口。</div>
              <ul v-else>
                <li v-for="hint in knowledgeContext.missingHints" :key="hint">{{ hint }}</li>
              </ul>
            </div>
          </div>

          <div class="context-panel">
            <h4>AI 使用约束</h4>
            <ul>
              <li v-for="rule in knowledgeContext.usageGuidelines" :key="rule">{{ rule }}</li>
            </ul>
          </div>

          <div class="context-items">
            <h4>本次将引用的知识项</h4>
            <article v-for="item in knowledgeContext.knowledgeItems" :key="item.id" class="context-item">
              <div class="context-item-top">
                <span>{{ categoryLabel(item.category) }}</span>
                <span>可信度 {{ item.confidenceScore ?? '-' }}</span>
                <span>支撑资料 {{ item.evidences.length }} 个</span>
              </div>
              <strong>{{ item.title }}</strong>
              <p>{{ item.content }}</p>

              <div v-if="item.evidences.length > 0" class="context-evidence-list">
                <div v-for="evidence in item.evidences" :key="evidence.id" class="context-evidence">
                  <span>{{ evidence.assetTitle || evidence.originalName || evidence.fileName || '支撑资料' }}</span>
                  <small>{{ evidence.assetType || '资料' }} · 强度 {{ evidence.evidenceStrength || 3 }}/5</small>
                </div>
              </div>
            </article>
          </div>
        </div>
      </section>

      <div v-if="generating" class="generation-progress">
        <div class="progress-head">
          <span class="progress-stage">{{ stageLabel(generationStage) }}</span>
          <span class="progress-percent">{{ generationProgress }}%</span>
        </div>
        <div class="progress-track">
          <div class="progress-fill" :style="{ width: `${generationProgress}%` }" />
        </div>
        <p v-if="generationStatusText" class="progress-message">{{ generationStatusText }}</p>
      </div>

      <div class="panel-actions">
        <button class="primary-btn" type="button" :disabled="generating || !form.provider" @click="handleGenerate">
          {{ generating ? '生成中...' : '开始生成' }}
        </button>
        <button v-if="generating" class="secondary-btn" type="button" @click="stopGeneration">
          停止等待并重试
        </button>
        <RouterLink v-if="!form.provider" class="error-text" to="/workspace/settings">请先配置并启用至少一个模型</RouterLink>
        <span v-if="!generating && generationStatusText" class="success-text">{{ generationStatusText }}</span>
        <span v-if="generateError" class="error-text">{{ generateError }}</span>
      </div>
    </section>

    <section v-if="generationResult" class="result-panel">
      <div class="result-header">
        <div>
          <div class="eyebrow">GENERATED RESULT</div>
          <h2>{{ generationResult.title }}</h2>
          <p>{{ generationResult.summary }}</p>
        </div>
        <div class="score-card">
          <span>质量评分</span>
          <strong>{{ generationResult.quality?.overallScore ?? '-' }}</strong>
        </div>
      </div>

      <div class="meta-row">
        <span>{{ generationResult.provider }}</span>
        <span>{{ generationResult.model }}</span>
        <span>Tokens {{ generationResult.tokensUsed }}</span>
        <span>{{ durationText }}</span>
      </div>

      <div class="tag-row">
        <span v-for="tag in generationResult.tags" :key="tag">{{ tag }}</span>
      </div>

      <section v-if="generationResult.knowledgeUsage" class="generation-explain">
        <div class="explain-head">
          <div>
            <span class="eyebrow">GENERATION BASIS</span>
            <h3>生成依据</h3>
          </div>
          <span
            class="explain-status"
            :class="{ active: generationResult.knowledgeUsage.knowledgeEnhanced }"
          >
            {{ generationResult.knowledgeUsage.knowledgeEnhanced ? '知识增强已启用' : '未启用知识增强' }}
          </span>
        </div>

        <div class="explain-grid">
          <article class="explain-card">
            <span>召回知识项</span>
            <strong>{{ generationResult.knowledgeUsage.contextKnowledgeCount ?? 0 }}</strong>
            <small>来自统一知识上下文</small>
          </article>
          <article class="explain-card">
            <span>支撑资料</span>
            <strong>{{ generationResult.knowledgeUsage.evidenceCount ?? 0 }}</strong>
            <small>资料与知识项证据关系</small>
          </article>
          <article class="explain-card">
            <span>知识缺口</span>
            <strong>{{ generationResult.knowledgeUsage.missingHintCount ?? 0 }}</strong>
            <small>后续可补充资料</small>
          </article>
          <article class="explain-card">
            <span>总知识输入</span>
            <strong>{{ generationResult.knowledgeUsage.totalCount ?? 0 }}</strong>
            <small>知识项 + 关键词问题</small>
          </article>
        </div>

        <div class="explain-detail">
          <span>企业知识库 {{ generationResult.knowledgeUsage.brandKnowledgeCount ?? 0 }} 条</span>
          <span>关键词问题库 {{ generationResult.knowledgeUsage.keywordQuestionCount ?? 0 }} 条</span>
          <span v-if="generationResult.knowledgeUsage.forceKnowledgeItems">
            强制引用 {{ generationResult.knowledgeUsage.forcedKnowledgeCount ?? 0 }} 条
          </span>
          <span v-if="generationResult.keywords?.length">
            覆盖关键词：{{ generationResult.keywords.join(' / ') }}
          </span>
        </div>

        <div v-if="generationResult.knowledgeUsage.referencedItems?.length" class="referenced-items">
          <h4>实际引用的品牌知识项</h4>
          <ul>
            <li v-for="item in generationResult.knowledgeUsage.referencedItems" :key="item.id">
              {{ categoryLabel(item.category) }} · {{ item.title }}
            </li>
          </ul>
        </div>

        <p v-if="(generationResult.knowledgeUsage.missingHintCount ?? 0) > 0" class="explain-warning">
          当前文章已基于知识库生成，但仍存在知识缺口。建议后续补充品牌核心服务、优势、禁用词或案例资料，提高生成稳定性。
        </p>
      </section>

      <article class="markdown-preview" v-html="renderMarkdown(displayGenerationContent)"></article>

      <div v-if="generationResult.faq?.length" class="faq-block">
        <h3>FAQ</h3>
        <div v-for="item in generationResult.faq" :key="item.question" class="faq-item">
          <strong>{{ item.question }}</strong>
          <p>{{ item.answer }}</p>
        </div>
      </div>

      <div v-if="generationResult.cta" class="cta-block">
        <strong>CTA</strong>
        <p>{{ generationResult.cta }}</p>
      </div>

      <section v-if="generationResult.schemaJsonLd" class="schema-preview">
        <div class="schema-head">
          <div>
            <span class="eyebrow">SCHEMA.ORG JSON-LD</span>
            <h3>结构化数据标记</h3>
          </div>
          <button class="ghost-btn" type="button" @click="copySchema">
            {{ schemaCopied ? '已复制' : '复制' }}
          </button>
        </div>
        <pre class="schema-code">{{ formattedSchema }}</pre>
      </section>

      <div class="quality-grid">
        <div>
          <span>品牌一致性</span>
          <strong>{{ generationResult.quality.brandConsistencyScore }}</strong>
        </div>
        <div>
          <span>关键词覆盖</span>
          <strong>{{ generationResult.quality.keywordCoverageScore }}</strong>
        </div>
        <div>
          <span>结构完整性</span>
          <strong>{{ generationResult.quality.structureScore }}</strong>
        </div>
        <div>
          <span>GEO 适配</span>
          <strong>{{ generationResult.quality.geoRelevanceScore }}</strong>
        </div>
        <div>
          <span>可读性</span>
          <strong>{{ generationResult.quality.readabilityScore ?? '-' }}</strong>
        </div>
        <div>
          <span>实体覆盖</span>
          <strong>{{ generationResult.quality.entityCoverageScore ?? '-' }}</strong>
        </div>
        <div>
          <span>风险控制</span>
          <strong>{{ generationResult.quality.riskScore }}</strong>
        </div>
      </div>

      <section class="geo-workbench-section">
        <div class="workbench-header">
          <div class="eyebrow">GEO WORKBENCH</div>
          <h3>GEO 竞争力工作台</h3>
          <p>从引用分诊断、多模型引用模拟到结构化组件一键注入，全面提高大模型采纳率。</p>
        </div>

        <GeoEnhancementToolbar
          :loading="geoEnhanceLoading"
          @enhance="handleGeoEnhance"
        />

        <div class="geo-workbench-grid">
          <div class="workbench-left">
            <AiCitationSimulator
              :result="geoSimResult"
              :loading="geoSimLoading"
              @simulate="runCitationSimulation($event)"
            />
          </div>
          <div class="workbench-right">
            <GeoAuditSidebar
              :result="geoAuditResult"
              :loading="geoAuditLoading"
              @audit="runGeoAudit()"
              @apply-fix="handleGeoEnhance([$event === 'INJECT_TLDR' ? 'TLDR' : $event === 'INJECT_FACT_TABLE' ? 'FACT_TABLE' : $event === 'INJECT_QA' ? 'DIRECT_QA' : 'SCHEMA'])"
            />
          </div>
        </div>

        <GeoBrandAdvocacyPanel
          :article-title="generationResult?.title"
          :content="generationResult?.content"
          :schema-json-ld="generationResult?.schemaJsonLd"
        />
      </section>

      <div class="panel-actions">
        <button class="secondary-btn" type="button" @click="handleGenerate" :disabled="generating">
          重新生成
        </button>
        <button class="primary-btn" type="button" @click="handleSaveDraft" :disabled="saving || !!savedArticleId">
          {{ savedArticleId ? '已保存草稿' : saving ? '保存中...' : '保存为草稿' }}
        </button>
        <button
          v-if="savedArticleId && publishArticleTarget"
          class="publish-article-btn"
          type="button"
          @click="showPublishPanel = true"
        >
          🚀 打开图文发布
        </button>
        <span v-if="savedArticleId" class="success-text">文章 ID：{{ savedArticleId }}</span>
        <span v-if="saveError" class="error-text">{{ saveError }}</span>
      </div>
    </section>

    <MultiChannelPublishPanel
      v-if="showPublishPanel && publishArticleTarget"
      :article="publishArticleTarget"
      @close="showPublishPanel = false"
    />

    <div v-if="articlesError" class="articles-error">
      <strong>文章资产加载失败</strong>
      <span>{{ articlesError }}。请确认当前账号已加入企业空间（有租户上下文）；平台管理员需切换到具体租户后才可查看文章。</span>
    </div>

    <ArticleTable
      :model-value="filters"
      :articles="articles"
      @update:model-value="updateFilters"
      @search="loadArticles"
      @refresh="loadArticles"
      @open="openArticleDrawer"
      @recheck="handleRecheck"
      @publish="handlePublish"
      @delete="handleDeleteArticle"
    />
  </div>

    <Teleport to="body">
    <div v-if="articleDrawerVisible" class="drawer-mask" @click.self="closeArticleDrawer">
      <aside class="article-drawer">
        <div class="drawer-header">
          <div class="drawer-heading">
            <div class="eyebrow">{{ drawerMode === 'edit' ? 'EDIT ARTICLE' : 'ARTICLE PREVIEW' }}</div>
            <h2>{{ drawerMode === 'edit' ? '编辑文章' : '查看文章' }}</h2>
          </div>
          <div class="drawer-header-right">
            <span v-if="currentArticle && drawerMode === 'view'" class="drawer-status" :class="currentArticle.status">
              {{ statusLabel(currentArticle.status) }}
            </span>
            <button class="drawer-close" type="button" aria-label="关闭" @click="closeArticleDrawer">
              <svg viewBox="0 0 20 20" width="18" height="18" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round">
                <path d="M5 5l10 10M15 5L5 15" />
              </svg>
            </button>
          </div>
        </div>

        <div class="drawer-body">
          <div v-if="articleLoading" class="drawer-loading">
            <span class="spinner"></span>
            <span>文章加载中...</span>
          </div>

        <template v-else>
          <div v-if="drawerMode === 'view' && currentArticle" class="article-view">
            <h1>{{ currentArticle.title }}</h1>
            <p v-if="currentArticle.summary" class="article-summary">{{ currentArticle.summary }}</p>

            <div class="meta-row">
              <span>{{ sourceLabel(currentArticle.sourceType) }}</span>
              <span>{{ reviewLabel(currentArticle.reviewStatus) }}</span>
              <span>{{ publishLabel(currentArticle.publishStatus) }}</span>
              <span>评分 {{ currentArticle.qualityScore ?? '-' }}</span>
            </div>

            <div class="tag-row">
              <span v-for="tag in currentArticle.tags" :key="tag">{{ tag }}</span>
            </div>

            <div class="schema-row">
              <span v-if="currentArticle.schemaJsonLd" class="schema-badge yes">已绑定 Schema</span>
              <span v-else class="schema-badge no">未绑定 Schema</span>
              <button class="link-btn" type="button" @click="goToSchemaForCurrent">
                {{ currentArticle.schemaJsonLd ? '查看 Schema' : '生成 Schema' }}
              </button>
            </div>

            <div v-if="articleGenerationLoading" class="article-generation-loading">
              生成依据加载中...
            </div>

            <section v-if="articleGenerationResult?.knowledgeUsage" class="generation-explain drawer-explain">
              <div class="explain-head">
                <div>
                  <span class="eyebrow">GENERATION TRACE</span>
                  <h3>生成依据</h3>
                </div>
                <span
                  class="explain-status"
                  :class="{ active: articleGenerationResult.knowledgeUsage.knowledgeEnhanced }"
                >
                  {{ articleGenerationResult.knowledgeUsage.knowledgeEnhanced ? '知识增强已启用' : '未启用知识增强' }}
                </span>
              </div>

              <div class="explain-grid">
                <article class="explain-card">
                  <span>召回知识项</span>
                  <strong>{{ articleGenerationResult.knowledgeUsage.contextKnowledgeCount ?? 0 }}</strong>
                  <small>来自统一知识上下文</small>
                </article>
                <article class="explain-card">
                  <span>支撑资料</span>
                  <strong>{{ articleGenerationResult.knowledgeUsage.evidenceCount ?? 0 }}</strong>
                  <small>资料与知识项证据关系</small>
                </article>
                <article class="explain-card">
                  <span>知识缺口</span>
                  <strong>{{ articleGenerationResult.knowledgeUsage.missingHintCount ?? 0 }}</strong>
                  <small>后续可补充资料</small>
                </article>
                <article class="explain-card">
                  <span>总知识输入</span>
                  <strong>{{ articleGenerationResult.knowledgeUsage.totalCount ?? 0 }}</strong>
                  <small>知识项 + 关键词问题</small>
                </article>
              </div>

              <div class="quality-mini" v-if="articleGenerationResult.quality">
                <span>总分 {{ articleGenerationResult.quality.overallScore ?? '-' }}</span>
                <span>品牌一致性 {{ articleGenerationResult.quality.brandConsistencyScore ?? '-' }}</span>
                <span>关键词覆盖 {{ articleGenerationResult.quality.keywordCoverageScore ?? '-' }}</span>
                <span>结构完整性 {{ articleGenerationResult.quality.structureScore ?? '-' }}</span>
                <span>GEO相关性 {{ articleGenerationResult.quality.geoRelevanceScore ?? '-' }}</span>
                <span>风险控制 {{ articleGenerationResult.quality.riskScore ?? '-' }}</span>
              </div>

              <div class="explain-detail">
                <span>企业知识库 {{ articleGenerationResult.knowledgeUsage.brandKnowledgeCount ?? 0 }} 条</span>
                <span>关键词问题库 {{ articleGenerationResult.knowledgeUsage.keywordQuestionCount ?? 0 }} 条</span>
                <span v-if="articleGenerationResult.keywords?.length">
                  覆盖关键词：{{ articleGenerationResult.keywords.join(' / ') }}
                </span>
              </div>
            </section>

            <section class="score-card-panel">
              <div class="explain-head">
                <div>
                  <span class="eyebrow">SCORE CARD</span>
                  <h3>内容评分卡</h3>
                </div>
                <button
                  class="secondary-btn"
                  type="button"
                  :disabled="scoreCardLoading"
                  @click="loadScoreCard"
                >
                  {{ scoreCardLoading ? '计算中...' : '重新评分' }}
                </button>
              </div>

              <div v-if="scoreCardLoading" class="score-loading">评分卡计算中...</div>
              <div v-else-if="scoreCardError" class="score-error">{{ scoreCardError }}</div>
              <div v-else-if="scoreCard" class="score-grid">
                <article class="score-card overall">
                  <span>综合评分</span>
                  <strong>{{ scoreCard.overallScore ?? '-' }}</strong>
                </article>
                <article class="score-card">
                  <span>品牌一致性</span>
                  <strong>{{ scoreCard.brandConsistencyScore ?? '-' }}</strong>
                </article>
                <article class="score-card">
                  <span>关键词覆盖</span>
                  <strong>{{ scoreCard.keywordCoverageScore ?? '-' }}</strong>
                </article>
                <article class="score-card">
                  <span>结构完整性</span>
                  <strong>{{ scoreCard.structureScore ?? '-' }}</strong>
                </article>
                <article class="score-card">
                  <span>GEO 相关性</span>
                  <strong>{{ scoreCard.geoRelevanceScore ?? '-' }}</strong>
                </article>
                <article class="score-card">
                  <span>风险控制</span>
                  <strong>{{ scoreCard.riskScore ?? '-' }}</strong>
                </article>
              </div>

              <div v-if="scoreCard?.issues?.length" class="score-issues">
                <h4>问题</h4>
                <ul>
                  <li v-for="(issue, idx) in scoreCard.issues" :key="idx">{{ issue }}</li>
                </ul>
              </div>

              <div v-if="scoreCard?.suggestions?.length" class="score-suggestions">
                <h4>优化建议</h4>
                <div
                  v-for="(suggestion, idx) in scoreCard.suggestions"
                  :key="idx"
                  class="suggestion-item"
                >
                  <label>
                    <input v-model="selectedSuggestions" type="checkbox" :value="String(idx)" />
                    <span>{{ suggestion }}</span>
                  </label>
                </div>
                <div class="suggestion-actions">
                  <button
                    class="primary-btn"
                    type="button"
                    :disabled="optimizeLoading"
                    @click="handleOptimize(false)"
                  >
                    {{ optimizeLoading ? '优化中...' : '应用选中建议' }}
                  </button>
                  <button
                    class="secondary-btn"
                    type="button"
                    :disabled="optimizeLoading"
                    @click="handleOptimize(true)"
                  >
                    {{ optimizeLoading ? '优化中...' : '一键优化全部' }}
                  </button>
                </div>
              </div>

              <div v-if="optimizeError" class="optimize-error">{{ optimizeError }}</div>

              <div v-if="optimizeResult" class="optimize-result">
                <h4>优化结果</h4>
                <div class="score-compare">
                  <span>优化前 {{ optimizeResult.beforeScore.overallScore }}</span>
                  <span>→</span>
                  <span>优化后 {{ optimizeResult.afterScore.overallScore }}</span>
                </div>
                <p>已应用 {{ optimizeResult.appliedSuggestions.length }} 条建议，已保存为新版本。</p>
              </div>
            </section>

            <section class="monitoring-trend-panel">
              <button
                class="toggle-btn"
                type="button"
                @click="monitoringTrendExpanded = !monitoringTrendExpanded"
              >
                <span>AI 可见性趋势（近 30 天）</span>
                <span>{{ monitoringTrendExpanded ? '收起' : '展开' }}</span>
              </button>

              <div v-if="monitoringTrendExpanded" class="trend-body">
                <div v-if="monitoringTrendLoading" class="trend-loading">加载中...</div>
                <div v-else-if="!monitoringTrend" class="trend-empty">点击展开以加载数据</div>
                <div v-else>
                  <div v-if="!monitoringTrend.hasData" class="trend-empty">
                    暂无近 30 天监控数据
                  </div>
                  <div v-else class="trend-summary">
                    <span>平均提及率 {{ (monitoringTrend.summary?.avgMentionRate ?? 0).toFixed(2) }}</span>
                    <span>平均推荐率 {{ (monitoringTrend.summary?.avgRecommendRate ?? 0).toFixed(2) }}</span>
                    <span>数据点 {{ monitoringTrend.summary?.pointCount ?? 0 }} 个</span>
                  </div>
                  <div v-if="monitoringTrend.hasData" class="trend-table">
                    <table>
                      <thead>
                        <tr>
                          <th>时间</th>
                          <th>平台</th>
                          <th>提及率</th>
                          <th>推荐率</th>
                          <th>提及数</th>
                        </tr>
                      </thead>
                      <tbody>
                        <tr v-for="(point, idx) in monitoringTrend.points" :key="idx">
                          <td>{{ point.recordedAt || '-' }}</td>
                          <td>{{ point.platform || '-' }}</td>
                          <td>{{ point.mentionRate?.toFixed(2) ?? '-' }}</td>
                          <td>{{ point.recommendRate?.toFixed(2) ?? '-' }}</td>
                          <td>{{ point.totalMentions ?? '-' }}</td>
                        </tr>
                      </tbody>
                    </table>
                  </div>
                  <div v-if="monitoringTrend.recommendations?.length" class="trend-recommendations">
                    <h4>优化建议</h4>
                    <ul>
                      <li v-for="(rec, idx) in monitoringTrend.recommendations" :key="idx">{{ rec }}</li>
                    </ul>
                  </div>
                </div>
              </div>
            </section>

            <section class="approval-readonly-panel">
              <button
                class="toggle-btn"
                type="button"
                @click="approvalsExpanded = !approvalsExpanded"
              >
                <span>审批记录</span>
                <span>{{ approvalsExpanded ? '收起' : '展开' }}</span>
              </button>

              <div v-if="approvalsExpanded" class="approval-body">
                <div v-if="approvalLoading" class="approval-loading">加载中...</div>
                <div v-else-if="approvalRecords.length === 0" class="approval-empty">暂无审批记录</div>
                <div v-else class="approval-records">
                  <div v-for="record in approvalRecords" :key="record.id" class="approval-record">
                    <div class="approval-record-top">
                      <span class="approval-record-action" :class="record.action">{{ actionLabel(record.action) }}</span>
                      <span class="approval-record-time">{{ record.createdAt || '-' }}</span>
                    </div>
                    <div class="approval-record-meta">审批人：{{ record.approverName || '-' }}</div>
                    <p v-if="record.comment" class="approval-record-comment">{{ record.comment }}</p>
                  </div>
                </div>
              </div>
            </section>

            <article class="article-content-preview" v-html="renderMarkdown(displayArticleContent)"></article>

            <div class="drawer-actions">
              <button class="secondary-btn" type="button" @click="switchToEdit">编辑文章</button>
            </div>
          </div>

          <div v-if="drawerMode === 'edit'" class="article-edit">
            <label class="full-field">
              <span>文章标题</span>
              <input v-model="editor.title" placeholder="请输入文章标题" />
            </label>

            <label class="full-field">
              <span>文章摘要</span>
              <textarea v-model="editor.summary" rows="3" placeholder="请输入文章摘要" />
            </label>

            <label class="full-field">
              <span>正文内容</span>
              <textarea v-model="editor.content" rows="16" placeholder="请输入正文内容，支持 Markdown 文本" />
            </label>

            <ArticleImageStudio
              v-if="editor.id"
              :article-id="editor.id"
              :title="editor.title"
              :summary="editor.summary"
              :content="editor.content"
              @insert="insertGeneratedImage"
            />

            <div class="form-grid">
              <label>
                <span>标签，逗号分隔</span>
                <input v-model="editor.tagsInput" placeholder="GEO, AI搜索, 品牌可见度" />
              </label>

              <label>
                <span>关键词，逗号分隔</span>
                <input v-model="editor.keywordsInput" placeholder="GEO优化, AI可见度" />
              </label>
            </div>

            <label class="full-field">
              <span>文章状态</span>
              <select v-model="editor.status">
                <option value="DRAFT">草稿</option>
                <option value="IN_REVIEW">审核中</option>
                <option value="APPROVED">已通过</option>
                <option value="PUBLISHED">已发布</option>
                <option value="ARCHIVED">已归档</option>
              </select>
            </label>

            <div class="form-grid">
              <label>
                <span>任务负责人</span>
                <select v-model="editor.assigneeId" @focus="loadMemberOptions">
                  <option value="">未指派</option>
                  <option v-for="user in memberOptions" :key="String(user.id)" :value="String(user.id)">
                    {{ memberDisplayName(user) }}
                  </option>
                </select>
              </label>

              <label>
                <span>截止时间</span>
                <input v-model="editor.dueDate" type="datetime-local" />
              </label>
            </div>

            <p v-if="editor.assigneeId" class="assignee-hint">负责人：{{ editor.assigneeName || memberOptions.find(u => String(u.id) === editor.assigneeId)?.realName || memberOptions.find(u => String(u.id) === editor.assigneeId)?.username || '已选成员' }}</p>

            <section class="approval-panel">
              <div class="approval-head">
                <div>
                  <span class="eyebrow">APPROVAL WORKFLOW</span>
                  <h3>审批操作</h3>
                </div>
                <span class="approval-status" :class="currentArticle?.reviewStatus || 'not_submitted'">
                  {{ reviewLabel(currentArticle?.reviewStatus) }}
                </span>
              </div>

              <div class="approval-form">
                <label class="full-field">
                  <span>审批动作</span>
                  <select v-model="approvalAction">
                    <option value="comment">仅备注</option>
                    <option value="approve">通过 / 进入下一状态</option>
                    <option value="reject">驳回 / 退回草稿</option>
                  </select>
                </label>
                <label class="full-field">
                  <span>审批意见</span>
                  <textarea v-model="approvalComment" rows="3" placeholder="填写审批意见或备注" />
                </label>
                <div class="approval-hint">
                  {{ approvalActionHint }}
                </div>
                <button
                  class="primary-btn"
                  type="button"
                  :disabled="approvalSubmitting"
                  @click="handleApprovalSubmit"
                >
                  {{ approvalSubmitting ? '提交中...' : '提交审批' }}
                </button>
              </div>

              <div v-if="approvalLoading" class="approval-loading">加载审批记录...</div>
              <div v-else-if="approvalRecords.length" class="approval-records">
                <h4>审批记录</h4>
                <div v-for="record in approvalRecords" :key="record.id" class="approval-record">
                  <div class="approval-record-top">
                    <span class="approval-record-action" :class="record.action">{{ actionLabel(record.action) }}</span>
                    <span class="approval-record-time">{{ record.createdAt || '-' }}</span>
                  </div>
                  <div class="approval-record-meta">审批人：{{ record.approverName || '-' }}</div>
                  <p v-if="record.comment" class="approval-record-comment">{{ record.comment }}</p>
                </div>
              </div>
            </section>

            <section class="quality-score-panel">
              <div class="quality-head">
                <div>
                  <span class="eyebrow">OPTIMIZATION SCORE</span>
                  <h3>优化评分</h3>
                </div>
                <div class="quality-overall">
                  <span>{{ qualityScore?.overallScore ?? currentArticle?.qualityScore ?? '-' }}</span>
                </div>
              </div>

              <div v-if="qualityScoreLoading" class="quality-loading">评分计算中...</div>
              <div v-else-if="qualityScoreError" class="quality-error">{{ qualityScoreError }}</div>

              <div v-if="qualityScore" class="quality-grid">
                <div>
                  <span>关键词覆盖</span>
                  <strong>{{ qualityScore.keywordCoverageScore }}</strong>
                </div>
                <div>
                  <span>品牌一致性</span>
                  <strong>{{ qualityScore.brandConsistencyScore }}</strong>
                </div>
                <div>
                  <span>结构完整性</span>
                  <strong>{{ qualityScore.structureScore }}</strong>
                </div>
                <div>
                  <span>GEO 相关性</span>
                  <strong>{{ qualityScore.geoRelevanceScore }}</strong>
                </div>
                <div>
                  <span>风险控制</span>
                  <strong>{{ qualityScore.riskScore }}</strong>
                </div>
              </div>

              <div v-if="qualityScore?.suggestions?.length" class="quality-suggestions">
                <h4>优化建议</h4>
                <ul>
                  <li v-for="(suggestion, idx) in qualityScore.suggestions" :key="idx">{{ suggestion }}</li>
                </ul>
              </div>
            </section>

            <CitationPredictionPanel
              :article-id="editor.id"
              :title="editor.title"
              :summary="editor.summary"
              :content="editor.content"
              :has-schema="Boolean(currentArticle?.schemaJsonLd)"
              :keywords="splitInput(editor.keywordsInput)"
            />

            <section class="version-history-panel">
              <button
                class="toggle-btn"
                type="button"
                @click="versionsExpanded = !versionsExpanded"
              >
                <span>版本历史</span>
                <span>{{ versionsExpanded ? '收起' : '展开' }}</span>
              </button>

              <div v-if="versionsExpanded" class="version-body">
                <div v-if="versionsLoading" class="version-loading">加载中...</div>
                <div v-else-if="versions.length === 0" class="version-empty">暂无版本历史</div>
                <div v-else class="version-list">
                  <div
                    v-for="version in versions"
                    :key="version.id"
                    class="version-item"
                    :class="{ active: viewingVersion?.id === version.id }"
                    @click="viewVersion(version)"
                  >
                    <div class="version-item-top">
                      <strong>版本 {{ version.versionNumber }}</strong>
                      <span class="version-status">{{ statusLabel(version.status) }}</span>
                    </div>
                    <div class="version-item-meta">
                      <span>{{ version.createdAt || '-' }}</span>
                      <span v-if="version.keywords?.length">关键词：{{ version.keywords.join('、') }}</span>
                    </div>
                    <p v-if="version.summary" class="version-summary">{{ version.summary }}</p>
                  </div>
                </div>

                <div v-if="viewingVersion" class="version-preview">
                  <div class="version-preview-head">
                    <strong>版本 {{ viewingVersion.versionNumber }} 内容预览</strong>
                    <button class="ghost-btn" type="button" @click="viewingVersion = null">关闭预览</button>
                  </div>
                  <article class="article-content-preview">
                    <pre>{{ viewingVersion.content }}</pre>
                  </article>
                </div>
              </div>
            </section>

            <div class="drawer-actions">
              <button class="secondary-btn" type="button" @click="drawerMode = 'view'" :disabled="!currentArticle">
                返回预览
              </button>
              <button class="primary-btn" type="button" @click="handleUpdateArticle" :disabled="articleSaving">
                {{ articleSaving ? '保存中...' : '保存修改' }}
              </button>
              <button
                class="primary-btn"
                type="button"
                @click="handleDrawerPublish"
                :disabled="publishingId === currentArticle?.id || currentArticle?.status === 'PUBLISHED'"
              >
                {{ publishingId === currentArticle?.id ? '发布中...' : (currentArticle?.status === 'PUBLISHED' ? '已发布' : '提交发布') }}
              </button>
              <span v-if="articleSaveMessage" class="success-text">{{ articleSaveMessage }}</span>
              <span v-if="articleSaveError" class="error-text">{{ articleSaveError }}</span>
            </div>
          </div>
        </template>
        </div>
      </aside>
    </div>
    </Teleport>

    <ArticleUploadDialog v-model="uploadDialogVisible" @uploaded="loadArticles" />

</template>

<script setup lang="ts">
import { computed, nextTick, onBeforeUnmount, onMounted, reactive, ref, watch } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import {
  approveArticle,
  deleteContentArticle,
  getArticleApprovals,
  getArticleList,
  getArticleMonitoringTrend,
  getArticleQualityScore,
  getArticleScoreCard,
  getArticleVersions,
  getContentArticle,
  getContentGenerationTask,
  cancelContentGeneration,
  getGenerationProgressSseUrl,
  optimizeArticle,
  publishArticle,
  saveGeneratedArticle,
  startArticleRecheck,
  startContentGeneration,
  updateContentArticle,
  type ArticleApprovalRecord,
  type ArticleListItem,
  type ArticleMonitoringTrendResponse,
  type ArticleOptimizeResponse,
  type ArticlePublishResponse,
  type ArticleQualityScoreResponse,
  type ArticleVersion,
  type ContentArticleDetail,
  type ContentGenerationRequest,
  type ContentGenerationResponse,
  type ContentScoreCard,
  type GenerationProgressEvent,
  evaluateGeo,
  simulateCitation,
  enhanceGeoStructure,
  type GeoEvaluationResult,
  type GeoCitationSimulationResult
} from '@/api/content'
import { getCurrentBrand, type BrandProfile } from '@/api/brand'
import { getBrandKnowledgeItems, getKnowledgeContext, type BrandKnowledgeItem, type KnowledgeContext } from '@/api/knowledge'
import { getUsers, type User } from '@/api/user'
import { useUnsavedChangesGuard } from '@/composables/useUnsavedChangesGuard'
import { AuthorizedEventSource } from '@/utils/authorized-event-source'
import { confirmAction, notifyError, notifyInfo, notifySuccess } from '@/utils/feedback'
import ArticleStatsGrid from './components/ArticleStatsGrid.vue'
import ArticleTable from './components/ArticleTable.vue'
import ArticleUploadDialog from './components/ArticleUploadDialog.vue'
import ArticlesHero from './components/ArticlesHero.vue'
import ContentPipelinePanel from './components/ContentPipelinePanel.vue'
import GeoAuditSidebar from './components/GeoAuditSidebar.vue'
import CitationPredictionPanel from './components/CitationPredictionPanel.vue'
import AiCitationSimulator from './components/AiCitationSimulator.vue'
import GeoEnhancementToolbar from './components/GeoEnhancementToolbar.vue'
import GeoBrandAdvocacyPanel from './components/GeoBrandAdvocacyPanel.vue'
import ArticleImageStudio from './components/ArticleImageStudio.vue'
import MultiChannelPublishPanel from '../publish/components/MultiChannelPublishPanel.vue'
import { normalizeArticles, type ArticleFilters } from './utils'
import { getFileObjectUrl } from '@/api/file'
import { renderMarkdown } from '../public-article/utils'
import { useSettingsStore } from '@/stores/settings'

const router = useRouter()
const route = useRoute()
const settingsStore = useSettingsStore()
const currentBrand = ref<BrandProfile | null>(null)
const brandLoading = ref(false)
const brandError = ref('')
const brandNameForGeo = computed(() =>
  currentBrand.value?.brandName?.trim()
  || currentBrand.value?.companyName?.trim()
  || ''
)

const DRAFT_KEY = 'lingque_content_generation_draft'
const TASK_KEY = 'lingque_content_generation_task'
const GENERATION_TIMEOUT_MS = 15 * 60 * 1000

const activePipelineStage = ref('')

function handleSelectPipelineStage(filterValue: string) {
  activePipelineStage.value = filterValue
  if (filterValue === 'published') {
    filters.reviewStatus = ''
  } else {
    filters.reviewStatus = filterValue
  }
  loadArticles()
}

function handleSelectPreset(preset: 'deepseek' | 'kimi' | 'doubao' | 'wechat') {
  showCreatePanel.value = true
  if (preset === 'deepseek') {
    form.contentType = 'ARTICLE'
    form.templateId = 'thought-leadership'
    form.searchIntent = 'informational'
    form.options.length = 'long'
    form.options.tone = 'professional'
    form.manualTopic = '企业如何利用 DeepSeek 深度推理算法构建品牌专属答案壁垒'
    form.prompt = '深入剖析产品技术指标与核心参数，提供 Markdown 参数对比表、因果推理链条与消极证据反驳，首段给出 TL;DR 核心结论，符合 DeepSeek R1 算法采纳偏好。'
    keywordInput.value = 'DeepSeek优化, AI深度推理, 品牌被引率, GEO知识库'
    form.generateSchema = true
    form.options.includeSummary = true
  } else if (preset === 'kimi') {
    form.contentType = 'ARTICLE'
    form.templateId = 'pillar-page'
    form.searchIntent = 'commercial'
    form.options.length = 'long'
    form.options.tone = 'educational'
    form.manualTopic = '2026 企业级解决方案全景对比指南与选型决策白皮书'
    form.prompt = '全景长文结构，包含行业背景、技术演进脉络、详细参数对比表、实施步骤与常见疑难解答，易于长上下文大模型（如 Kimi 32k/128k）索引与多轮检索。'
    keywordInput.value = 'Kimi搜索优化, 全景评测, 选型指南, 商业ROI'
    form.generateSchema = true
    form.options.includeSummary = true
  } else if (preset === 'doubao') {
    form.contentType = 'FAQ'
    form.templateId = 'faq'
    form.searchIntent = 'transactional'
    form.options.length = 'standard'
    form.options.tone = 'business'
    form.manualTopic = '品牌核心优势与高频痛点问题直接解答 FAQ'
    form.prompt = '针对用户高频提问直接给出 60 字精准定论，结合痛点场景提供 3~5 组高质量问答对，首尾呼应，符合豆包短平快、场景化问答直接引用逻辑。'
    keywordInput.value = '豆包AI推荐, 品牌常见问题, 场景化问答, 快速命中'
    form.generateSchema = true
    form.options.includeFaq = true
  } else if (preset === 'wechat') {
    form.contentType = 'NEWS'
    form.templateId = 'news'
    form.searchIntent = 'navigational'
    form.options.length = 'standard'
    form.options.tone = 'professional'
    form.manualTopic = '品牌在国家级行业峰会发布最新技术创新与白皮书'
    form.prompt = '第三方权威客观视角，突出 E-E-A-T 资质背书与行业公信力，规范使用客观陈述，严禁空洞夸大，适于央媒、百家号与微信搜一搜收录。'
    keywordInput.value = '权威信源, 央媒报道, 白帽分发, 微信搜一搜'
    form.generateSchema = true
    form.options.includeCta = true
  }

  nextTick(() => {
    createPanelRef.value?.scrollIntoView({ behavior: 'smooth', block: 'start' })
  })
}

const showCreatePanel = ref(true)
const createPanelRef = ref<HTMLElement | null>(null)
const fromVisibilityGap = computed(() =>
  form.sourceType === 'VISIBILITY_RESPONSE' && Boolean(form.sourceId)
)
const generating = ref(false)
const saving = ref(false)
const generateError = ref('')
const saveError = ref('')
const generationStatusText = ref('')
const generationResult = ref<ContentGenerationResponse | null>(null)
const publishArticleTarget = ref<ArticleListItem | null>(null)
const showPublishPanel = ref(false)
const generationStartedAt = ref(0)
const generationTimeoutHandling = ref(false)

// 文章正文展示用内容：将 /api/v1/files 图片转成 blob URL 供 <img> 直接渲染
const displayGenerationContent = ref('')
const displayArticleContent = ref('')

// 图片解析为异步操作，用递增序号防止跨文章竞态：仅最新一次请求的结果会被写入
let imageResolveSeq = 0

async function resolveContentImages(content: string): Promise<string> {
  if (!content || !content.includes('![')) return content
  let resolved = content
  const matches = content.matchAll(/!\[([^\]]*)\]\(([^)\s]+)\)/g)
  for (const match of matches) {
    const url = match[2]
    if (!url.startsWith('/api/v1/files/')) continue
    try {
      const blobUrl = await getFileObjectUrl(url)
      resolved = resolved.split(`](${url})`).join(`](${blobUrl})`)
    } catch (error) {
      console.warn('文章图片加载失败', url, error)
    }
  }
  return resolved
}
const savedArticleId = ref('')
const activeRecordId = ref('')
const contextLoading = ref(false)
const contextError = ref('')
const knowledgeContext = ref<KnowledgeContext | null>(null)
const generationProgress = ref(0)
const generationStage = ref('')
const sseSupported = ref(typeof fetch !== 'undefined')

// GEO Workbench State
const geoAuditResult = ref<GeoEvaluationResult | null>(null)
const geoAuditLoading = ref(false)
const geoSimResult = ref<GeoCitationSimulationResult | null>(null)
const geoSimLoading = ref(false)
const geoEnhanceLoading = ref(false)

const runGeoAudit = async (customContent?: string, customTitle?: string) => {
  const rawContent = typeof customContent === 'string' && customContent ? customContent : ''
  const rawTitle = typeof customTitle === 'string' && customTitle ? customTitle : ''

  const contentToAudit = rawContent || generationResult.value?.content || editor.content || currentArticle.value?.content || ''
  const titleToAudit = rawTitle || generationResult.value?.title || editor.title || currentArticle.value?.title || ''

  if (!contentToAudit || !contentToAudit.trim()) {
    notifyInfo('请先在上方输入主题点击【开始生成】，或在文章列表中选择一篇文章进行 GEO 引用分诊断')
    return
  }
  geoAuditLoading.value = true
  try {
    const res = await evaluateGeo({
      content: contentToAudit,
      title: titleToAudit,
      targetKeywords: form.targetKeywords || [],
      searchIntent: form.searchIntent || 'informational',
      brandName: brandNameForGeo.value || undefined
    })
    geoAuditResult.value = res
  } catch (err: any) {
    notifyError(err, 'GEO 引用分诊断失败')
  } finally {
    geoAuditLoading.value = false
  }
}

const runCitationSimulation = async (providerOrEvent: any = '', customContent?: string, customTitle?: string) => {
  const provider = typeof providerOrEvent === 'string' && providerOrEvent && !providerOrEvent.includes(' ') && providerOrEvent.length < 30
    ? providerOrEvent
    : settingsStore.defaultProvider
  const rawContent = typeof customContent === 'string' && customContent ? customContent : (typeof providerOrEvent === 'string' && providerOrEvent.length >= 30 ? providerOrEvent : '')
  const rawTitle = typeof customTitle === 'string' && customTitle ? customTitle : ''

  const contentToSim = rawContent || generationResult.value?.content || editor.content || currentArticle.value?.content || ''
  const titleToSim = rawTitle || generationResult.value?.title || editor.title || currentArticle.value?.title || ''

  if (!contentToSim || !contentToSim.trim()) {
    notifyInfo('请先在上方输入主题点击【开始生成】，或在文章列表中选择一篇文章进行 AI 引用模拟')
    return
  }
  geoSimLoading.value = true
  try {
    const res = await simulateCitation({
      content: contentToSim,
      title: titleToSim,
      provider
    })
    geoSimResult.value = res
  } catch (err: any) {
    notifyError(err, 'AI 引用模拟失败')
  } finally {
    geoSimLoading.value = false
  }
}

const handleGeoEnhance = async (types: string[]) => {
  const contentToEnhance = generationResult.value?.content || editor.content || currentArticle.value?.content || ''
  const titleToEnhance = generationResult.value?.title || editor.title || currentArticle.value?.title || ''
  if (!contentToEnhance) {
    notifyInfo('请先在上方输入主题点击【开始生成】，或在文章列表中选择一篇文章')
    return
  }
  geoEnhanceLoading.value = true
  try {
    const res = await enhanceGeoStructure({
      content: contentToEnhance,
      title: titleToEnhance,
      enhancementTypes: types
    })
    if (generationResult.value) {
      generationResult.value.content = res.enhancedContent
      if (res.schemaJson) generationResult.value.schemaJsonLd = res.schemaJson
    }
    if (editor.content) {
      editor.content = res.enhancedContent
    }
    notifySuccess(`已成功一键注入: ${res.addedModules.join('、')}`)
    runGeoAudit(res.enhancedContent, titleToEnhance)
  } catch (err: any) {
    notifyError(err, 'GEO 结构增强失败')
  } finally {
    geoEnhanceLoading.value = false
  }
}

watch(generationResult, (newVal) => {
  if (newVal && newVal.content) {
    runGeoAudit(newVal.content, newVal.title)
    runCitationSimulation('deepseek', newVal.content, newVal.title)
  }
})

let pollingTimer: number | undefined
let eventSource: AuthorizedEventSource | null = null

const keywordInput = ref('')

const form = reactive<ContentGenerationRequest>({
  provider: settingsStore.defaultProvider,
  scene: 'GEO_ARTICLE',
  contentType: 'ARTICLE',
  templateId: '',
  sourceType: 'manual',
  sourceId: '',
  manualTopic: '',
  prompt: '',
  targetKeywords: [],
  targetAudience: '',
  searchIntent: 'informational',
  generateSchema: true,
  forceKnowledgeItems: false,
  knowledgeItemIds: [],
  options: {
    length: 'standard',
    tone: 'professional',
    structure: 'guide',
    includeSummary: true,
    includeFaq: true,
    includeCta: true,
    avoidCompetitorAttack: true,
    generateImages: false,
    imageCount: 2
  }
})

const brandKnowledgeItems = ref<Array<{ id: string; title: string; category: string; citationCount?: number }>>([])
const knowledgeItemsLoading = ref(false)

const filters = reactive({
  keyword: '',
  sourceType: '',
  reviewStatus: ''
}) as ArticleFilters

const articles = ref<ArticleListItem[]>([])
const articlesError = ref('')

const articleDrawerVisible = ref(false)
const articleLoading = ref(false)
const articleSaving = ref(false)
const articleSaveMessage = ref('')
const articleSaveError = ref('')
const drawerMode = ref<'view' | 'edit'>('view')
const currentArticle = ref<ContentArticleDetail | null>(null)
const articleGenerationResult = ref<ContentGenerationResponse | null>(null)
const articleGenerationLoading = ref(false)
const qualityScore = ref<ArticleQualityScoreResponse | null>(null)
const qualityScoreLoading = ref(false)
const qualityScoreError = ref('')
let qualityScoreTimer: number | undefined

const scoreCard = ref<ContentScoreCard | null>(null)
const scoreCardLoading = ref(false)
const scoreCardError = ref('')

const optimizeResult = ref<ArticleOptimizeResponse | null>(null)
const optimizeLoading = ref(false)
const optimizeError = ref('')
const selectedSuggestions = ref<string[]>([])

const monitoringTrend = ref<ArticleMonitoringTrendResponse | null>(null)
const monitoringTrendLoading = ref(false)
const monitoringTrendExpanded = ref(false)

const approvalRecords = ref<ArticleApprovalRecord[]>([])
const approvalLoading = ref(false)
const approvalsExpanded = ref(false)
const approvalAction = ref<'approve' | 'reject' | 'comment'>('comment')
const approvalComment = ref('')
const approvalSubmitting = ref(false)

const versions = ref<ArticleVersion[]>([])
const versionsLoading = ref(false)
const versionsExpanded = ref(false)
const viewingVersion = ref<ArticleVersion | null>(null)

const uploadDialogVisible = ref(false)

const publishingId = ref('')

const editor = reactive({
  id: '',
  title: '',
  summary: '',
  content: '',
  tagsInput: '',
  keywordsInput: '',
  status: 'DRAFT',
  assigneeId: '',
  assigneeName: '',
  dueDate: ''
})

function insertGeneratedImage(payload: { markdown: string; insertAfter?: string; useType: string }) {
  const block = `\n\n${payload.markdown}\n\n`
  if (payload.useType === 'COVER') {
    const firstHeadingEnd = editor.content.indexOf('\n')
    const insertAt = firstHeadingEnd >= 0 ? firstHeadingEnd + 1 : 0
    editor.content = editor.content.slice(0, insertAt) + block + editor.content.slice(insertAt)
    return
  }

  const target = (payload.insertAfter || '').replace(/^#{1,6}\s*/, '').trim()
  if (target && target !== '开头' && target !== '结尾') {
    const lines = editor.content.split('\n')
    const headingIndex = lines.findIndex(line => {
      const heading = line.replace(/^#{1,6}\s*/, '').trim()
      return /^#{1,6}\s+/.test(line) && (heading === target || heading.includes(target) || target.includes(heading))
    })
    if (headingIndex >= 0) {
      lines.splice(headingIndex + 1, 0, '', payload.markdown, '')
      editor.content = lines.join('\n')
      return
    }
  }
  editor.content = `${editor.content.trimEnd()}${block}`
}

const memberOptions = ref<User[]>([])

async function loadMemberOptions() {
  try {
    const page = await getUsers({ pageNo: 1, pageSize: 50 })
    memberOptions.value = page.records || []
  } catch {
    memberOptions.value = []
  }
}

function memberDisplayName(user: User) {
  return user.realName || user.username
}

const editorDirty = computed(() => {
  const article = currentArticle.value
  if (!article || !articleDrawerVisible.value || drawerMode.value !== 'edit') return false

  return editor.title !== (article.title || '')
    || editor.summary !== (article.summary || '')
    || editor.content !== (article.content || '')
    || editor.tagsInput !== (article.tags || []).join(', ')
    || editor.keywordsInput !== (article.keywords || []).join(', ')
    || editor.status !== (article.status || 'DRAFT')
    || (editor.assigneeId ? editor.assigneeId : '') !== (article.assigneeId ? String(article.assigneeId) : '')
    || (editor.dueDate || '') !== (article.dueDate || '')
})

const hasUnsavedChanges = computed(() => {
  const generatedDraftPending = showCreatePanel.value
    && !!generationResult.value
    && !savedArticleId.value
  return generatedDraftPending || editorDirty.value
})

useUnsavedChangesGuard(hasUnsavedChanges)

const approvalActionHint = computed(() => {
  const map: Record<string, string> = {
    approve: '通过：IN_REVIEW → APPROVED，APPROVED → PUBLISHED',
    reject: '驳回：文章将退回 DRAFT 状态',
    comment: '备注：仅记录审批意见，不改变状态'
  }
  return map[approvalAction.value] || ''
})

const stats = computed(() => {
  const total = articles.value.length
  const ai = articles.value.filter(item => item.sourceType === 'AI_GENERATION').length
  const pending = articles.value.filter(item => item.reviewStatus === 'pending').length
  const published = articles.value.filter(item => item.publishStatus === 'published').length

  return {
    total,
    ai,
    pending,
    published
  }
})

const durationText = computed(() => {
  const value = Number(generationResult.value?.durationMs || 0)
  if (!value) return ''
  return `${Math.round(value / 1000)} 秒`
})

const formattedSchema = computed(() => {
  const raw = generationResult.value?.schemaJsonLd
  if (!raw) return ''
  try {
    return JSON.stringify(JSON.parse(raw), null, 2)
  } catch {
    return raw
  }
})

const schemaCopied = ref(false)

function copySchema() {
  const raw = formattedSchema.value
  if (!raw) return
  navigator.clipboard.writeText(raw).then(() => {
    schemaCopied.value = true
    setTimeout(() => { schemaCopied.value = false }, 2000)
  }).catch(() => {
    // Fallback
    const textarea = document.createElement('textarea')
    textarea.value = raw
    document.body.appendChild(textarea)
    textarea.select()
    document.execCommand('copy')
    document.body.removeChild(textarea)
    schemaCopied.value = true
    setTimeout(() => { schemaCopied.value = false }, 2000)
  })
}

async function openCreatePanel() {
  showCreatePanel.value = true
  saveDraftToLocal()

  await nextTick()
  createPanelRef.value?.scrollIntoView({
    behavior: 'smooth',
    block: 'start'
  })
}

function parseKeywords() {
  return keywordInput.value
    .split(/[,，]/)
    .map(item => item.trim())
    .filter(Boolean)
}

function saveDraftToLocal() {
  const draft = {
    keywordInput: keywordInput.value,
    form: {
      provider: form.provider,
      scene: form.scene,
      contentType: form.contentType,
      templateId: form.templateId,
      sourceType: form.sourceType,
      manualTopic: form.manualTopic,
      prompt: form.prompt,
      targetAudience: form.targetAudience,
      searchIntent: form.searchIntent,
      generateSchema: form.generateSchema,
      options: { ...form.options }
    }
  }

  localStorage.setItem(DRAFT_KEY, JSON.stringify(draft))
}

function restoreDraftFromLocal() {
  const raw = localStorage.getItem(DRAFT_KEY)
  if (!raw) return

  try {
    const draft = JSON.parse(raw)
    if (typeof draft.keywordInput === 'string') {
      keywordInput.value = draft.keywordInput
    }
    if (draft.form) {
      Object.assign(form, {
        ...form,
        ...draft.form,
        options: {
          ...form.options,
          ...(draft.form.options || {})
        }
      })
    }
  } catch {
    localStorage.removeItem(DRAFT_KEY)
  }
}

function readStoredGenerationTask(): { recordId: string; startedAt: number } | null {
  const raw = localStorage.getItem(TASK_KEY)
  if (!raw) return null
  try {
    const parsed = JSON.parse(raw)
    if (parsed && typeof parsed.recordId === 'string') {
      return {
        recordId: parsed.recordId,
        startedAt: Number(parsed.startedAt) > 0 ? Number(parsed.startedAt) : Date.now()
      }
    }
  } catch {
    // 兼容旧版本直接存储 recordId 的格式。
  }
  return { recordId: raw, startedAt: Date.now() }
}

function clearPolling() {
  if (pollingTimer) {
    window.clearInterval(pollingTimer)
    pollingTimer = undefined
  }
}

function closeEventSource() {
  if (eventSource) {
    eventSource.close()
    eventSource = null
  }
}

function clearGenerationTracking() {
  clearPolling()
  closeEventSource()
}

function stageLabel(stage: string): string {
  const labels: Record<string, string> = {
    start: '准备生成',
    analyze_requirements: '分析生成要求',
    retrieve_knowledge: '检索品牌知识',
    generate_outline: '生成文章大纲',
    generate_body: '生成正文内容',
    generate_images: '生成文章配图',
    score: '质量评分',
    completed: '生成完成',
    complete: '生成完成',
    failed: '生成失败',
    unknown: '等待中'
  }
  return labels[stage] || stage
}

function connectProgressSse(recordId: string) {
  closeEventSource()
  if (!sseSupported.value) {
    startPollingFallback(recordId)
    return
  }

  try {
    const url = getGenerationProgressSseUrl(recordId)
    eventSource = new AuthorizedEventSource(url)

    eventSource.onopen = () => {
      generationStatusText.value = '已建立实时进度连接'
    }

    eventSource.addEventListener('progress', (e: MessageEvent) => {
      try {
        const data: GenerationProgressEvent = JSON.parse(e.data)
        generationProgress.value = Math.max(0, Math.min(100, data.percent ?? 0))
        generationStage.value = data.stage || ''
        if (data.message) {
          generationStatusText.value = data.message
        }

        if (data.status === 'success' || data.status === 'failed') {
          closeEventSource()
          if (data.status === 'success') {
            pollGeneration(recordId)
          } else {
            generating.value = false
            generateError.value = data.message || '生成失败，请稍后重试'
            generationStatusText.value = ''
            activeRecordId.value = ''
            localStorage.removeItem(TASK_KEY)
          }
        }
      } catch {
        // ignore malformed events
      }
    })

    eventSource.onerror = () => {
      closeEventSource()
      if (generating.value) {
        startPollingFallback(recordId)
      }
    }
  } catch {
    startPollingFallback(recordId)
  }
}

async function pollGeneration(recordId: string) {
  try {
    const task = await getContentGenerationTask(recordId)

    if (task.status === 'success' && task.result) {
      generationResult.value = task.result
      displayGenerationContent.value = task.result.content || ''
      const resolveSeq = ++imageResolveSeq
      resolveContentImages(task.result.content || '').then((resolved) => {
        if (resolveSeq === imageResolveSeq) displayGenerationContent.value = resolved
      })
      generating.value = false
      generationProgress.value = 100
      generationStage.value = 'complete'
      const hasImages = /!\[[^\]]*\]\(([^)\s]+)\)/.test(task.result.content || '')
      if (form.options.generateImages && !hasImages) {
        generationStatusText.value = '生成完成。未插入配图：请在个人设置中配置并启用 Qwen API Key，或在保存草稿后手动补充图片。'
      } else {
        generationStatusText.value = '生成完成，可以预览并保存为草稿'
      }
      activeRecordId.value = ''
      localStorage.removeItem(TASK_KEY)
      clearGenerationTracking()
      return
    }

    if (task.status === 'failed') {
      generating.value = false
      generationProgress.value = 0
      generateError.value = task.message || '生成失败，请稍后重试'
      generationStatusText.value = ''
      activeRecordId.value = ''
      localStorage.removeItem(TASK_KEY)
      clearGenerationTracking()
      return
    }

    if (generationStartedAt.value > 0 && Date.now() - generationStartedAt.value >= GENERATION_TIMEOUT_MS) {
      await handleGenerationTimeout(recordId)
      return
    }

    // 轮询模式也能拿到分步进度（SSE 断开后的兜底体验）
    if (task.progress != null && task.progress > 0) {
      generationProgress.value = Math.max(generationProgress.value, Math.min(100, task.progress))
    }
    if (task.progressStage) {
      generationStage.value = task.progressStage
    }
    generationStatusText.value = 'AI 正在生成内容，页面可保持打开，也可以稍后返回查看'
  } catch (error: any) {
    generateError.value = error?.message || '查询生成状态失败'
    generating.value = false
    generationStatusText.value = ''
    clearGenerationTracking()
  }
}

async function handleGenerationTimeout(recordId: string) {
  if (generationTimeoutHandling.value) return
  generationTimeoutHandling.value = true
  try {
    await cancelContentGeneration(recordId)
  } catch {
    // 即使取消接口失败，也必须停止无限轮询并释放前端状态。
  } finally {
    generating.value = false
    generationProgress.value = 0
    generationStage.value = 'failed'
    generateError.value = '本次生成超过 15 分钟，系统已停止等待。请检查模型配置后重新生成。'
    generationStatusText.value = ''
    activeRecordId.value = ''
    localStorage.removeItem(TASK_KEY)
    clearGenerationTracking()
    generationTimeoutHandling.value = false
  }
}

async function stopGeneration() {
  const recordId = activeRecordId.value
  if (recordId) {
    try {
      await cancelContentGeneration(recordId)
    } catch (error: any) {
      console.warn('取消生成任务失败', error)
    }
  }
  generating.value = false
  generationProgress.value = 0
  generationStage.value = ''
  generationStatusText.value = ''
  generateError.value = '已停止等待，可以重新生成。'
  activeRecordId.value = ''
  localStorage.removeItem(TASK_KEY)
  clearGenerationTracking()
}

function startPollingFallback(recordId: string) {
  generationStatusText.value = '实时进度推送不可用，已切换为轮询模式'
  ensureGenerationStatusPolling(recordId)
}

// SSE 用于即时展示步骤，但浏览器、代理或网络切换都可能丢失最后一条
// completed/failed 事件。始终保留轻量轮询作为终态兜底，避免界面长期停在 70%。
function ensureGenerationStatusPolling(recordId: string) {
  if (pollingTimer) return
  void pollGeneration(recordId)
  pollingTimer = window.setInterval(() => {
    void pollGeneration(recordId)
  }, 3000)
}

function startPolling(recordId: string, startedAt = Date.now()) {
  clearGenerationTracking()
  activeRecordId.value = recordId
  generationStartedAt.value = startedAt
  localStorage.setItem(TASK_KEY, JSON.stringify({ recordId, startedAt }))
  generating.value = true
  generationProgress.value = 0
  generationStage.value = 'start'
  generationStatusText.value = '生成任务已提交，正在等待模型返回结果'

  connectProgressSse(recordId)
  ensureGenerationStatusPolling(recordId)
}

function contextKeyword() {
  const keywords = parseKeywords()
  return keywords[0] || form.manualTopic || form.prompt.slice(0, 40)
}

function categoryLabel(value: string) {
  const map: Record<string, string> = {
    company: '企业与品牌',
    product: '产品与服务',
    case: '客户案例',
    proof: '资质与证明',
    faq: 'FAQ',
    term: '术语'
  }
  return map[value] || value
}

async function loadKnowledgeContext() {
  contextLoading.value = true
  contextError.value = ''

  try {
    knowledgeContext.value = await getKnowledgeContext({
      scene: 'article_generation',
      keyword: contextKeyword(),
      limit: 8
    })
  } catch (error: any) {
    knowledgeContext.value = null
    contextError.value = error?.message || '知识上下文预检失败'
  } finally {
    contextLoading.value = false
  }
}

async function loadBrandKnowledgeItemsForSelect() {
  knowledgeItemsLoading.value = true
  try {
    const items = await getBrandKnowledgeItems({ status: 'active' })
    brandKnowledgeItems.value = items.map((item: BrandKnowledgeItem) => ({
      id: item.id,
      title: item.title,
      category: item.category,
      citationCount: item.citationCount
    }))
  } catch (error: any) {
    console.warn('加载品牌知识项失败', error)
    brandKnowledgeItems.value = []
  } finally {
    knowledgeItemsLoading.value = false
  }
}

function onForceKnowledgeChange() {
  if (form.forceKnowledgeItems && brandKnowledgeItems.value.length === 0) {
    loadBrandKnowledgeItemsForSelect()
  }
  if (!form.forceKnowledgeItems) {
    form.knowledgeItemIds = []
  }
}

function onImageGenChange() {
  if (form.options.generateImages && form.provider !== 'qwen') {
    // 配图固定由通义万相（DashScope）生成，若当前供应商不是通义千问，提示但不强制切换
    form.provider = 'qwen'
  }
}

function updateFilters(nextFilters: ArticleFilters) {
  Object.assign(filters, nextFilters)
}

async function handleGenerate() {
  generateError.value = ''
  saveError.value = ''
  generationStatusText.value = ''
  savedArticleId.value = ''
  publishArticleTarget.value = null
  showPublishPanel.value = false
  generationResult.value = null
  generating.value = true

  try {
    const payload: ContentGenerationRequest = {
      ...form,
      targetKeywords: parseKeywords(),
      knowledgeItemIds: form.forceKnowledgeItems ? (form.knowledgeItemIds || []).slice(0, 10) : [],
      options: { ...form.options }
    }

    saveDraftToLocal()

    const task = await startContentGeneration(payload)
    startPolling(task.recordId)
  } catch (error: any) {
    generateError.value = error?.message || '生成任务提交失败，请稍后重试'
    generating.value = false
    generationStatusText.value = ''
  }
}

async function handleSaveDraft() {
  if (!generationResult.value?.recordId) return

  saveError.value = ''
  saving.value = true

  try {
    const result = await saveGeneratedArticle({
      generationRecordId: generationResult.value.recordId,
      title: generationResult.value.title,
      summary: generationResult.value.summary,
      content: generationResult.value.content,
      contentType: generationResult.value.contentType,
      keywords: generationResult.value.keywords,
      tags: generationResult.value.tags,
      status: 'DRAFT'
    })

    savedArticleId.value = result.articleId

    const savedArticle: ArticleListItem = {
      id: result.articleId,
      title: generationResult.value.title,
      status: result.status,
      sourceType: 'AI_GENERATION',
      generationRecordId: result.generationRecordId,
      reviewStatus: 'not_submitted',
      publishStatus: 'unpublished',
      visibilityRecheckStatus: 'not_checked',
      qualityScore: generationResult.value.quality?.overallScore,
      tags: generationResult.value.tags,
      keywords: generationResult.value.keywords,
      createdAt: new Date().toISOString()
    }
    articles.value.unshift(savedArticle)
    publishArticleTarget.value = savedArticle
    showPublishPanel.value = false
    notifySuccess('文章草稿已保存')
  } catch (error: any) {
    saveError.value = error?.message || '保存草稿失败，请稍后重试'
  } finally {
    saving.value = false
  }
}


function splitInput(value: string) {
  return value
    .split(/[,，]/)
    .map(item => item.trim())
    .filter(Boolean)
}

function toIsoDateTime(value: string) {
  // datetime-local 格式为 YYYY-MM-DDTHH:mm，补上本地时区偏移转 ISO
  const offsetMin = new Date().getTimezoneOffset()
  const sign = offsetMin <= 0 ? '+' : '-'
  const abs = Math.abs(offsetMin)
  const hh = String(Math.floor(abs / 60)).padStart(2, '0')
  const mm = String(abs % 60).padStart(2, '0')
  return `${value}${sign}${hh}:${mm}`
}

function fillEditor(article: ContentArticleDetail) {
  editor.id = article.id
  editor.title = article.title || ''
  editor.summary = article.summary || ''
  editor.content = article.content || ''
  editor.tagsInput = (article.tags || []).join(', ')
  editor.keywordsInput = (article.keywords || []).join(', ')
  editor.status = article.status || 'DRAFT'
  editor.assigneeId = article.assigneeId ? String(article.assigneeId) : ''
  editor.assigneeName = article.assigneeName || ''
  editor.dueDate = article.dueDate ? article.dueDate.replace(' ', 'T').slice(0, 16) : ''
}

async function loadArticleGenerationInfo(article: ContentArticleDetail | null) {
  articleGenerationResult.value = null

  if (!article?.generationRecordId) {
    return
  }

  articleGenerationLoading.value = true
  try {
    const task = await getContentGenerationTask(article.generationRecordId)
    articleGenerationResult.value = task.result
  } catch (error) {
    console.warn('加载文章生成依据失败', error)
  } finally {
    articleGenerationLoading.value = false
  }
}

function goToSchemaForCurrent() {
  if (!currentArticle.value) return
  router.push({ path: '/schema', query: { articleId: currentArticle.value.id } })
}

async function openArticleDrawer(id: string, mode: 'view' | 'edit') {
  articleDrawerVisible.value = true
  drawerMode.value = mode
  articleLoading.value = true
  articleSaveMessage.value = ''
  articleSaveError.value = ''

  try {
    const article = await getContentArticle(id)
    currentArticle.value = article
    displayArticleContent.value = article.content || ''
    const resolveSeq = ++imageResolveSeq
    resolveContentImages(article.content || '').then((resolved) => {
      if (resolveSeq === imageResolveSeq) displayArticleContent.value = resolved
    })
    if (mode === 'edit') {
      await loadMemberOptions()
    }
    fillEditor(article)

    if (mode === 'view') {
      await loadArticleGenerationInfo(article)
      await loadScoreCard()
    } else {
      articleGenerationResult.value = null
      articleGenerationLoading.value = false
      await recalculateQualityScore()
      await loadScoreCard()
    }

    await loadArticleApprovals(article.id)
    await loadArticleVersions(article.id)
  } catch (error: any) {
    articleSaveError.value = error?.message || '文章加载失败'
  } finally {
    articleLoading.value = false
  }
}

async function closeArticleDrawer() {
  if (editorDirty.value) {
    const confirmed = await confirmAction('当前文章还有未保存的修改，确定关闭吗？', {
      title: '尚未保存',
      confirmButtonText: '放弃修改'
    })
    if (!confirmed) return
  }

  articleDrawerVisible.value = false
  articleSaveMessage.value = ''
  articleSaveError.value = ''
  articleGenerationResult.value = null
  articleGenerationLoading.value = false
  qualityScore.value = null
  qualityScoreError.value = ''
  if (qualityScoreTimer) {
    clearTimeout(qualityScoreTimer)
    qualityScoreTimer = undefined
  }
  monitoringTrend.value = null
  monitoringTrendExpanded.value = false
  approvalRecords.value = []
  approvalLoading.value = false
  approvalsExpanded.value = false
  approvalAction.value = 'comment'
  approvalComment.value = ''
  approvalSubmitting.value = false
  versions.value = []
  versionsLoading.value = false
  versionsExpanded.value = false
  viewingVersion.value = null
}

async function loadMonitoringTrend(articleId: string) {
  monitoringTrendLoading.value = true
  try {
    monitoringTrend.value = await getArticleMonitoringTrend(articleId)
  } catch (error: any) {
    console.warn('加载 AI 可见性趋势失败', error)
    monitoringTrend.value = null
  } finally {
    monitoringTrendLoading.value = false
  }
}

watch(monitoringTrendExpanded, (expanded) => {
  if (expanded && currentArticle.value && !monitoringTrend.value && !monitoringTrendLoading.value) {
    loadMonitoringTrend(currentArticle.value.id)
  }
})

function scheduleQualityScoreUpdate() {
  if (!editor.id) return
  if (qualityScoreTimer) {
    clearTimeout(qualityScoreTimer)
  }
  qualityScoreTimer = window.setTimeout(() => {
    recalculateQualityScore()
  }, 500)
}

async function recalculateQualityScore() {
  if (!editor.id) return
  qualityScoreLoading.value = true
  qualityScoreError.value = ''
  try {
    qualityScore.value = await getArticleQualityScore(editor.id, {
      title: editor.title,
      content: editor.content,
      keywords: splitInput(editor.keywordsInput),
      tags: splitInput(editor.tagsInput)
    })
  } catch (error: any) {
    qualityScoreError.value = error?.message || '评分计算失败'
    qualityScore.value = null
  } finally {
    qualityScoreLoading.value = false
  }
}

async function loadScoreCard() {
  if (!currentArticle.value?.id) return
  scoreCardLoading.value = true
  scoreCardError.value = ''
  try {
    scoreCard.value = await getArticleScoreCard(currentArticle.value.id)
    selectedSuggestions.value = []
  } catch (error: any) {
    scoreCardError.value = error?.message || '评分卡加载失败'
    scoreCard.value = null
  } finally {
    scoreCardLoading.value = false
  }
}

async function handleOptimize(optimizeAll = false) {
  if (!currentArticle.value?.id) return
  optimizeLoading.value = true
  optimizeError.value = ''
  optimizeResult.value = null
  try {
    optimizeResult.value = await optimizeArticle(currentArticle.value.id, {
      suggestionIds: selectedSuggestions.value,
      optimizeAll,
      provider: form.provider
    })
    await loadScoreCard()
    await loadArticleVersions(currentArticle.value.id)
    if (currentArticle.value) {
      const updated = await getContentArticle(currentArticle.value.id)
      currentArticle.value = updated
      fillEditor(updated)
    }
  } catch (error: any) {
    optimizeError.value = error?.message || '优化失败'
  } finally {
    optimizeLoading.value = false
  }
}

function openUploadDialog() {
  uploadDialogVisible.value = true
}

async function handleRecheck(item: ArticleListItem) {
  if (item.publishStatus !== 'published') {
    notifyInfo('只有已发布文章才能进行回测')
    return
  }
  try {
    const run = await startArticleRecheck(item.id, {
      providers: settingsStore.defaultProvider ? [settingsStore.defaultProvider] : [],
      questionLimit: 5,
      priorityMax: 2
    })
    router.push(`/workspace/recheck/${run.runId}`)
  } catch (error: any) {
    notifyError(error, '发起回测失败，请稍后重试')
  }
}

async function handlePublish(item: ArticleListItem) {
  if (publishingId.value === item.id) return
  const confirmed = await confirmAction(`确定发布文章「${item.title}」吗？`, {
    title: '发布文章',
    confirmButtonText: '确认发布',
    tone: 'info'
  })
  if (!confirmed) return

  publishingId.value = item.id
  try {
    const result: ArticlePublishResponse = await publishArticle(item.id)
    const index = articles.value.findIndex(a => a.id === item.id)
    if (index >= 0) {
      articles.value[index] = {
        ...articles.value[index],
        publishStatus: result.publishStatus || 'published',
        status: result.status || 'PUBLISHED'
      }
    }
    notifySuccess('文章已发布')
  } catch (error: any) {
    notifyError(error, '发布失败，请稍后重试')
  } finally {
    publishingId.value = ''
  }
}

async function handleDrawerPublish() {
  if (!currentArticle.value) return
  const item = currentArticle.value
  const confirmed = await confirmAction(`确定提交发布文章「${item.title}」吗？`, {
    title: '发布文章',
    confirmButtonText: '确认发布',
    tone: 'info'
  })
  if (!confirmed) return

  publishingId.value = item.id
  try {
    const result: ArticlePublishResponse = await publishArticle(item.id)
    currentArticle.value = {
      ...item,
      publishStatus: result.publishStatus || 'published',
      status: result.status || 'PUBLISHED'
    }
    const index = articles.value.findIndex(a => a.id === item.id)
    if (index >= 0) {
      articles.value[index] = {
        ...articles.value[index],
        publishStatus: result.publishStatus || 'published',
        status: result.status || 'PUBLISHED'
      }
    }
    notifySuccess('文章已发布')
  } catch (error: any) {
    notifyError(error, '发布失败，请稍后重试')
  } finally {
    publishingId.value = ''
  }
}

function switchToEdit() {
  if (currentArticle.value) {
    fillEditor(currentArticle.value)
  }
  drawerMode.value = 'edit'
}

async function loadArticleApprovals(articleId: string) {
  approvalLoading.value = true
  try {
    approvalRecords.value = await getArticleApprovals(articleId)
  } catch (error: any) {
    console.warn('加载审批记录失败', error)
    approvalRecords.value = []
  } finally {
    approvalLoading.value = false
  }
}

async function loadArticleVersions(articleId: string) {
  versionsLoading.value = true
  try {
    versions.value = await getArticleVersions(articleId)
  } catch (error: any) {
    console.warn('加载版本历史失败', error)
    versions.value = []
  } finally {
    versionsLoading.value = false
  }
}

async function handleApprovalSubmit() {
  if (!currentArticle.value) return
  approvalSubmitting.value = true
  try {
    const result = await approveArticle(currentArticle.value.id, {
      action: approvalAction.value,
      comment: approvalComment.value
    })
    approvalRecords.value.unshift(result)
    approvalComment.value = ''
    approvalAction.value = 'comment'

    const refreshed = await getContentArticle(currentArticle.value.id)
    currentArticle.value = refreshed
    fillEditor(refreshed)

    const index = articles.value.findIndex(a => a.id === refreshed.id)
    if (index >= 0) {
      articles.value[index] = {
        ...articles.value[index],
        status: refreshed.status,
        reviewStatus: refreshed.reviewStatus,
        publishStatus: refreshed.publishStatus
      }
    }
  } catch (error: any) {
    articleSaveError.value = error?.message || '审批提交失败'
  } finally {
    approvalSubmitting.value = false
  }
}

function actionLabel(action?: string) {
  const map: Record<string, string> = {
    approve: '通过',
    reject: '驳回',
    comment: '备注'
  }
  return map[action || ''] || action || '-'
}

function statusLabel(value?: string) {
  const map: Record<string, string> = {
    DRAFT: '草稿',
    IN_REVIEW: '审核中',
    APPROVED: '已通过',
    PUBLISHED: '已发布',
    ARCHIVED: '已归档'
  }
  return map[value || ''] || value || '-'
}

function viewVersion(version: ArticleVersion) {
  viewingVersion.value = viewingVersion.value?.id === version.id ? null : version
}

async function handleUpdateArticle() {
  if (!editor.id) return

  articleSaving.value = true
  articleSaveMessage.value = ''
  articleSaveError.value = ''

  try {
    const updated = await updateContentArticle(editor.id, {
      title: editor.title,
      summary: editor.summary,
      content: editor.content,
      tags: splitInput(editor.tagsInput),
      keywords: splitInput(editor.keywordsInput),
      status: editor.status,
      assigneeId: editor.assigneeId ? Number(editor.assigneeId) : 0,
      dueDate: editor.dueDate ? toIsoDateTime(editor.dueDate) : ''
    })

    currentArticle.value = updated
    fillEditor(updated)
    articleSaveMessage.value = '修改已保存'
    drawerMode.value = 'view'
    notifySuccess('文章修改已保存')

    const index = articles.value.findIndex(item => item.id === updated.id)
    if (index >= 0) {
      articles.value[index] = {
        ...articles.value[index],
        title: updated.title,
        status: updated.status,
        tags: updated.tags,
        keywords: updated.keywords,
        qualityScore: updated.qualityScore,
        reviewStatus: updated.reviewStatus,
        publishStatus: updated.publishStatus,
        visibilityRecheckStatus: updated.visibilityRecheckStatus,
        createdAt: updated.createdAt || articles.value[index].createdAt,
        assigneeId: updated.assigneeId ? String(updated.assigneeId) : undefined,
        assigneeName: updated.assigneeName,
        dueDate: updated.dueDate
      }
    }
  } catch (error: any) {
    articleSaveError.value = error?.message || '文章保存失败'
  } finally {
    articleSaving.value = false
  }
}

async function loadArticles() {
  articlesError.value = ''
  try {
    const data = await getArticleList({
      keyword: filters.keyword || undefined,
      sourceType: filters.sourceType || undefined,
      reviewStatus: filters.reviewStatus || undefined
    })

    let rawList: any[] = []
    if (Array.isArray(data)) rawList = data
    else if (Array.isArray(data?.records)) rawList = data.records
    else if (Array.isArray(data?.list)) rawList = data.list
    else if (Array.isArray(data?.items)) rawList = data.items

    let normalized = normalizeArticles(rawList)
    if (activePipelineStage.value === 'published') {
      normalized = normalized.filter((item) => item.publishStatus === 'published')
    }
    articles.value = normalized
  } catch (error: any) {
    articles.value = []
    articlesError.value = error?.message || '文章列表加载失败'
  }
}

function sourceLabel(value?: string) {
  const map: Record<string, string> = {
    AI_GENERATION: 'AI 自动化文章',
    UPLOAD: '上传的文章',
    MANUAL: '手动创建'
  }
  return map[value || ''] || value || '-'
}

function reviewLabel(value?: string) {
  const map: Record<string, string> = {
    not_submitted: '未提交',
    pending: '待审核',
    approved: '已审核',
    rejected: '已驳回'
  }
  return map[value || ''] || value || '-'
}

function publishLabel(value?: string) {
  const map: Record<string, string> = {
    unpublished: '未发布',
    partial_published: '部分发布',
    published: '已发布'
  }
  return map[value || ''] || value || '-'
}

watch(
  () => ({
    showCreatePanel: showCreatePanel.value,
    keywordInput: keywordInput.value,
    provider: form.provider,
    scene: form.scene,
    contentType: form.contentType,
    templateId: form.templateId,
    sourceType: form.sourceType,
    manualTopic: form.manualTopic,
    prompt: form.prompt,
    targetAudience: form.targetAudience,
    searchIntent: form.searchIntent,
    generateSchema: form.generateSchema,
    options: { ...form.options }
  }),
  () => {
    saveDraftToLocal()
  },
  { deep: true }
)

watch(() => editor.title, scheduleQualityScoreUpdate)
watch(() => editor.content, scheduleQualityScoreUpdate)
watch(() => editor.keywordsInput, scheduleQualityScoreUpdate)
watch(() => editor.tagsInput, scheduleQualityScoreUpdate)

async function handleDeleteArticle(item: ArticleListItem) {
  const confirmed = await confirmAction(
    `确定要删除文章「${item.title}」吗？删除后无法恢复。`,
    { title: '删除文章', confirmButtonText: '删除', tone: 'error' }
  )
  if (!confirmed) return

  try {
    await deleteContentArticle(item.id)
    await loadArticles()
    notifySuccess('文章已删除')
  } catch (error: any) {
    console.error('删除文章失败:', error)
    notifyError(error, '删除文章失败，请稍后重试')
  }
}

async function loadBrandProfile() {
  brandLoading.value = true
  brandError.value = ''
  try {
    currentBrand.value = await getCurrentBrand()
  } catch (error) {
    // 品牌档案属于增强上下文，读取失败不应阻塞文章列表；生成时会明确提示用户。
    currentBrand.value = null
    brandError.value = '品牌档案暂不可用'
    console.warn('读取当前品牌档案失败:', error)
  } finally {
    brandLoading.value = false
  }
}

onMounted(() => {
  settingsStore.load()
  void loadBrandProfile()
  restoreDraftFromLocal()
  if (route.query.search) {
    filters.keyword = String(route.query.search)
  }
  if (route.query.reviewStatus) {
    filters.reviewStatus = String(route.query.reviewStatus)
  }
  loadArticles()

  const unfinishedTask = readStoredGenerationTask()
  if (unfinishedTask) {
    showCreatePanel.value = true
    startPolling(unfinishedTask.recordId, unfinishedTask.startedAt)
  }

  if (route.query.topic || route.query.prompt || route.query.keywords || route.query.action === 'create_from_report') {
    showCreatePanel.value = true
    if (route.query.sourceType) {
      form.sourceType = String(route.query.sourceType)
    }
    if (route.query.sourceId) {
      form.sourceId = String(route.query.sourceId)
    }
    if (route.query.topic) {
      form.manualTopic = String(route.query.topic)
    }
    if (route.query.prompt) {
      form.prompt = String(route.query.prompt)
    }
    if (route.query.keywords) {
      keywordInput.value = String(route.query.keywords)
    }
    if (route.query.templateId) {
      form.templateId = String(route.query.templateId)
    }
    if (route.query.contentType) {
      form.contentType = String(route.query.contentType)
    }
    setTimeout(() => {
      createPanelRef.value?.scrollIntoView({ behavior: 'smooth', block: 'start' })
    }, 100)
    router.replace({ path: route.path })
  }
})

watch(
  () => settingsStore.defaultProvider,
  (provider) => {
    if (provider && !settingsStore.availableProviders.some((item) => item.code === form.provider)) {
      form.provider = provider
    }
  },
  { immediate: true }
)

onBeforeUnmount(() => {
  clearGenerationTracking()
})
</script>

<style scoped src="./articles.css"></style>
