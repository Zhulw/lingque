<template>
  <div>
    <div class="page-head">
      <div>
        <span>AUTOMATIONS</span>
        <h1>自动发布</h1>
        <p>配置自动化内容发布任务</p>
      </div>
      <div class="page-actions">
        <button class="btn btn-primary" @click="openCreateDialog">
          <svg xmlns="http://www.w3.org/2000/svg" width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
            <path d="M5 12h14"></path><path d="M12 5v14"></path>
          </svg>
          创建自动化
        </button>
      </div>
    </div>

    <section class="panel">
      <div class="panel-head">
        <div>
          <h3>自动化任务列表</h3>
          <p>所有自动化发布任务</p>
        </div>
        <div class="page-actions">
          <select v-model="filterStatus" class="filter-select" @change="loadAutomations">
            <option value="">全部状态</option>
            <option value="active">启用</option>
            <option value="inactive">停用</option>
          </select>
        </div>
      </div>
      <div class="responsive-table">
        <table>
          <thead>
            <tr>
              <th>任务名称</th>
              <th>触发器</th>
              <th>动作</th>
              <th>状态</th>
              <th>运行次数</th>
              <th>成功/失败</th>
              <th>上次运行</th>
              <th>操作</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="auto in automations" :key="auto.id">
              <td><b>{{ auto.name }}</b></td>
              <td>{{ auto.triggerType }}</td>
              <td>{{ auto.actionType }}</td>
              <td><span :class="['badge', auto.status === 'active' ? 'success' : 'neutral']">{{ auto.status === 'active' ? '启用' : '停用' }}</span></td>
              <td>{{ auto.runCount || 0 }}</td>
              <td>
                <span style="color:#29a78f">{{ auto.successCount || 0 }}</span> /
                <span style="color:#dc2626">{{ auto.failCount || 0 }}</span>
              </td>
              <td>{{ formatDate(auto.lastRunAt) }}</td>
              <td class="row-actions">
                <button @click="handleExecute(auto)" title="立即执行">
                  <svg xmlns="http://www.w3.org/2000/svg" width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
                    <path d="M6 3v18"></path><path d="M19 3v18"></path>
                  </svg>
                </button>
                <button v-if="auto.status !== 'active'" @click="handleEnable(auto)" title="启用">
                  <svg xmlns="http://www.w3.org/2000/svg" width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
                    <path d="M20 6 9 17l-5-5"></path>
                  </svg>
                </button>
                <button v-else @click="handleDisable(auto)" title="停用">
                  <svg xmlns="http://www.w3.org/2000/svg" width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
                    <rect width="18" height="18" x="3" y="3" rx="2"></rect>
                  </svg>
                </button>
                <button @click="openEditDialog(auto)" title="编辑">
                  <svg xmlns="http://www.w3.org/2000/svg" width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
                    <path d="M17 3a2.85 2.83 0 1 1 4 4L7.5 20.5 2 22l1.5-5.5Z"></path><path d="m15 5 4 4"></path>
                  </svg>
                </button>
                <button @click="handleDelete(auto)" title="删除">
                  <svg xmlns="http://www.w3.org/2000/svg" width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
                    <path d="M3 6h18"></path><path d="M19 6v14c0 1-1 2-2 2H7c-1 0-2-1-2-2V6"></path><path d="M8 6V4c0-1 1-2 2-2h4c1 0 2 1 2 2v2"></path>
                  </svg>
                </button>
              </td>
            </tr>
          </tbody>
        </table>
      </div>
      <div v-if="loading" class="loading">加载中...</div>
      <div v-if="!loading && automations.length === 0" class="empty">暂无自动化任务</div>
    </section>

    <div v-if="showDialog" class="dialog-overlay" @click.self="showDialog = false">
      <div class="dialog">
        <h3>{{ editingAutomation ? '编辑自动化' : '创建自动化' }}</h3>
        <div class="dialog-field">
          <label>任务名称 *</label>
          <input v-model="form.name" placeholder="请输入任务名称" />
        </div>
        <div class="dialog-field">
          <label>描述</label>
          <input v-model="form.description" placeholder="任务描述" />
        </div>
        <div class="dialog-field">
          <label>触发器类型 *</label>
          <select v-model="form.triggerType" class="filter-select" style="width:100%">
            <option value="schedule">定时触发</option>
            <option value="event">事件触发</option>
            <option value="manual">手动触发</option>
          </select>
        </div>
        <div class="dialog-field">
          <label>触发器配置</label>
          <input v-model="form.triggerConfig" placeholder='如：{"cron":"0 9 * * *"}' />
        </div>
        <div class="dialog-field">
          <label>动作类型 *</label>
          <select v-model="form.actionType" class="filter-select" style="width:100%">
            <option value="publish">发布文章</option>
            <option value="notify">发送通知</option>
            <option value="monitor">执行监测</option>
          </select>
        </div>
        <div class="dialog-field">
          <label>动作配置</label>
          <input v-model="form.actionConfig" placeholder='如：{"articleId":1}' />
        </div>
        <div class="dialog-actions">
          <button class="btn btn-soft" @click="showDialog = false">取消</button>
          <button class="btn btn-primary" @click="handleSave" :disabled="saving">{{ saving ? '保存中...' : '保存' }}</button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { getAutomations, createAutomation, updateAutomation, deleteAutomation, executeAutomation, enableAutomation, disableAutomation, type Automation, type AutomationCreateRequest } from '@/api/automation'

const automations = ref<Automation[]>([])
const loading = ref(true)
const filterStatus = ref('')
const showDialog = ref(false)
const editingAutomation = ref<Automation | null>(null)
const saving = ref(false)

const form = ref<AutomationCreateRequest>({
  name: '', description: '', triggerType: 'schedule', triggerConfig: '', actionType: 'publish', actionConfig: '', status: 'active'
})

onMounted(async () => {
  await loadAutomations()
})

async function loadAutomations() {
  loading.value = true
  try {
    const result = await getAutomations({ pageNo: 1, pageSize: 50, status: filterStatus.value || undefined })
    automations.value = result.records
  } catch {
    automations.value = []
  } finally {
    loading.value = false
  }
}

function openCreateDialog() {
  editingAutomation.value = null
  form.value = { name: '', description: '', triggerType: 'schedule', triggerConfig: '', actionType: 'publish', actionConfig: '', status: 'active' }
  showDialog.value = true
}

function openEditDialog(auto: Automation) {
  editingAutomation.value = auto
  form.value = {
    name: auto.name, description: auto.description,
    triggerType: auto.triggerType, triggerConfig: auto.triggerConfig,
    actionType: auto.actionType, actionConfig: auto.actionConfig, status: auto.status
  }
  showDialog.value = true
}

async function handleSave() {
  if (!form.value.name) return
  saving.value = true
  try {
    if (editingAutomation.value) {
      await updateAutomation(editingAutomation.value.id, form.value)
    } else {
      await createAutomation(form.value)
    }
    showDialog.value = false
    await loadAutomations()
  } catch (error: unknown) {
    const err = error as Error
    console.error('保存失败:', err.message)
  } finally {
    saving.value = false
  }
}

async function handleExecute(auto: Automation) {
  try {
    await executeAutomation(auto.id)
    alert('任务已触发执行')
    await loadAutomations()
  } catch (error: unknown) {
    const err = error as Error
    console.error('执行失败:', err.message)
  }
}

async function handleEnable(auto: Automation) {
  try {
    await enableAutomation(auto.id)
    await loadAutomations()
  } catch (error: unknown) {
    const err = error as Error
    console.error('启用失败:', err.message)
  }
}

async function handleDisable(auto: Automation) {
  try {
    await disableAutomation(auto.id)
    await loadAutomations()
  } catch (error: unknown) {
    const err = error as Error
    console.error('停用失败:', err.message)
  }
}

async function handleDelete(auto: Automation) {
  if (confirm(`确定要删除自动化任务「${auto.name}」吗？`)) {
    try {
      await deleteAutomation(auto.id)
      await loadAutomations()
    } catch (error: unknown) {
      const err = error as Error
      console.error('删除失败:', err.message)
    }
  }
}

function formatDate(date: string) {
  if (!date) return '-'
  return date.replace('T', ' ').slice(0, 16)
}
</script>

<style scoped>
.filter-select { border: 1px solid #e7ebe7; border-radius: 8px; padding: 8px 12px; font-size: 13px; background: #fff; }
.loading, .empty { padding: 24px; text-align: center; color: #6d7f7b; }
.dialog-overlay { position: fixed; top: 0; left: 0; right: 0; bottom: 0; background: rgba(7, 59, 54, 0.2); display: flex; align-items: center; justify-content: center; z-index: 1000; }
.dialog { background: #fff; border-radius: 16px; padding: 24px; width: 480px; max-width: 90vw; max-height: 85vh; overflow-y: auto; }
.dialog h3 { margin: 0 0 16px; font-size: 18px; }
.dialog-field { margin-bottom: 14px; }
.dialog-field label { display: block; font-size: 13px; font-weight: 600; margin-bottom: 6px; color: #073b36; }
.dialog-field input, .dialog-field select { width: 100%; border: 1px solid #e7ebe7; border-radius: 10px; padding: 10px 12px; font-size: 14px; outline: none; font-family: inherit; }
.dialog-field input:focus, .dialog-field select:focus { border-color: #29a78f; }
.dialog-actions { display: flex; gap: 12px; justify-content: flex-end; }
</style>
