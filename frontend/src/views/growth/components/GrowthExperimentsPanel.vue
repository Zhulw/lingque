<template>
  <section id="experiments" class="panel experiment-panel">
    <div class="section-heading">
      <div><span class="section-kicker">GROWTH EXPERIMENTS</span><h2>增长实验室</h2></div>
      <div class="heading-actions">
        <span>锁定基线，验证优化是否真正带来增长</span>
        <el-button type="primary" @click="dialogVisible = true">新建实验</el-button>
      </div>
    </div>

    <div v-if="experiments.length" class="experiment-grid" v-loading="loading">
      <article v-for="item in experiments" :key="item.id" class="experiment-card">
        <div class="experiment-top">
          <span :class="['status', item.status]">{{ statusLabel(item.status) }}</span>
          <span>{{ metricLabel(item.targetMetric) }} · {{ item.durationDays }} 天</span>
          <b v-if="item.resultLift != null" :class="Number(item.resultLift) >= 0 ? 'positive' : 'negative'">
            {{ Number(item.resultLift) >= 0 ? '↑' : '↓' }} {{ Math.abs(Number(item.resultLift)).toFixed(1) }}%
          </b>
        </div>
        <h3>{{ item.name }}</h3>
        <p class="hypothesis">{{ item.hypothesis }}</p>
        <div v-if="item.baseline" class="experiment-numbers">
          <div><span>基线</span><b>{{ metricValue(item.targetMetric, item.baseline) }}</b></div>
          <div><span>{{ item.result ? '结果' : '目标' }}</span><b>{{ item.result ? metricValue(item.targetMetric, item.result) : targetValue(item) }}</b></div>
          <div><span>投入</span><b>¥{{ money(item.investmentCost) }}</b></div>
        </div>
        <p v-if="item.resultSummary" class="result-summary">{{ item.resultSummary }}</p>
        <div class="experiment-actions">
          <el-button v-if="item.status === 'draft'" type="primary" size="small" @click="start(item)">锁定基线并启动</el-button>
          <el-button v-if="item.status === 'running'" type="success" size="small" @click="complete(item)">采集结果并完成</el-button>
          <el-button v-if="item.status === 'draft' || item.status === 'running'" link type="danger" @click="cancel(item)">取消</el-button>
          <span v-if="item.startedAt">启动于 {{ formatTime(item.startedAt) }}</span>
        </div>
      </article>
    </div>
    <el-empty v-else-if="!loading" description="创建第一个增长实验，用数据验证内容和渠道策略" :image-size="78">
      <el-button type="primary" @click="dialogVisible = true">新建实验</el-button>
    </el-empty>

    <el-dialog v-model="dialogVisible" title="新建增长实验" width="min(560px, 92vw)" destroy-on-close>
      <el-form label-position="top">
        <el-form-item label="实验名称" required><el-input v-model="form.name" maxlength="160" placeholder="例如：核心产品对比页引用提升实验" /></el-form-item>
        <el-form-item label="实验假设" required><el-input v-model="form.hypothesis" type="textarea" :rows="3" placeholder="如果补充权威数据、案例和 Schema，自有引用率将明显提升" /></el-form-item>
        <div class="form-grid">
          <el-form-item label="目标指标" required>
            <el-select v-model="form.targetMetric" style="width:100%">
              <el-option v-for="option in metricOptions" :key="option.value" :label="option.label" :value="option.value" />
            </el-select>
          </el-form-item>
          <el-form-item label="目标值"><el-input-number v-model="form.targetValue" :min="0" :precision="2" style="width:100%" /></el-form-item>
          <el-form-item label="实验周期"><el-input-number v-model="form.durationDays" :min="7" :max="180" style="width:100%" /></el-form-item>
          <el-form-item label="预计投入（元）"><el-input-number v-model="form.investmentCost" :min="0" :precision="2" style="width:100%" /></el-form-item>
        </div>
      </el-form>
      <template #footer><el-button @click="dialogVisible = false">取消</el-button><el-button type="primary" :loading="saving" @click="create">保存实验</el-button></template>
    </el-dialog>
  </section>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  cancelGrowthExperiment, completeGrowthExperiment, createGrowthExperiment,
  getGrowthExperiments, startGrowthExperiment,
  type GrowthExperiment, type PeriodMetrics
} from '@/api/growth'

const loading = ref(false)
const saving = ref(false)
const dialogVisible = ref(false)
const experiments = ref<GrowthExperiment[]>([])
const metricOptions = [
  { value: 'visibility', label: '平均可见度' }, { value: 'mention_rate', label: '品牌提及率' },
  { value: 'citation_rate', label: '自有引用率' }, { value: 'ai_sessions', label: 'AI 会话' },
  { value: 'conversions', label: 'AI 转化' }, { value: 'revenue', label: '归因收入' }
]
const form = reactive({ name: '', hypothesis: '', targetMetric: 'mention_rate', targetValue: 60, durationDays: 30, investmentCost: 0 })

const statusLabel = (value: string) => ({ draft: '草稿', running: '进行中', completed: '已完成', cancelled: '已取消' } as Record<string, string>)[value] || value
const metricLabel = (value: string) => metricOptions.find(item => item.value === value)?.label || value
const money = (value: number) => Number(value || 0).toLocaleString('zh-CN', { maximumFractionDigits: 2 })
const formatTime = (value: string) => new Date(value).toLocaleDateString('zh-CN')

function metricValue(metric: string, values: PeriodMetrics) {
  const map: Record<string, number> = { visibility: values.visibilityScore, mention_rate: values.mentionRate, citation_rate: values.ownedCitationRate, ai_sessions: values.aiSessions, conversions: values.conversions, revenue: values.revenue }
  const value = Number(map[metric] || 0)
  if (metric === 'revenue') return `¥${money(value)}`
  if (metric === 'mention_rate' || metric === 'citation_rate') return `${value.toFixed(1)}%`
  return value.toFixed(metric === 'visibility' ? 1 : 0)
}
function targetValue(item: GrowthExperiment) {
  if (item.targetValue == null) return '待观察'
  if (item.targetMetric === 'revenue') return `¥${money(item.targetValue)}`
  if (item.targetMetric.includes('rate')) return `${Number(item.targetValue).toFixed(1)}%`
  return Number(item.targetValue).toFixed(item.targetMetric === 'visibility' ? 1 : 0)
}
async function load() { loading.value = true; try { experiments.value = await getGrowthExperiments() } finally { loading.value = false } }
async function create() {
  if (!form.name.trim() || !form.hypothesis.trim()) return ElMessage.warning('请填写实验名称和实验假设')
  saving.value = true
  try {
    await createGrowthExperiment({ ...form, name: form.name.trim(), hypothesis: form.hypothesis.trim() })
    dialogVisible.value = false; form.name = ''; form.hypothesis = ''; ElMessage.success('实验已创建'); await load()
  } finally { saving.value = false }
}
async function start(item: GrowthExperiment) { await startGrowthExperiment(item.id); ElMessage.success('已锁定真实基线，实验开始运行'); await load() }
async function complete(item: GrowthExperiment) {
  await ElMessageBox.confirm('系统将采集当前真实指标并完成实验，完成后不可修改。', '完成实验', { type: 'warning' })
  await completeGrowthExperiment(item.id); ElMessage.success('实验结果已生成'); await load()
}
async function cancel(item: GrowthExperiment) {
  await ElMessageBox.confirm('确定取消这个实验吗？', '取消实验', { type: 'warning' })
  await cancelGrowthExperiment(item.id); ElMessage.success('实验已取消'); await load()
}
onMounted(load)
</script>

<style scoped>
.experiment-panel { scroll-margin-top: 90px; }.heading-actions { display:flex; align-items:center; gap:12px; color:#7a899b; font-size:12px; }.experiment-grid { display:grid; grid-template-columns:repeat(2,minmax(0,1fr)); gap:12px; }.experiment-card { padding:18px; border:1px solid #e6ecee; border-radius:16px; background:linear-gradient(155deg,#fff,#f8fbfb); }.experiment-top { display:flex; align-items:center; gap:8px; color:#7e8b99; font-size:11px; }.experiment-top .status { padding:4px 8px; border-radius:99px; font-weight:800; }.status.draft { color:#64748b; background:#eef1f4; }.status.running { color:#176c84; background:#e6f4f8; }.status.completed { color:#0f7c68; background:#e4f6f1; }.status.cancelled { color:#9b665d; background:#f6ece9; }.experiment-top b { margin-left:auto; }.positive { color:#128572; }.negative { color:#ce6049; }.experiment-card h3 { margin:14px 0 7px; color:#24374a; font-size:16px; }.hypothesis { min-height:42px; margin:0; color:#718093; font-size:12px; line-height:1.65; }.experiment-numbers { display:grid; grid-template-columns:repeat(3,1fr); gap:8px; margin-top:14px; }.experiment-numbers div { padding:10px; border-radius:10px; background:#f0f6f6; }.experiment-numbers span,.experiment-numbers b { display:block; }.experiment-numbers span { color:#8794a2; font-size:9px; }.experiment-numbers b { margin-top:4px; color:#23495a; font-size:15px; }.result-summary { margin:12px 0 0; padding:10px; border-radius:10px; background:#e8f5f1; color:#35665d; font-size:11px; line-height:1.55; }.experiment-actions { display:flex; align-items:center; gap:7px; margin-top:14px; }.experiment-actions > span { margin-left:auto; color:#96a1ad; font-size:10px; }.form-grid { display:grid; grid-template-columns:1fr 1fr; gap:0 14px; }@media(max-width:720px){.experiment-grid,.form-grid{grid-template-columns:1fr}.heading-actions{align-items:flex-end;flex-direction:column}.experiment-numbers{grid-template-columns:1fr 1fr}}
</style>
