<template>
  <div class="quick-start-page">
    <header class="quick-hero">
      <div>
        <span>3-MINUTE GEO LAUNCH</span>
        <h1>输入品牌信息，快速建立 GEO 增长基线</h1>
        <p>一次完成品牌档案、种子问题、网站技术体检，并为首次多平台诊断准备好数据。</p>
      </div>
      <div class="hero-progress"><strong>{{ progress }}</strong><small>%</small><p>{{ statusText }}</p></div>
    </header>

    <div class="wizard-shell">
      <aside class="wizard-steps">
        <button v-for="(item, index) in steps" :key="item.key" :class="{ active: step === index + 1, done: step > index + 1 }" type="button" @click="step = index + 1">
          <i>{{ step > index + 1 ? '✓' : index + 1 }}</i><span><b>{{ item.title }}</b><small>{{ item.desc }}</small></span>
        </button>
      </aside>

      <section class="wizard-card">
        <div v-if="step === 1" class="form-stage">
          <span class="stage-kicker">STEP 01 · BRAND</span><h2>先让 AI 准确认识你的品牌</h2>
          <div class="form-grid">
            <label><span>品牌名称 *</span><input v-model.trim="form.brandName" placeholder="例如：灵雀 GEO" /></label>
            <label><span>官方网站 *</span><input v-model.trim="form.website" placeholder="https://example.com" /></label>
            <label><span>所属行业</span><input v-model.trim="form.industry" placeholder="例如：企业服务 / SaaS" /></label>
            <label><span>公司名称</span><input v-model.trim="form.companyName" placeholder="工商或对外使用名称" /></label>
            <label class="wide"><span>核心产品</span><textarea v-model.trim="form.mainProducts" rows="3" placeholder="用一句话说明产品、服务和目标客户"></textarea></label>
          </div>
        </div>

        <div v-else-if="step === 2" class="form-stage">
          <span class="stage-kicker">STEP 02 · MARKET</span><h2>告诉系统你要赢过谁</h2>
          <label><span>竞争对手（每行一个）</span><textarea v-model="competitorText" rows="7" placeholder="竞品 A&#10;竞品 B&#10;竞品 C"></textarea></label>
          <div class="smart-note"><b>竞争雷达</b><p>首次诊断会比较品牌提及、推荐顺位、引用来源和内容缺口。</p></div>
        </div>

        <div v-else-if="step === 3" class="form-stage">
          <span class="stage-kicker">STEP 03 · PROMPTS</span><h2>录入客户真正会问的问题</h2>
          <label><span>种子问题（每行一个，建议 5—10 个）</span><textarea v-model="keywordText" rows="9" placeholder="这个行业有哪些值得推荐的品牌？&#10;如何选择适合中小企业的解决方案？&#10;哪家服务商交付能力更强？"></textarea></label>
          <div class="prompt-chips"><button v-for="prompt in promptTemplates" :key="prompt" type="button" @click="appendPrompt(prompt)">+ {{ prompt }}</button></div>
        </div>

        <div v-else class="form-stage review-stage">
          <span class="stage-kicker">STEP 04 · LAUNCH</span><h2>准备启动你的 GEO 增长系统</h2>
          <div class="review-grid">
            <div><span>品牌</span><b>{{ form.brandName || '待填写' }}</b><small>{{ form.website || '未填写网站' }}</small></div>
            <div><span>市场</span><b>{{ competitors.length }} 个竞品</b><small>{{ form.industry || '未选择行业' }}</small></div>
            <div><span>问题库</span><b>{{ keywords.length }} 个问题</b><small>将写入关键词与问题库</small></div>
            <div><span>网站体检</span><b>{{ form.website ? '自动执行' : '暂不执行' }}</b><small>检查 AI 抓取与引用基础</small></div>
          </div>
          <div v-if="result" class="launch-result">
            <div class="result-score"><strong>{{ result.auditScore ?? '--' }}</strong><span>网站 GEO 基础分</span></div>
            <div><h3>增长空间已建立</h3><p>品牌档案和问题库已写入。下一步运行首次 AI 诊断，即可得到跨平台可见度基线与行动建议。</p></div>
          </div>
        </div>

        <footer class="wizard-footer">
          <button v-if="step > 1 && !result" class="secondary" type="button" :disabled="saving" @click="step--">上一步</button>
          <span></span>
          <button v-if="step < 4" class="primary" type="button" :disabled="!canContinue" @click="step++">继续</button>
          <button v-else-if="!result" class="primary" type="button" :disabled="saving || !canLaunch" @click="launch">{{ saving ? '正在建立增长空间...' : '一键完成初始化' }}</button>
          <button v-else class="primary" type="button" @click="router.push('/workspace/monitoring/runs')">运行首次 AI 诊断 →</button>
        </footer>
        <p v-if="errorMessage" class="error-message">{{ errorMessage }}</p>
      </section>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { createBrand, getCurrentBrand, updateBrand } from '@/api/brand'
import { createKeyword } from '@/api/keyword'
import { runTechnicalGeoAudit } from '@/api/growth'

const router = useRouter()
const step = ref(1)
const saving = ref(false)
const errorMessage = ref('')
const competitorText = ref('')
const keywordText = ref('')
const result = ref<{ auditScore: number | null } | null>(null)
const form = reactive({ brandName: '', companyName: '', website: '', industry: '', mainProducts: '' })
const steps = [
  { key: 'brand', title: '品牌信息', desc: '名称、网站与产品' },
  { key: 'market', title: '竞争市场', desc: '锁定主要竞争对手' },
  { key: 'prompts', title: '客户问题', desc: '建立真实 Prompt 种子' },
  { key: 'launch', title: '启动增长', desc: '写入数据并完成体检' }
]
const promptTemplates = ['行业品牌推荐', '产品选型比较', '价格与服务对比', '最佳实践案例', '常见问题解决']
const competitors = computed(() => lines(competitorText.value))
const keywords = computed(() => lines(keywordText.value))
const progress = computed(() => result.value ? 100 : Math.round(((step.value - 1) / 4) * 100))
const statusText = computed(() => result.value ? '增长空间已就绪' : `第 ${step.value} 步，共 4 步`)
const canContinue = computed(() => step.value !== 1 || (!!form.brandName && /^https?:\/\//i.test(form.website)))
const canLaunch = computed(() => !!form.brandName && /^https?:\/\//i.test(form.website) && keywords.value.length > 0)

function lines(value: string) { return [...new Set(value.split(/\r?\n|,|，/).map(item => item.trim()).filter(Boolean))].slice(0, 20) }
function appendPrompt(value: string) { if (!keywords.value.includes(value)) keywordText.value = `${keywordText.value}${keywordText.value.trim() ? '\n' : ''}${value}` }

async function launch() {
  if (!canLaunch.value) return
  saving.value = true
  errorMessage.value = ''
  try {
    const payload = { ...form, competitors: competitors.value.join(','), targetCustomers: '', coreAdvantages: '', brandTone: '专业、可信、清晰' }
    try {
      const current = await getCurrentBrand()
      await updateBrand(current.id, payload)
    } catch {
      await createBrand(payload)
    }
    for (const word of keywords.value) {
      try { await createKeyword({ word, category: '智能入驻', status: 'active' }) } catch { /* 重复问题不阻塞初始化 */ }
    }
    let auditScore: number | null = null
    try { auditScore = (await runTechnicalGeoAudit(form.website)).score } catch { /* 网站不可访问时仍保留品牌数据 */ }
    result.value = { auditScore }
  } catch (error) {
    errorMessage.value = error instanceof Error ? error.message : '初始化失败，请检查信息后重试'
  } finally { saving.value = false }
}
</script>

<style scoped>
.quick-start-page{width:min(100%,1320px);margin:0 auto;display:flex;flex-direction:column;gap:18px}.quick-hero{position:relative;overflow:hidden;display:flex;align-items:center;justify-content:space-between;padding:30px 34px;border-radius:24px;color:#fff;background:radial-gradient(circle at 82% 18%,rgba(69,226,195,.35),transparent 28%),linear-gradient(125deg,#10293b,#155c62 64%,#177f75);box-shadow:0 20px 45px rgba(14,65,72,.18)}.quick-hero span,.stage-kicker{color:#64e2cd;font-size:11px;font-weight:900;letter-spacing:.14em}.quick-hero h1{max-width:750px;margin:9px 0;font-size:clamp(27px,3vw,42px);line-height:1.12}.quick-hero p{margin:0;color:rgba(255,255,255,.7)}.hero-progress{text-align:center}.hero-progress strong{font-size:48px}.hero-progress small{font-size:18px}.hero-progress p{font-size:11px}.wizard-shell{display:grid;grid-template-columns:260px 1fr;gap:16px}.wizard-steps,.wizard-card{border:1px solid #e4ebed;border-radius:20px;background:#fff;box-shadow:0 14px 36px rgba(35,67,77,.07)}.wizard-steps{display:flex;flex-direction:column;padding:14px;height:max-content}.wizard-steps button{display:flex;gap:12px;padding:15px;border:0;border-radius:13px;text-align:left;background:transparent;cursor:pointer}.wizard-steps button.active{background:#edf8f5}.wizard-steps i{display:grid;place-items:center;width:29px;height:29px;border-radius:10px;color:#60727c;background:#edf1f2;font-style:normal;font-weight:800}.wizard-steps .active i,.wizard-steps .done i{color:#fff;background:#15927e}.wizard-steps span{display:flex;flex-direction:column}.wizard-steps b{font-size:13px}.wizard-steps small{margin-top:3px;color:#8a969e}.wizard-card{min-height:560px;padding:30px;display:flex;flex-direction:column}.form-stage{flex:1}.form-stage h2{margin:8px 0 25px;font-size:25px}.form-grid{display:grid;grid-template-columns:1fr 1fr;gap:17px}.form-grid .wide{grid-column:1/-1}label{display:flex;flex-direction:column;gap:8px;color:#445965;font-size:12px;font-weight:700}input,textarea{width:100%;box-sizing:border-box;padding:12px 14px;border:1px solid #dfe7e9;border-radius:12px;outline:none;font:inherit;resize:vertical}input:focus,textarea:focus{border-color:#21a991;box-shadow:0 0 0 3px rgba(33,169,145,.1)}.smart-note{margin-top:16px;padding:16px;border-radius:14px;background:#f0f8f6}.smart-note p{margin:5px 0 0;color:#6d7d83}.prompt-chips{display:flex;flex-wrap:wrap;gap:8px;margin-top:14px}.prompt-chips button{padding:7px 11px;border:1px solid #dce8e6;border-radius:99px;color:#167c6d;background:#fff;cursor:pointer}.review-grid{display:grid;grid-template-columns:1fr 1fr;gap:12px}.review-grid>div{display:flex;flex-direction:column;padding:18px;border:1px solid #e6edef;border-radius:14px;background:#fbfcfc}.review-grid span{color:#849098;font-size:11px}.review-grid b{margin:7px 0;font-size:18px}.review-grid small{color:#76858d}.launch-result{display:flex;align-items:center;gap:20px;margin-top:18px;padding:20px;border-radius:16px;color:#fff;background:linear-gradient(125deg,#173b50,#178071)}.result-score{display:flex;flex-direction:column;align-items:center;min-width:120px}.result-score strong{font-size:42px}.launch-result h3{margin:0 0 6px}.launch-result p{margin:0;color:rgba(255,255,255,.72);line-height:1.6}.wizard-footer{display:flex;align-items:center;gap:10px;padding-top:20px;border-top:1px solid #edf1f2}.wizard-footer span{flex:1}.wizard-footer button{min-height:42px;padding:0 18px;border-radius:11px;font-weight:800;cursor:pointer}.wizard-footer .primary{border:0;color:#fff;background:#15927e}.wizard-footer .secondary{border:1px solid #dfe6e8;background:#fff}.wizard-footer button:disabled{opacity:.5;cursor:not-allowed}.error-message{color:#cf4e4e;font-size:12px}@media(max-width:850px){.wizard-shell{grid-template-columns:1fr}.wizard-steps{display:grid;grid-template-columns:1fr 1fr}.form-grid,.review-grid{grid-template-columns:1fr}.form-grid .wide{grid-column:auto}.quick-hero{align-items:flex-start}.hero-progress{display:none}}@media print{.wizard-steps,.wizard-footer{display:none}.wizard-shell{grid-template-columns:1fr}.wizard-card{box-shadow:none}}
</style>
