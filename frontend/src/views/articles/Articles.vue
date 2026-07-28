<template>
  <div class="content-page">
    <ArticlesHero @upload="openUploadDialog" @create="openCreatePanel" />

    <ArticleStatsGrid :stats="stats" />

    <section v-if="showCreatePanel" ref="createPanelRef" class="create-panel">
      <div class="panel-header">
        <div>
          <div class="eyebrow">AI CONTENT GENERATION</div>
          <h2>AI 创作文章</h2>
          <p>围绕品牌知识、关键词、用户问题和可见度风险，生成可沉淀为内容资产的 GEO 文章。</p>
        </div>
        <button class="ghost-btn" type="button" @click="showCreatePanel = false">收起</button>
      </div>

      <div class="form-grid">
        <label>
          <span>模型供应商</span>
          <select v-model="form.provider">
            <option value="deepseek">DeepSeek</option>
            <option value="doubao">豆包</option>
            <option value="qwen">通义千问</option>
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
          <input v-model="keywordInput" placeholder="GEO优化, AI可见度, AI搜索优化" />
        </label>

        <label>
          <span>目标读者</span>
          <input v-model="form.targetAudience" placeholder="中小企业老板、市场负责人" />
        </label>
      </div>

      <div class="option-row">
        <label><input v-model="form.options.includeSummary" type="checkbox" /> 生成摘要</label>
        <label><input v-model="form.options.includeFaq" type="checkbox" /> 生成 FAQ</label>
        <label><input v-model="form.options.includeCta" type="checkbox" /> 生成 CTA</label>
        <label><input v-model="form.options.avoidCompetitorAttack" type="checkbox" /> 避免攻击竞品</label>
        <label><input v-model="form.generateSchema" type="checkbox" /> 生成 Schema.org 标记</label>
        <label><input v-model="form.forceKnowledgeItems" type="checkbox" @change="onForceKnowledgeChange" /> 强制引用知识项</label>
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
        <button class="primary-btn" type="button" :disabled="generating" @click="handleGenerate">
          {{ generating ? '生成中...' : '开始生成' }}
        </button>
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

      <article class="markdown-preview">
        <pre>{{ generationResult.content }}</pre>
      </article>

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

      <div class="panel-actions">
        <button class="secondary-btn" type="button" @click="handleGenerate" :disabled="generating">
          重新生成
        </button>
        <button class="primary-btn" type="button" @click="handleSaveDraft" :disabled="saving || !!savedArticleId">
          {{ savedArticleId ? '已保存草稿' : saving ? '保存中...' : '保存为草稿' }}
        </button>
        <span v-if="savedArticleId" class="success-text">文章 ID：{{ savedArticleId }}</span>
        <span v-if="saveError" class="error-text">{{ saveError }}</span>
      </div>
    </section>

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

    <div v-if="articleDrawerVisible" class="drawer-mask" @click.self="closeArticleDrawer">
      <aside class="article-drawer">
        <div class="drawer-header">
          <div>
            <div class="eyebrow">{{ drawerMode === 'edit' ? 'EDIT ARTICLE' : 'ARTICLE PREVIEW' }}</div>
            <h2>{{ drawerMode === 'edit' ? '编辑文章' : '查看文章' }}</h2>
          </div>
          <button class="ghost-btn" type="button" @click="closeArticleDrawer">关闭</button>
        </div>

        <div v-if="articleLoading" class="drawer-loading">文章加载中...</div>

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

            <article class="article-content-preview">
              <pre>{{ currentArticle.content }}</pre>
            </article>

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
      </aside>
    </div>

    <div v-if="uploadDialogVisible" class="dialog-mask" @click.self="closeUploadDialog">
      <section class="dialog upload-dialog">
        <div class="dialog-head">
          <div>
            <div class="eyebrow">UPLOAD ARTICLE</div>
            <h2>上传文章</h2>
            <p>支持 Markdown / Word / TXT / PDF，系统会自动解析标题、正文和标签。</p>
          </div>
          <button class="ghost-btn" type="button" @click="closeUploadDialog">关闭</button>
        </div>

        <div
          class="upload-dropzone"
          :class="{ active: isDragging }"
          @dragenter.prevent="isDragging = true"
          @dragover.prevent="isDragging = true"
          @dragleave.prevent="isDragging = false"
          @drop.prevent="handleUploadDrop"
          @click="triggerFileInput"
        >
          <input :ref="setUploadInputRef" type="file" accept=".md,.markdown,.doc,.docx,.txt,.pdf" hidden @change="handleUploadFileChange" />
          <div v-if="uploadFile" class="upload-file">
            <strong>{{ uploadFile.name }}</strong>
            <span>{{ formatFileSize(uploadFile.size) }}</span>
          </div>
          <div v-else class="upload-placeholder">
            <strong>点击选择文件或拖拽到此处</strong>
            <span>支持 .md .doc .docx .txt .pdf，单个文件不超过 20MB</span>
          </div>
        </div>

        <div v-if="uploadError" class="upload-error">{{ uploadError }}</div>
        <div v-if="uploadSuccess" class="upload-success">{{ uploadSuccess }}</div>

        <div class="dialog-actions">
          <button class="secondary-btn" type="button" @click="closeUploadDialog">取消</button>
          <button class="primary-btn" type="button" :disabled="!uploadFile || uploading" @click="handleUpload">
            {{ uploading ? '上传解析中...' : '开始上传' }}
          </button>
        </div>
      </section>
    </div>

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
  getGenerationProgressSseUrl,
  optimizeArticle,
  publishArticle,
  saveGeneratedArticle,
  startArticleRecheck,
  startContentGeneration,
  updateContentArticle,
  uploadArticle,
  type ArticleApprovalRecord,
  type ArticleListItem,
  type ArticleMonitoringTrendResponse,
  type ArticleOptimizeResponse,
  type ArticlePublishResponse,
  type ArticleQualityScoreResponse,
  type ArticleUploadResponse,
  type ArticleVersion,
  type ContentArticleDetail,
  type ContentGenerationRequest,
  type ContentGenerationResponse,
  type ContentScoreCard,
  type GenerationProgressEvent
} from '@/api/content'
import { getBrandKnowledgeItems, getKnowledgeContext, type BrandKnowledgeItem, type KnowledgeContext } from '@/api/knowledge'
import { getToken } from '@/api/request'
import ArticleStatsGrid from './components/ArticleStatsGrid.vue'
import ArticleTable from './components/ArticleTable.vue'
import ArticlesHero from './components/ArticlesHero.vue'
import { normalizeArticles, type ArticleFilters } from './utils'

const router = useRouter()
const route = useRoute()

const DRAFT_KEY = 'lingque_content_generation_draft'
const TASK_KEY = 'lingque_content_generation_task'

const showCreatePanel = ref(false)
const createPanelRef = ref<HTMLElement | null>(null)
const generating = ref(false)
const saving = ref(false)
const generateError = ref('')
const saveError = ref('')
const generationStatusText = ref('')
const generationResult = ref<ContentGenerationResponse | null>(null)
const savedArticleId = ref('')
const activeRecordId = ref('')
const contextLoading = ref(false)
const contextError = ref('')
const knowledgeContext = ref<KnowledgeContext | null>(null)
const generationProgress = ref(0)
const generationStage = ref('')
const sseSupported = ref(typeof EventSource !== 'undefined')

let pollingTimer: number | undefined
let eventSource: EventSource | null = null

const keywordInput = ref('GEO优化, AI可见度, AI搜索优化')

const form = reactive<ContentGenerationRequest>({
  provider: 'deepseek',
  scene: 'GEO_ARTICLE',
  contentType: 'ARTICLE',
  templateId: '',
  sourceType: 'manual',
  manualTopic: '企业如何提升 AI 搜索结果中的品牌可见度',
  prompt: '请围绕企业如何提升 AI 搜索结果中的品牌可见度，写一篇适合发布在官网知识库的 GEO 优化文章。内容要专业、可信、结构清晰，并包含 FAQ 和行动引导。',
  targetKeywords: [],
  targetAudience: '中小企业老板、市场负责人',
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
    avoidCompetitorAttack: true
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
const uploadInputRef = ref<HTMLInputElement | null>(null)
const uploadFile = ref<File | null>(null)
const uploading = ref(false)
const uploadError = ref('')
const uploadSuccess = ref('')
const isDragging = ref(false)

const publishingId = ref('')

const editor = reactive({
  id: '',
  title: '',
  summary: '',
  content: '',
  tagsInput: '',
  keywordsInput: '',
  status: 'DRAFT'
})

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
  const pending = articles.value.filter(item => item.reviewStatus === 'not_submitted').length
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
    retrieve_knowledge: '检索品牌知识',
    generate_outline: '生成文章大纲',
    generate_body: '生成正文内容',
    score: '质量评分',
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
    const url = getGenerationProgressSseUrl(recordId, getToken())
    eventSource = new EventSource(url)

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
      generating.value = false
      generationProgress.value = 100
      generationStage.value = 'complete'
      generationStatusText.value = '生成完成，可以预览并保存为草稿'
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

    generationStatusText.value = 'AI 正在生成内容，页面可保持打开，也可以稍后返回查看'
  } catch (error: any) {
    generateError.value = error?.message || '查询生成状态失败'
    generating.value = false
    generationStatusText.value = ''
    clearGenerationTracking()
  }
}

function startPollingFallback(recordId: string) {
  generationStatusText.value = '实时进度推送不可用，已切换为轮询模式'
  pollGeneration(recordId)
  pollingTimer = window.setInterval(() => {
    pollGeneration(recordId)
  }, 3000)
}

function startPolling(recordId: string) {
  clearGenerationTracking()
  activeRecordId.value = recordId
  localStorage.setItem(TASK_KEY, recordId)
  generating.value = true
  generationProgress.value = 0
  generationStage.value = 'start'
  generationStatusText.value = '生成任务已提交，正在等待模型返回结果'

  connectProgressSse(recordId)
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

function updateFilters(nextFilters: ArticleFilters) {
  Object.assign(filters, nextFilters)
}

async function handleGenerate() {
  generateError.value = ''
  saveError.value = ''
  generationStatusText.value = ''
  savedArticleId.value = ''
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

    articles.value.unshift({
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
    })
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

function fillEditor(article: ContentArticleDetail) {
  editor.id = article.id
  editor.title = article.title || ''
  editor.summary = article.summary || ''
  editor.content = article.content || ''
  editor.tagsInput = (article.tags || []).join(', ')
  editor.keywordsInput = (article.keywords || []).join(', ')
  editor.status = article.status || 'DRAFT'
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

function closeArticleDrawer() {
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
  uploadFile.value = null
  uploadError.value = ''
  uploadSuccess.value = ''
  isDragging.value = false
}

function closeUploadDialog() {
  uploadDialogVisible.value = false
  uploadFile.value = null
  uploadError.value = ''
  uploadSuccess.value = ''
  isDragging.value = false
}

function setUploadInputRef(el: unknown) {
  uploadInputRef.value = el as HTMLInputElement | null
}

function triggerFileInput() {
  uploadInputRef.value?.click()
}

function handleUploadFileChange(event: Event) {
  const target = event.target as HTMLInputElement
  const file = target.files?.[0]
  if (file) {
    uploadFile.value = file
    uploadError.value = ''
    uploadSuccess.value = ''
  }
}

function handleUploadDrop(event: DragEvent) {
  isDragging.value = false
  const file = event.dataTransfer?.files?.[0]
  if (file) {
    uploadFile.value = file
    uploadError.value = ''
    uploadSuccess.value = ''
  }
}

function formatFileSize(size?: number) {
  if (size === undefined || size === null) return '-'
  if (size < 1024) return `${size} B`
  if (size < 1024 * 1024) return `${(size / 1024).toFixed(1)} KB`
  return `${(size / (1024 * 1024)).toFixed(1)} MB`
}

async function handleUpload() {
  if (!uploadFile.value) return

  uploading.value = true
  uploadError.value = ''
  uploadSuccess.value = ''

  try {
    const result: ArticleUploadResponse = await uploadArticle(uploadFile.value)
    uploadSuccess.value = `上传成功：${result.title || result.articleId}`
    uploadFile.value = null
    if (uploadInputRef.value) {
      uploadInputRef.value.value = ''
    }
    await loadArticles()
  } catch (error: any) {
    uploadError.value = error?.message || '上传解析失败，请检查文件格式或稍后重试'
  } finally {
    uploading.value = false
  }
}

async function handleRecheck(item: ArticleListItem) {
  if (item.publishStatus !== 'published') {
    alert('只有已发布文章才能进行回测')
    return
  }
  try {
    const run = await startArticleRecheck(item.id, {
      providers: ['deepseek'],
      questionLimit: 5,
      priorityMax: 2
    })
    router.push(`/workspace/recheck/${run.runId}`)
  } catch (error: any) {
    alert(error?.message || '发起回测失败，请稍后重试')
  }
}

async function handlePublish(item: ArticleListItem) {
  if (publishingId.value === item.id) return
  if (!confirm(`确定发布文章「${item.title}」吗？`)) return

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
  } catch (error: any) {
    alert(error?.message || '发布失败，请稍后重试')
  } finally {
    publishingId.value = ''
  }
}

async function handleDrawerPublish() {
  if (!currentArticle.value) return
  const item = currentArticle.value
  if (!confirm(`确定提交发布文章「${item.title}」吗？`)) return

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
  } catch (error: any) {
    alert(error?.message || '发布失败，请稍后重试')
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
      status: editor.status
    })

    currentArticle.value = updated
    fillEditor(updated)
    articleSaveMessage.value = '修改已保存'
    drawerMode.value = 'view'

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
        createdAt: updated.createdAt || articles.value[index].createdAt
      }
    }
  } catch (error: any) {
    articleSaveError.value = error?.message || '文章保存失败'
  } finally {
    articleSaving.value = false
  }
}

async function loadArticles() {
  try {
    const data = await getArticleList({
      keyword: filters.keyword || undefined,
      sourceType: filters.sourceType || undefined,
      reviewStatus: filters.reviewStatus || undefined
    })

    if (Array.isArray(data)) {
      articles.value = normalizeArticles(data)
      return
    }

    if (Array.isArray(data?.records)) {
      articles.value = normalizeArticles(data.records)
      return
    }

    if (Array.isArray(data?.list)) {
      articles.value = normalizeArticles(data.list)
      return
    }

    if (Array.isArray(data?.items)) {
      articles.value = normalizeArticles(data.items)
      return
    }
  } catch {
    // 旧文章列表接口如果暂未适配，不影响 AI 创作主链路。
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
  if (!confirm(`确定要删除文章「${item.title}」吗？此操作不可撤销。`)) return
  try {
    await deleteContentArticle(item.id)
    await loadArticles()
  } catch (error: any) {
    console.error('删除文章失败:', error)
    const errorMsg = error?.response?.data?.message || '删除文章失败，请稍后重试'
    alert(errorMsg)
  }
}

onMounted(() => {
  restoreDraftFromLocal()
  loadArticles()

  const unfinishedTask = localStorage.getItem(TASK_KEY)
  if (unfinishedTask) {
    showCreatePanel.value = true
    startPolling(unfinishedTask)
  }

  if (route.query.topic || route.query.prompt || route.query.keywords || route.query.action === 'create_from_report') {
    showCreatePanel.value = true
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

onBeforeUnmount(() => {
  clearGenerationTracking()
})
</script>

<style scoped>
.content-page {
  min-height: 100%;
  padding: 28px;
  background: #f6f7fb;
  color: #111827;
}

.hero,
.create-panel,
.result-panel,
.table-card {
  background: #ffffff;
  border: 1px solid #e5e7eb;
  border-radius: 22px;
  box-shadow: 0 16px 40px rgba(15, 23, 42, 0.06);
}

.hero {
  display: flex;
  justify-content: space-between;
  gap: 24px;
  padding: 30px;
}

.eyebrow {
  margin-bottom: 8px;
  font-size: 12px;
  letter-spacing: 0.12em;
  color: #6b7280;
  font-weight: 700;
}

h1,
h2,
h3,
p {
  margin: 0;
}

h1 {
  font-size: 32px;
  line-height: 1.2;
}

h2 {
  font-size: 22px;
}

.hero p,
.panel-header p,
.table-header p {
  margin-top: 10px;
  color: #6b7280;
  line-height: 1.7;
}

.hero-actions,
.panel-actions {
  display: flex;
  align-items: center;
  gap: 12px;
}

.primary-btn,
.secondary-btn,
.ghost-btn,
.link-btn {
  border: none;
  border-radius: 12px;
  cursor: pointer;
  font-weight: 700;
}

.primary-btn {
  padding: 12px 18px;
  background: #111827;
  color: #ffffff;
}

.primary-btn:disabled {
  cursor: not-allowed;
  opacity: 0.55;
}

.secondary-btn {
  padding: 12px 18px;
  background: #eef2ff;
  color: #1f2937;
}

.ghost-btn {
  padding: 10px 14px;
  background: #f3f4f6;
  color: #374151;
}

.link-btn {
  margin-right: 8px;
  background: transparent;
  color: #2563eb;
}

.stats-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(160px, 1fr));
  gap: 16px;
  margin: 18px 0;
}

.stat-card {
  padding: 20px;
  background: #ffffff;
  border: 1px solid #e5e7eb;
  border-radius: 18px;
}

.stat-card span,
.score-card span,
.quality-grid span {
  display: block;
  color: #6b7280;
  font-size: 13px;
}

.stat-card strong {
  display: block;
  margin-top: 8px;
  font-size: 28px;
}

.create-panel,
.result-panel,
.table-card {
  margin-top: 18px;
  padding: 24px;
}

.panel-header,
.result-header,
.table-header {
  display: flex;
  justify-content: space-between;
  gap: 20px;
  margin-bottom: 22px;
}

.form-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(220px, 1fr));
  gap: 16px;
}

.full-field {
  display: block;
  margin-top: 16px;
}

label span {
  display: block;
  margin-bottom: 8px;
  color: #374151;
  font-size: 14px;
  font-weight: 700;
}

input,
select,
textarea {
  width: 100%;
  box-sizing: border-box;
  border: 1px solid #d1d5db;
  border-radius: 12px;
  padding: 12px 14px;
  background: #ffffff;
  color: #111827;
  font: inherit;
}

textarea {
  resize: vertical;
  line-height: 1.7;
}

.option-row {
  display: flex;
  flex-wrap: wrap;
  gap: 16px;
  margin: 18px 0;
  color: #374151;
}

.option-row label {
  display: flex;
  align-items: center;
  gap: 8px;
}

.option-row input {
  width: auto;
}

.error-text {
  color: #dc2626;
  font-weight: 700;
}

.success-text {
  color: #059669;
  font-weight: 700;
}

.score-card {
  min-width: 110px;
  height: 90px;
  border-radius: 18px;
  background: #f9fafb;
  display: flex;
  flex-direction: column;
  justify-content: center;
  align-items: center;
  border: 1px solid #e5e7eb;
}

.score-card strong {
  margin-top: 6px;
  font-size: 30px;
}

.meta-row,
.tag-row {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  margin-bottom: 14px;
}

.meta-row span,
.tag-row span,
.article-tags span {
  padding: 6px 10px;
  border-radius: 999px;
  background: #f3f4f6;
  color: #374151;
  font-size: 12px;
}

.schema-row {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 18px;
}

.schema-badge {
  padding: 6px 10px;
  border-radius: 999px;
  font-size: 12px;
  font-weight: 600;
}

.schema-badge.yes {
  background: #dcfce7;
  color: #166534;
}

.schema-badge.no {
  background: #f3f4f6;
  color: #6b7280;
}

.markdown-preview {
  margin-top: 16px;
  border-radius: 16px;
  background: #0f172a;
  color: #f8fafc;
  overflow: auto;
}

.markdown-preview pre {
  margin: 0;
  padding: 22px;
  white-space: pre-wrap;
  line-height: 1.8;
  font-family: ui-monospace, SFMono-Regular, Menlo, Monaco, Consolas, monospace;
}

.faq-block,
.cta-block {
  margin-top: 18px;
  padding: 18px;
  border-radius: 16px;
  background: #f9fafb;
  border: 1px solid #e5e7eb;
}

.faq-item {
  margin-top: 14px;
}

.faq-item p,
.cta-block p {
  margin-top: 8px;
  color: #4b5563;
  line-height: 1.7;
}

.quality-grid {
  display: grid;
  grid-template-columns: repeat(5, minmax(120px, 1fr));
  gap: 12px;
  margin-top: 18px;
}

.quality-grid div {
  padding: 14px;
  border-radius: 14px;
  background: #f9fafb;
  border: 1px solid #e5e7eb;
}

.quality-grid strong {
  display: block;
  margin-top: 6px;
  font-size: 20px;
}

.filters {
  display: grid;
  grid-template-columns: 1.4fr 1fr 1fr auto;
  gap: 12px;
  margin-bottom: 16px;
}

.table-wrap {
  overflow: auto;
}

table {
  width: 100%;
  border-collapse: collapse;
  background: #ffffff;
}

th,
td {
  padding: 14px 12px;
  border-bottom: 1px solid #e5e7eb;
  text-align: left;
  vertical-align: top;
  font-size: 14px;
}

th {
  color: #6b7280;
  font-size: 13px;
  background: #f9fafb;
}

.article-title {
  font-weight: 800;
}

.article-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
  margin-top: 8px;
}

.empty-cell {
  padding: 34px;
  text-align: center;
  color: #6b7280;
}

@media (max-width: 900px) {
  .hero,
  .panel-header,
  .result-header,
  .table-header {
    flex-direction: column;
  }

  .stats-grid,
  .form-grid,
  .quality-grid,
  .filters {
    grid-template-columns: 1fr;
  }
}

/* ===== Content studio wide-screen refinement ===== */
.content-page {
  width: 100%;
  box-sizing: border-box;
  padding: 24px 32px 40px;
}

.hero,
.create-panel,
.result-panel,
.table-card {
  width: 100%;
  box-sizing: border-box;
}

.create-panel {
  overflow: hidden;
}

.table-card {
  min-height: 320px;
}

@media (min-width: 1440px) {
  .content-page {
    padding-left: 40px;
    padding-right: 40px;
  }

  .form-grid {
    grid-template-columns: repeat(2, minmax(320px, 1fr));
  }

  .filters {
    grid-template-columns: minmax(360px, 1.4fr) minmax(220px, 1fr) minmax(220px, 1fr) auto;
  }
}

@media (min-width: 1680px) {
  .content-page {
    padding-left: 48px;
    padding-right: 48px;
  }
}



/* ===== Article-level generation explanation ===== */
.generation-explain {
  margin: 20px 0;
  padding: 18px;
  border: 1px solid rgba(20, 83, 45, 0.12);
  border-radius: 18px;
  background: linear-gradient(180deg, rgba(240, 253, 244, 0.88), rgba(255, 255, 255, 0.96));
}

.drawer-explain {
  margin-top: 18px;
}

.explain-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  margin-bottom: 16px;
}

.explain-head h3 {
  margin: 4px 0 0;
  font-size: 18px;
  color: #153b2f;
}

.explain-status {
  padding: 7px 12px;
  border-radius: 999px;
  background: #f1f5f9;
  color: #64748b;
  font-size: 13px;
  font-weight: 700;
  white-space: nowrap;
}

.explain-status.active {
  background: #dcfce7;
  color: #15803d;
}

.explain-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 12px;
}

.explain-card {
  padding: 14px;
  border-radius: 14px;
  background: #fff;
  border: 1px solid rgba(15, 23, 42, 0.08);
}

.explain-card span {
  display: block;
  font-size: 13px;
  color: #64748b;
}

.explain-card strong {
  display: block;
  margin: 6px 0 4px;
  font-size: 24px;
  color: #14532d;
}

.explain-card small {
  color: #94a3b8;
  font-size: 12px;
}

.explain-detail,
.quality-mini {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-top: 14px;
}

.explain-detail span,
.quality-mini span {
  padding: 6px 10px;
  border-radius: 999px;
  background: rgba(255, 255, 255, 0.8);
  border: 1px solid rgba(15, 23, 42, 0.08);
  color: #475569;
  font-size: 12px;
}

.explain-warning {
  margin: 14px 0 0;
  padding: 12px 14px;
  border-radius: 12px;
  background: #fffbeb;
  border: 1px solid #fde68a;
  color: #92400e;
  font-size: 13px;
  line-height: 1.7;
}

.article-generation-loading {
  margin: 16px 0;
  padding: 12px 14px;
  border-radius: 12px;
  background: #f8fafc;
  color: #64748b;
  font-size: 13px;
}

@media (max-width: 960px) {
  .explain-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }

  .explain-head {
    align-items: flex-start;
    flex-direction: column;
  }
}

@media (max-width: 640px) {
  .explain-grid {
    grid-template-columns: 1fr;
  }
}

/* ===== Article drawer ===== */
.drawer-mask {
  position: fixed;
  inset: 0;
  z-index: 100;
  display: flex;
  justify-content: flex-end;
  background: rgba(15, 23, 42, 0.36);
  backdrop-filter: blur(4px);
}

.article-drawer {
  width: min(860px, 88vw);
  height: 100vh;
  overflow: auto;
  background: #ffffff;
  box-shadow: -24px 0 60px rgba(15, 23, 42, 0.22);
  padding: 26px;
  box-sizing: border-box;
}

.drawer-header,
.drawer-actions {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
}

.drawer-header {
  padding-bottom: 18px;
  border-bottom: 1px solid #e5e7eb;
  margin-bottom: 20px;
}

.drawer-loading {
  padding: 40px;
  text-align: center;
  color: #6b7280;
}

.article-view h1 {
  font-size: 28px;
  line-height: 1.35;
  margin-bottom: 12px;
}

.article-summary {
  color: #4b5563;
  line-height: 1.8;
  margin-bottom: 18px;
}

.article-content-preview {
  margin-top: 18px;
  border-radius: 16px;
  background: #f8fafc;
  border: 1px solid #e5e7eb;
  overflow: auto;
}

.article-content-preview pre {
  margin: 0;
  padding: 22px;
  white-space: pre-wrap;
  line-height: 1.85;
  font-family: inherit;
  color: #111827;
}

.article-edit .full-field {
  margin-top: 16px;
}

.article-edit textarea {
  line-height: 1.75;
}

.drawer-actions {
  justify-content: flex-start;
  margin-top: 20px;
  padding-top: 18px;
  border-top: 1px solid #e5e7eb;
}


/* ===== Knowledge enhanced generation badge ===== */
.knowledge-usage-card {
  display: flex;
  justify-content: space-between;
  gap: 18px;
  align-items: center;
  margin: 16px 0;
  padding: 16px 18px;
  border: 1px solid #bbf7d0;
  border-radius: 16px;
  background: #f0fdf4;
}

.knowledge-usage-card strong {
  display: block;
  color: #166534;
  font-size: 15px;
  margin-bottom: 4px;
}

.knowledge-usage-card span {
  color: #166534;
  font-size: 13px;
}

.knowledge-usage-metrics {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  justify-content: flex-end;
}

.knowledge-usage-metrics span {
  padding: 6px 10px;
  border-radius: 999px;
  background: #dcfce7;
  font-weight: 800;
}

@media (max-width: 900px) {
  .knowledge-usage-card {
    flex-direction: column;
    align-items: flex-start;
  }

  .knowledge-usage-metrics {
    justify-content: flex-start;
  }
}


/* ===== Knowledge context preview ===== */
.knowledge-context-preview {
  margin: 18px 0;
  padding: 18px;
  border: 1px solid #dbeafe;
  border-radius: 18px;
  background: #f8fbff;
}

.context-head {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  gap: 18px;
}

.context-head h3,
.context-panel h4,
.context-items h4 {
  margin: 0;
  color: #111827;
}

.context-head p {
  margin-top: 8px;
  color: #6b7280;
  line-height: 1.7;
}

.context-error {
  margin-top: 12px;
  padding: 10px 12px;
  color: #dc2626;
  background: #fef2f2;
  border: 1px solid #fecaca;
  border-radius: 12px;
  font-weight: 700;
}

.context-body {
  display: grid;
  gap: 14px;
  margin-top: 16px;
}

.context-metrics {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 12px;
}

.context-metrics article,
.context-panel,
.context-item {
  border: 1px solid #e5e7eb;
  background: #ffffff;
  border-radius: 16px;
}

.context-metrics article {
  padding: 14px;
  display: grid;
  gap: 6px;
}

.context-metrics span {
  color: #6b7280;
  font-size: 12px;
}

.context-metrics strong {
  color: #111827;
  font-size: 20px;
}

.context-columns {
  display: grid;
  grid-template-columns: 1.1fr 0.9fr;
  gap: 14px;
}

.context-panel {
  padding: 16px;
}

.context-panel p {
  margin-top: 8px;
  color: #4b5563;
  line-height: 1.7;
}

.context-panel ul {
  margin: 8px 0 0;
  padding-left: 18px;
  color: #4b5563;
  line-height: 1.8;
}

.muted {
  color: #6b7280;
  font-size: 13px;
}

.context-items {
  display: grid;
  gap: 12px;
}

.context-item {
  padding: 16px;
}

.context-item-top {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-bottom: 10px;
}

.context-item-top span {
  padding: 5px 9px;
  border-radius: 999px;
  background: #eff6ff;
  color: #1d4ed8;
  font-size: 12px;
  font-weight: 800;
}

.context-item strong {
  display: block;
  color: #111827;
  margin-bottom: 8px;
}

.context-item p {
  color: #4b5563;
  line-height: 1.7;
}

.context-evidence-list {
  display: grid;
  gap: 8px;
  margin-top: 12px;
}

.context-evidence {
  display: flex;
  justify-content: space-between;
  gap: 12px;
  padding: 9px 10px;
  border-radius: 12px;
  background: #f9fafb;
}

.context-evidence span {
  min-width: 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  color: #111827;
  font-weight: 800;
  font-size: 13px;
}

.context-evidence small {
  color: #6b7280;
  white-space: nowrap;
}

@media (max-width: 900px) {
  .context-head,
  .context-evidence {
    flex-direction: column;
  }

  .context-metrics,
  .context-columns {
    grid-template-columns: 1fr;
  }
}

/* ===== Upload dialog ===== */
.upload-dialog {
  width: min(560px, 88vw);
}

.upload-dropzone {
  margin: 18px 0;
  padding: 32px;
  border: 2px dashed #d1d5db;
  border-radius: 18px;
  background: #f9fafb;
  cursor: pointer;
  transition: all 0.2s ease;
  text-align: center;
}

.upload-dropzone.active {
  border-color: #2563eb;
  background: #eff6ff;
}

.upload-file strong,
.upload-placeholder strong {
  display: block;
  font-size: 16px;
  color: #111827;
}

.upload-file span,
.upload-placeholder span {
  display: block;
  margin-top: 8px;
  font-size: 13px;
  color: #6b7280;
}

.upload-error {
  margin-bottom: 14px;
  padding: 10px 12px;
  border-radius: 12px;
  background: #fef2f2;
  border: 1px solid #fecaca;
  color: #dc2626;
  font-weight: 700;
  font-size: 13px;
}

.upload-success {
  margin-bottom: 14px;
  padding: 10px 12px;
  border-radius: 12px;
  background: #ecfdf5;
  border: 1px solid #a7f3d0;
  color: #047857;
  font-weight: 700;
  font-size: 13px;
}

/* ===== Approval & Version panels ===== */
.approval-panel,
.approval-readonly-panel,
.version-history-panel {
  margin-top: 18px;
  padding: 18px;
  border-radius: 18px;
  background: #ffffff;
  border: 1px solid #e5e7eb;
}

.approval-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  margin-bottom: 16px;
}

.approval-head h3 {
  margin: 4px 0 0;
  font-size: 18px;
  color: #111827;
}

.approval-status {
  padding: 6px 12px;
  border-radius: 999px;
  background: #f3f4f6;
  color: #374151;
  font-size: 13px;
  font-weight: 700;
}

.approval-status.pending {
  background: #fef3c7;
  color: #92400e;
}

.approval-status.approved {
  background: #d1fae5;
  color: #065f46;
}

.approval-status.rejected,
.approval-status.not_submitted {
  background: #fee2e2;
  color: #991b1b;
}

.approval-form {
  display: grid;
  gap: 14px;
}

.approval-form .full-field {
  margin-top: 0;
}

.approval-hint {
  padding: 10px 12px;
  border-radius: 10px;
  background: #f8fafc;
  color: #475569;
  font-size: 13px;
}

.approval-loading,
.approval-empty,
.version-loading,
.version-empty {
  padding: 14px;
  border-radius: 12px;
  background: #f9fafb;
  color: #6b7280;
  font-size: 13px;
  text-align: center;
}

.approval-records {
  margin-top: 16px;
  display: grid;
  gap: 10px;
}

.approval-records h4 {
  margin: 0 0 6px;
  font-size: 14px;
  color: #111827;
}

.approval-record {
  padding: 14px;
  border-radius: 14px;
  background: #f9fafb;
  border: 1px solid #e5e7eb;
}

.approval-record-top {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 8px;
}

.approval-record-action {
  padding: 5px 10px;
  border-radius: 999px;
  background: #f3f4f6;
  color: #374151;
  font-size: 12px;
  font-weight: 700;
}

.approval-record-action.approve {
  background: #d1fae5;
  color: #065f46;
}

.approval-record-action.reject {
  background: #fee2e2;
  color: #991b1b;
}

.approval-record-action.comment {
  background: #e0f2fe;
  color: #075985;
}

.approval-record-time {
  color: #9ca3af;
  font-size: 12px;
}

.approval-record-meta {
  color: #6b7280;
  font-size: 13px;
  margin-bottom: 6px;
}

.approval-record-comment {
  margin: 0;
  color: #374151;
  font-size: 13px;
  line-height: 1.7;
}

.toggle-btn {
  width: 100%;
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 12px 0;
  background: transparent;
  border: none;
  color: #111827;
  font-weight: 700;
  font-size: 15px;
  cursor: pointer;
}

.toggle-btn span:last-child {
  color: #6b7280;
  font-size: 13px;
}

.version-list {
  display: grid;
  gap: 10px;
}

.version-item {
  padding: 14px;
  border-radius: 14px;
  background: #f9fafb;
  border: 1px solid #e5e7eb;
  cursor: pointer;
  transition: all 0.15s ease;
}

.version-item:hover,
.version-item.active {
  background: #eff6ff;
  border-color: #bfdbfe;
}

.version-item-top {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 8px;
}

.version-item-top strong {
  color: #111827;
  font-size: 15px;
}

.version-status {
  padding: 4px 10px;
  border-radius: 999px;
  background: #e5e7eb;
  color: #374151;
  font-size: 12px;
  font-weight: 700;
}

.version-item-meta {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  color: #6b7280;
  font-size: 12px;
  margin-bottom: 6px;
}

.version-summary {
  margin: 0;
  color: #4b5563;
  font-size: 13px;
  line-height: 1.6;
  overflow: hidden;
  text-overflow: ellipsis;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
}

.version-preview {
  margin-top: 16px;
}

.version-preview-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 10px;
}

.knowledge-checkbox-list {
  display: flex;
  flex-direction: column;
  gap: 8px;
  max-height: 200px;
  overflow-y: auto;
  padding: 10px;
  border: 1px solid #e5e7eb;
  border-radius: 8px;
  background: #f9fafb;
}

.knowledge-checkbox-list.loading {
  opacity: 0.6;
}

.knowledge-checkbox {
  display: flex;
  align-items: flex-start;
  gap: 8px;
  cursor: pointer;
  padding: 4px;
  border-radius: 4px;
  transition: background 0.15s;
}

.knowledge-checkbox:hover {
  background: #f3f4f6;
}

.knowledge-checkbox input[type="checkbox"] {
  margin-top: 2px;
  flex-shrink: 0;
}

.knowledge-checkbox span {
  font-size: 14px;
  color: #374151;
  line-height: 1.4;
}

.score-card-panel {
  margin-top: 24px;
  padding: 20px;
  background: #ffffff;
  border: 1px solid #e5e7eb;
  border-radius: 16px;
}

.score-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 12px;
  margin-top: 16px;
}

.score-card {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 6px;
  padding: 16px;
  background: #f9fafb;
  border-radius: 12px;
}

.score-card.overall {
  grid-column: span 3;
  background: #111827;
  color: #ffffff;
}

.score-card span {
  font-size: 12px;
  color: #6b7280;
}

.score-card.overall span {
  color: #d1d5db;
}

.score-card strong {
  font-size: 28px;
  font-weight: 700;
}

.score-loading,
.score-error,
.optimize-error {
  margin-top: 12px;
  padding: 12px;
  border-radius: 8px;
  background: #f3f4f6;
  color: #374151;
}

.score-error,
.optimize-error {
  background: #fef2f2;
  color: #991b1b;
}

.score-issues,
.score-suggestions,
.optimize-result {
  margin-top: 16px;
}

.score-issues h4,
.score-suggestions h4,
.optimize-result h4 {
  margin-bottom: 10px;
  font-size: 14px;
  color: #111827;
}

.score-issues ul {
  margin: 0;
  padding-left: 18px;
  color: #991b1b;
  font-size: 14px;
  line-height: 1.7;
}

.suggestion-item {
  display: flex;
  align-items: flex-start;
  gap: 8px;
  padding: 10px;
  margin-bottom: 8px;
  background: #f9fafb;
  border-radius: 8px;
}

.suggestion-item label {
  display: flex;
  align-items: flex-start;
  gap: 8px;
  cursor: pointer;
  font-size: 14px;
  color: #374151;
  line-height: 1.5;
}

.suggestion-item input[type="checkbox"] {
  margin-top: 2px;
  flex-shrink: 0;
}

.suggestion-actions {
  display: flex;
  gap: 12px;
  margin-top: 16px;
}

.optimize-result {
  padding: 16px;
  background: #ecfdf5;
  border-radius: 12px;
  color: #065f46;
}

.score-compare {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 10px;
  font-size: 18px;
  font-weight: 700;
}

.generation-progress {
  margin: 18px 0;
  padding: 16px 18px;
  border: 1px solid #dbeafe;
  border-radius: 16px;
  background: #f8fbff;
}

.progress-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 10px;
}

.progress-stage {
  font-weight: 700;
  color: #1e40af;
}

.progress-percent {
  font-size: 14px;
  color: #3b82f6;
  font-weight: 800;
}

.progress-track {
  height: 10px;
  border-radius: 999px;
  background: #dbeafe;
  overflow: hidden;
}

.progress-fill {
  height: 100%;
  border-radius: 999px;
  background: linear-gradient(90deg, #3b82f6, #2563eb);
  transition: width 0.4s ease;
}

.progress-message {
  margin: 10px 0 0;
  font-size: 13px;
  color: #4b5563;
}

/* ===== Schema.org JSON-LD Preview ===== */
.schema-preview {
  margin-top: 18px;
  padding: 18px;
  border: 1px solid #dbeafe;
  border-radius: 18px;
  background: #f8fbff;
}

.schema-head {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  gap: 16px;
  margin-bottom: 14px;
}

.schema-head h3 {
  margin: 4px 0 0;
  font-size: 18px;
  color: #1e40af;
}

.schema-code {
  margin: 0;
  padding: 18px;
  border-radius: 14px;
  background: #0f172a;
  color: #e2e8f0;
  font-family: ui-monospace, SFMono-Regular, Menlo, Monaco, Consolas, monospace;
  font-size: 13px;
  line-height: 1.7;
  overflow-x: auto;
  max-height: 360px;
}

.quality-grid {
  display: grid;
  grid-template-columns: repeat(7, minmax(100px, 1fr));
  gap: 12px;
  margin-top: 18px;
}

@media (max-width: 1200px) {
  .quality-grid {
    grid-template-columns: repeat(4, minmax(100px, 1fr));
  }
}

@media (max-width: 640px) {
  .quality-grid {
    grid-template-columns: repeat(2, minmax(100px, 1fr));
  }
}

</style>
