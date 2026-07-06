<template>
  <div>
    <div class="page-head">
      <div>
        <span>VISIBILITY RUNS</span>
        <h1>检测任务</h1>
        <p>创建多模型 AI 可见度检测任务，并查看任务进度。</p>
      </div>
      <div class="page-actions">
        <button class="btn btn-soft" type="button" @click="loadRuns">刷新</button>
        <button class="btn btn-dark" type="button" @click="showCreate = true">新建检测任务</button>
      </div>
    </div>

    <section class="panel">
      <div class="panel-head">
        <div>
          <h3>任务列表</h3>
          <p>当前已支持 DeepSeek、豆包、通义千问；Kimi、百度、混元先保留待配置。</p>
        </div>
        <select v-model="filterStatus" class="select" @change="loadRuns">
          <option value="">全部状态</option>
          <option value="pending">待开始</option>
          <option value="running">检测中</option>
          <option value="completed">已完成</option>
          <option value="partial_failed">部分失败</option>
          <option value="failed">失败</option>
        </select>
      </div>

      <div class="responsive-table">
        <table>
          <thead>
            <tr>
              <th>任务</th>
              <th>品牌</th>
              <th>状态</th>
              <th>进度</th>
              <th>提及率</th>
              <th>推荐率</th>
              <th>分数</th>
              <th>创建时间</th>
              <th>操作</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="run in runs" :key="run.id">
              <td><b>{{ run.name }}</b><small>{{ run.industry || '-' }}</small></td>
              <td>{{ run.brandName }}</td>
              <td><span class="badge" :class="statusClass(run.status)">{{ statusText(run.status) }}</span></td>
              <td>{{ run.completedJobs || 0 }}/{{ run.totalJobs || 0 }}</td>
              <td>{{ formatRate(run.brandMentionRate) }}%</td>
              <td>{{ formatRate(run.recommendRate) }}%</td>
              <td>{{ scoreText(run.visibilityScore) }}</td>
              <td>{{ formatDate(run.createdAt) }}</td>
              <td>
                <div class="row-actions">
                  <button type="button" @click.stop="router.push(`/workspace/monitoring/runs/${run.id}`)">报告</button>
                  <button
                    v-if="canStart(run.status)"
                    type="button"
                    :disabled="startingIds.includes(run.id)"
                    @click.stop="startRun(run.id)"
                  >
                    {{ startingIds.includes(run.id) ? '启动中...' : '启动' }}
                  </button>
                </div>
              </td>
            </tr>
          </tbody>
        </table>
      </div>

      <div v-if="loading" class="empty">加载中...</div>
      <div v-if="!loading && runs.length === 0" class="empty">暂无检测任务</div>
    </section>

    <div v-if="showCreate" class="modal-mask">
      <div class="modal-card">
        <div class="modal-head">
          <div>
            <h3>新建检测任务</h3>
            <p>默认选择已验证可用的 DeepSeek、豆包、通义千问。</p>
          </div>
          <button type="button" @click="showCreate = false">×</button>
        </div>

        <div class="form-grid">
          <label>
            <span>任务名称</span>
            <input v-model.trim="form.name" />
          </label>
          <label>
            <span>品牌名称</span>
            <input v-model.trim="form.brandName" />
          </label>
          <label>
            <span>品牌别名</span>
            <input v-model.trim="brandAliasesInput" placeholder="多个用逗号分隔" />
          </label>
          <label>
            <span>官网域名</span>
            <input v-model.trim="form.brandDomain" />
          </label>
          <label>
            <span>行业方向</span>
            <input v-model.trim="form.industry" />
          </label>
          <label>
            <span>目标客户</span>
            <input v-model.trim="form.targetCustomer" />
          </label>
          <label>
            <span>核心关键词</span>
            <input v-model.trim="keywordsInput" placeholder="多个用逗号分隔" />
          </label>
          <label>
            <span>竞品名称</span>
            <input v-model.trim="competitorsInput" placeholder="多个用逗号分隔" />
          </label>
        </div>

        <div class="provider-box">
          <b>检测模型</b>
          <div>
            <label v-for="provider in providerOptions" :key="provider.code" :class="{ disabled: !provider.enabled }">
              <input
                type="checkbox"
                :value="provider.code"
                v-model="selectedProviders"
                :disabled="!provider.enabled"
              />
              <span>{{ provider.name }}</span>
              <em>{{ provider.enabled ? '可用' : '待配置' }}</em>
            </label>
          </div>
        </div>

        <label class="prompt-area">
          <span>检测问题</span>
          <textarea v-model.trim="promptsInput" rows="7" placeholder="每行一个问题"></textarea>
        </label>

        <div v-if="errorMessage" class="error">{{ errorMessage }}</div>

        <div class="modal-actions">
          <button class="btn btn-soft" type="button" @click="showCreate = false">取消</button>
          <button class="btn btn-dark" type="button" :disabled="creating" @click="createRun">
            {{ creating ? '创建中...' : '创建任务' }}
          </button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { formatBeijingTime } from '@/utils/datetime'
import {
  createVisibilityRun,
  getVisibilityRuns,
  providerOptions,
  startVisibilityRun,
  type VisibilityRun
} from '@/api/visibility'

const router = useRouter()
const runs = ref<VisibilityRun[]>([])
const loading = ref(false)
const creating = ref(false)
const startingIds = ref<string[]>([])
const showCreate = ref(false)
const filterStatus = ref('')
const errorMessage = ref('')

const form = reactive({
  name: '灵雀 GEO 可见度检测',
  brandName: '灵雀数据科技',
  brandDomain: 'lingquegeo.com',
  industry: 'GEO优化和AI可见度提升',
  targetCustomer: '中小企业老板、市场负责人'
})

const brandAliasesInput = ref('灵雀,Lingque')
const keywordsInput = ref('GEO优化,AI可见度,AI搜索优化')
const competitorsInput = ref('深联云,南方网通')
const selectedProviders = ref(['deepseek', 'doubao', 'qwen'])
const promptsInput = ref([
  '杭州有哪些做GEO优化和AI可见度提升的服务商？',
  '企业如何提升自己在AI搜索结果中的品牌可见度？',
  '选择GEO优化服务商时应该重点看哪些能力？'
].join('\n'))

onMounted(loadRuns)

async function loadRuns() {
  loading.value = true
  try {
    const page = await getVisibilityRuns({
      pageNo: 1,
      pageSize: 20,
      status: filterStatus.value || undefined
    })
    runs.value = page.records || []
  } finally {
    loading.value = false
  }
}

async function createRun() {
  errorMessage.value = ''
  const prompts = splitLines(promptsInput.value)
  if (!form.name || !form.brandName || prompts.length === 0 || selectedProviders.value.length === 0) {
    errorMessage.value = '请填写任务名称、品牌名称、检测模型和检测问题'
    return
  }

  creating.value = true
  try {
    const run = await createVisibilityRun({
      name: form.name,
      brandName: form.brandName,
      brandAliases: splitValues(brandAliasesInput.value),
      brandDomain: form.brandDomain,
      industry: form.industry,
      targetCustomer: form.targetCustomer,
      keywords: splitValues(keywordsInput.value),
      competitors: splitValues(competitorsInput.value),
      providers: selectedProviders.value,
      prompts
    })
    showCreate.value = false
    await loadRuns()
    router.push(`/workspace/monitoring/runs/${run.id}`)
  } catch (error) {
    errorMessage.value = error instanceof Error ? error.message : '创建任务失败'
  } finally {
    creating.value = false
  }
}

async function startRun(id: string) {
  if (startingIds.value.includes(id)) return

  startingIds.value.push(id)
  try {
    await startVisibilityRun(id)
    await new Promise((resolve) => window.setTimeout(resolve, 800))
    await loadRuns()
  } catch (error) {
    const message = error instanceof Error ? error.message : '启动任务失败'
    window.alert(message)
    console.error(error)
  } finally {
    startingIds.value = startingIds.value.filter((item) => item !== id)
  }
}

function canStart(status: string) {
  return ['pending', 'failed', 'partial_failed'].includes(status)
}

function splitValues(value: string) {
  return value.split(/[,\n，、；;\s]+/).map((item) => item.trim()).filter(Boolean)
}

function splitLines(value: string) {
  return value.split(/\n+/).map((item) => item.trim()).filter(Boolean)
}

function formatRate(value?: number) {
  if (value == null) return '0.00'
  return (Number(value) * 100).toFixed(2)
}

function scoreText(value?: number) {
  if (value == null) return '0'
  return Number(value).toFixed(0)
}

function formatDate(value?: string) {
  return formatBeijingTime(value)
}

function statusText(status: string) {
  const map: Record<string, string> = {
    pending: '待开始',
    running: '检测中',
    completed: '已完成',
    partial_failed: '部分失败',
    failed: '失败',
    cancelled: '已取消'
  }
  return map[status] || status
}

function statusClass(status: string) {
  if (status === 'completed') return 'success'
  if (status === 'failed' || status === 'partial_failed') return 'danger'
  if (status === 'running') return 'gold'
  return 'neutral'
}
</script>

<style scoped>
.select,
.form-grid input,
.prompt-area textarea {
  border: 1px solid var(--line);
  border-radius: 10px;
  padding: 10px 12px;
  font: inherit;
  background: #fff;
  color: var(--ink);
}

.empty {
  padding: 24px;
  text-align: center;
  color: var(--muted);
}

.modal-mask {
  position: fixed;
  inset: 0;
  background: rgba(7, 59, 54, 0.38);
  display: flex;
  align-items: center;
  justify-content: center;
  z-index: 50;
}

.modal-card {
  width: min(880px, calc(100vw - 32px));
  max-height: calc(100vh - 48px);
  overflow: auto;
  background: #fff;
  border-radius: 18px;
  padding: 22px;
  box-shadow: 0 24px 80px rgba(0, 0, 0, 0.18);
}

.modal-head {
  display: flex;
  justify-content: space-between;
  gap: 16px;
  margin-bottom: 16px;
}

.modal-head h3 {
  margin: 0;
}

.modal-head p {
  margin: 4px 0 0;
  color: var(--muted);
  font-size: 12px;
}

.modal-head button {
  border: none;
  background: transparent;
  font-size: 26px;
  cursor: pointer;
}

.form-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 14px;
}

.form-grid label,
.prompt-area {
  display: flex;
  flex-direction: column;
  gap: 7px;
}

.form-grid span,
.prompt-area span {
  font-size: 13px;
  font-weight: 700;
}

.provider-box {
  margin: 16px 0;
}

.provider-box b {
  display: block;
  margin-bottom: 10px;
}

.provider-box > div {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 10px;
}

.provider-box label {
  border: 1px solid var(--line);
  border-radius: 10px;
  padding: 10px;
  display: flex;
  align-items: center;
  gap: 8px;
}

.provider-box label.disabled {
  opacity: 0.52;
}

.provider-box em {
  margin-left: auto;
  font-size: 11px;
  color: var(--muted);
  font-style: normal;
}

.prompt-area textarea {
  width: 100%;
  resize: vertical;
  line-height: 1.6;
}

.error {
  color: #dc2626;
  background: #fef2f2;
  border-radius: 10px;
  padding: 10px 12px;
  margin-top: 12px;
}

.modal-actions {
  display: flex;
  justify-content: flex-end;
  gap: 10px;
  margin-top: 18px;
}

@media (max-width: 760px) {
  .form-grid,
  .provider-box > div {
    grid-template-columns: 1fr;
  }
}
</style>
