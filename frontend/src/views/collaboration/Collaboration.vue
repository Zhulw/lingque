<template>
  <div class="collab-page" v-loading="loading">
    <div class="page-header">
      <div class="header-glow"></div>
      <div class="page-title-area">
        <div class="page-title-icon">🤝</div>
        <div>
          <h1>团队协作</h1>
          <p>任务分配与进度跟踪，评论中 @ 成员自动站内通知，让协作更高效</p>
        </div>
      </div>
      <div class="header-actions">
        <el-button type="primary" @click="openCreateTask">
          <span>＋</span> 新建任务
        </el-button>
      </div>
    </div>

    <el-alert v-if="errorMessage" type="error" :title="errorMessage" show-icon :closable="false" class="page-alert" />

    <template v-if="overview">
      <section class="stat-grid">
        <article class="stat-card"><strong>{{ overview.openTasks }}</strong><span>待处理任务</span></article>
        <article class="stat-card accent"><strong>{{ overview.inProgressTasks }}</strong><span>进行中</span></article>
        <article class="stat-card done"><strong>{{ overview.doneTasks }}</strong><span>已完成</span></article>
        <article class="stat-card mine"><strong>{{ overview.myOpenTasks }}</strong><span>分配给我的</span></article>
        <article class="stat-card"><strong>{{ overview.totalComments }}</strong><span>协作评论</span></article>
      </section>

      <div class="collab-layout">
        <section class="panel task-panel">
          <div class="section-head">
            <div>
              <h2>任务看板</h2>
              <p>跟踪团队成员的优化任务进度</p>
            </div>
            <el-select v-model="taskStatusFilter" size="small" style="width: 120px" @change="loadTasks">
              <el-option label="全部状态" value="" />
              <el-option label="待处理" value="OPEN" />
              <el-option label="进行中" value="IN_PROGRESS" />
              <el-option label="已完成" value="DONE" />
              <el-option label="已取消" value="CANCELLED" />
            </el-select>
          </div>

          <div v-if="tasks.length" class="task-list">
            <article v-for="task in tasks" :key="task.id" class="task-item">
              <div class="task-left">
                <span :class="['task-status', task.status.toLowerCase()]">{{ statusLabel(task.status) }}</span>
                <div>
                  <h3>
                    {{ task.title }}
                    <span v-if="isOverdue(task)" class="overdue-tag">逾期</span>
                  </h3>
                  <p v-if="task.description">{{ task.description }}</p>
                  <div class="task-meta">
                    <span class="task-priority" :class="(task.priority || 'MEDIUM').toLowerCase()">
                      {{ priorityLabel(task.priority) }}
                    </span>
                    <span>负责人：<b>{{ task.assigneeName || '未分配' }}</b></span>
                    <span>创建人：{{ task.assignerName }}</span>
                    <span v-if="task.dueAt">截止：{{ task.dueAt }}</span>
                  </div>
                </div>
              </div>
              <div class="task-actions">
                <el-dropdown v-if="task.status !== 'DONE' && task.status !== 'CANCELLED'" @command="(cmd: string) => changeStatus(task, cmd)">
                  <el-button size="small" type="primary" plain>更新状态</el-button>
                  <template #dropdown>
                    <el-dropdown-menu>
                      <el-dropdown-item v-if="task.status === 'OPEN'" command="IN_PROGRESS">开始处理</el-dropdown-item>
                      <el-dropdown-item command="DONE">标记完成</el-dropdown-item>
                      <el-dropdown-item command="CANCELLED">取消任务</el-dropdown-item>
                    </el-dropdown-menu>
                  </template>
                </el-dropdown>
                <span v-else class="done-mark">{{ task.status === 'DONE' ? '✓ 已完成' : '已取消' }}</span>
              </div>
            </article>
          </div>
          <el-empty v-else description="暂无任务，点击「新建任务」分配工作" :image-size="70" />
        </section>

        <section class="panel comment-panel">
          <div class="section-head">
            <div>
              <h2>协作评论</h2>
              <p>对文章 / 报告 / 任务发表意见，@ 成员即时通知</p>
            </div>
          </div>

          <div class="comment-form">
            <div class="form-row">
              <el-select v-model="commentTargetType" size="small" style="width: 130px">
                <el-option label="文章" value="ARTICLE" />
                <el-option label="报告" value="REPORT" />
                <el-option label="任务" value="TASK" />
              </el-select>
              <el-input v-model="commentTargetId" size="small" placeholder="对象 ID" style="width: 110px" />
              <el-select
                v-model="mentionIds"
                multiple
                filterable
                collapse-tags
                collapse-tags-tooltip
                size="small"
                placeholder="@ 成员"
                style="flex: 1"
              >
                <el-option
                  v-for="m in members"
                  :key="m.id"
                  :label="m.realName || m.username"
                  :value="m.id"
                />
              </el-select>
            </div>
            <div class="form-row">
              <el-input
                v-model="commentContent"
                type="textarea"
                :rows="2"
                placeholder="输入评论内容，例如：@张三 请补充这部分的数据来源"
              />
              <el-button type="primary" :loading="commenting" @click="submitComment">发表评论</el-button>
            </div>
            <p class="mention-hint">提示：也可直接在内容中输入「@成员姓名」触发通知</p>
          </div>

          <div v-if="recentComments.length" class="comment-list">
            <div v-for="c in recentComments" :key="c.id" class="comment-item">
              <div class="comment-head">
                <b>{{ c.userName }}</b>
                <span>{{ targetLabel(c.targetType) }} #{{ c.targetId }}</span>
                <time>{{ c.createdAt }}</time>
              </div>
              <p>{{ c.content }}</p>
              <div v-if="c.mentionNames.length" class="mention-tags">
                <span v-for="name in c.mentionNames" :key="name">@{{ name }}</span>
              </div>
            </div>
          </div>
          <el-empty v-else description="暂无评论，发起第一条协作讨论吧" :image-size="70" />
        </section>
      </div>
    </template>

    <!-- 新建任务对话框 -->
    <el-dialog v-model="createDialogVisible" title="新建协作任务" width="520px">
      <div class="dialog-form">
        <div class="form-item">
          <label>任务标题 *</label>
          <el-input v-model="taskForm.title" placeholder="例如：补齐品牌主张的权威来源页面" />
        </div>
        <div class="form-item">
          <label>任务描述</label>
          <el-input v-model="taskForm.description" type="textarea" :rows="3" placeholder="说明目标与验收标准" />
        </div>
        <div class="form-item">
          <label>负责人</label>
          <el-select v-model="taskForm.assigneeId" filterable placeholder="选择成员" style="width: 100%">
            <el-option v-for="m in members" :key="m.id" :label="m.realName || m.username" :value="m.id" />
          </el-select>
        </div>
        <div class="form-item">
          <label>截止日期</label>
          <el-date-picker
            v-model="taskForm.dueAt"
            type="datetime"
            placeholder="选择截止时间"
            value-format="YYYY-MM-DD HH:mm"
            style="width: 100%"
          />
        </div>
        <div class="form-item">
          <label>优先级</label>
          <el-select v-model="taskForm.priority" style="width: 100%">
            <el-option label="高" value="HIGH" />
            <el-option label="中" value="MEDIUM" />
            <el-option label="低" value="LOW" />
          </el-select>
        </div>
      </div>
      <template #footer>
        <el-button @click="createDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="creating" @click="submitTask">创建并通知</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import {
  getCollaborationOverview,
  getCollaborationMembers,
  getCollaborationTasks,
  createCollaborationTask,
  updateCollaborationTaskStatus,
  createCollaborationComment,
  type CollaborationOverview,
  type CollaborationMember,
  type CollaborationTask
} from '@/api/collaboration'

const loading = ref(false)
const errorMessage = ref('')
const overview = ref<CollaborationOverview | null>(null)
const members = ref<CollaborationMember[]>([])
const tasks = ref<CollaborationTask[]>([])
const taskStatusFilter = ref('')

// 请求序号：快速切换状态筛选时仅采纳最新一次请求结果
let taskSeq = 0

// 评论表单
const commentTargetType = ref('ARTICLE')
const commentTargetId = ref('')
const commentContent = ref('')
const mentionIds = ref<number[]>([])
const commenting = ref(false)
const recentComments = ref<NonNullable<CollaborationOverview['recentComments']>>([])

// 新建任务
const createDialogVisible = ref(false)
const creating = ref(false)
const taskForm = ref({
  title: '',
  description: '',
  assigneeId: undefined as number | undefined,
  dueAt: '',
  priority: 'MEDIUM' as 'HIGH' | 'MEDIUM' | 'LOW'
})

const statusLabel = (s: string) =>
  ({ OPEN: '待处理', IN_PROGRESS: '进行中', DONE: '已完成', CANCELLED: '已取消' })[s] || s
const targetLabel = (t: string) => ({ ARTICLE: '文章', REPORT: '报告', TASK: '任务' })[t] || t
const priorityLabel = (p: string) => ({ HIGH: '高', MEDIUM: '中', LOW: '低' })[p] || p

/** 任务是否逾期：有截止时间、未完成、且截止时间已过 */
function isOverdue(task: CollaborationTask) {
  if (!task.dueAt) return false
  if (task.status === 'DONE' || task.status === 'CANCELLED') return false
  return new Date(task.dueAt.replace(' ', 'T')).getTime() < Date.now()
}

async function load() {
  loading.value = true
  errorMessage.value = ''
  try {
    overview.value = await getCollaborationOverview()
    recentComments.value = overview.value.recentComments
    await Promise.all([loadMembers(), loadTasks()])
  } catch (e: any) {
    errorMessage.value = e?.message || '协作数据加载失败'
  } finally {
    loading.value = false
  }
}

async function loadMembers() {
  try {
    members.value = await getCollaborationMembers()
  } catch { /* 成员加载失败不阻塞页面 */ }
}

async function loadTasks() {
  const seq = ++taskSeq
  try {
    const result = await getCollaborationTasks(taskStatusFilter.value || undefined)
    if (seq === taskSeq) {
      tasks.value = result
    }
  } catch (e: any) {
    if (seq === taskSeq) {
      ElMessage.error(e?.message || '任务列表加载失败')
      tasks.value = []
    }
  }
}

function openCreateTask() {
  taskForm.value = { title: '', description: '', assigneeId: undefined, dueAt: '', priority: 'MEDIUM' }
  createDialogVisible.value = true
}

async function submitTask() {
  if (!taskForm.value.title.trim()) {
    ElMessage.warning('请填写任务标题')
    return
  }
  creating.value = true
  try {
    await createCollaborationTask({
      title: taskForm.value.title.trim(),
      description: taskForm.value.description || undefined,
      assigneeId: taskForm.value.assigneeId,
      dueAt: taskForm.value.dueAt || undefined,
      priority: taskForm.value.priority
    })
    ElMessage.success('任务已创建并通知负责人')
    createDialogVisible.value = false
    await Promise.all([load(), loadTasks()])
  } catch (e: any) {
    ElMessage.error(e?.message || '创建失败')
  } finally {
    creating.value = false
  }
}

async function changeStatus(task: CollaborationTask, status: string) {
  try {
    await updateCollaborationTaskStatus(task.id, status)
    ElMessage.success('任务状态已更新')
    await loadTasks()
  } catch (e: any) {
    ElMessage.error(e?.message || '更新失败')
  }
}

async function submitComment() {
  const targetId = Number(commentTargetId.value)
  if (!targetId) {
    ElMessage.warning('请填写评论对象 ID')
    return
  }
  const mentionText = mentionIds.value
    .map((id) => {
      const m = members.value.find((item) => item.id === id)
      return m ? `@${m.realName || m.username}` : ''
    })
    .filter(Boolean)
    .join(' ')
  const content = (mentionText ? mentionText + ' ' : '') + commentContent.value
  if (!content.trim()) {
    ElMessage.warning('请输入评论内容')
    return
  }
  commenting.value = true
  try {
    await createCollaborationComment({
      targetType: commentTargetType.value,
      targetId,
      content: content.trim()
    })
    ElMessage.success('评论已发布')
    commentContent.value = ''
    mentionIds.value = []
    const o = await getCollaborationOverview()
    overview.value = o
    recentComments.value = o.recentComments
  } catch (e: any) {
    ElMessage.error(e?.message || '评论失败')
  } finally {
    commenting.value = false
  }
}

onMounted(load)
</script>

<style scoped>
.collab-page { max-width: 1480px; margin: 0 auto; padding: 8px 4px 56px; color: var(--lq-text-primary, #17233c); }
.page-header { display: flex; justify-content: space-between; align-items: center; gap: 24px; padding: 26px 30px; border-radius: 24px; color: #fff; background: radial-gradient(circle at 75% 15%, rgba(87, 200, 255, .24), transparent 34%), linear-gradient(125deg, #102a43, #143f66 55%, #176b87); box-shadow: 0 18px 45px rgba(17, 53, 82, .18); }
.page-title-area { display: flex; align-items: center; gap: 18px; }
.page-title-icon { display: grid; place-items: center; width: 56px; height: 56px; border-radius: 16px; background: rgba(255, 255, 255, .14); font-size: 26px; }
.page-header h1 { margin: 0; font-size: 24px; }
.page-header p { margin: 6px 0 0; color: rgba(255, 255, 255, .75); font-size: 14px; }
.page-alert { margin: 18px 0 0; }

.stat-grid { display: grid; grid-template-columns: repeat(5, 1fr); gap: 14px; margin-top: 18px; }
.stat-card { padding: 18px; border-radius: 18px; background: #fff; border: 1px solid rgba(27, 64, 92, .09); box-shadow: 0 8px 26px rgba(28, 55, 77, .06); }
.stat-card strong { display: block; font-size: 30px; color: #176b87; }
.stat-card.accent strong { color: #b7791f; }
.stat-card.done strong { color: #0b806c; }
.stat-card.mine strong { color: #2b6cb0; }
.stat-card span { color: #718096; font-size: 12px; }

.collab-layout { display: grid; grid-template-columns: 1.4fr 1fr; gap: 18px; margin-top: 18px; }
.panel { padding: 24px; border-radius: 20px; background: rgba(255, 255, 255, .96); border: 1px solid rgba(27, 64, 92, .09); box-shadow: 0 10px 34px rgba(28, 55, 77, .07); }
.section-head { display: flex; justify-content: space-between; align-items: flex-start; margin-bottom: 18px; gap: 12px; }
.section-head h2 { margin: 0; font-size: 18px; }
.section-head p { margin: 5px 0 0; color: #8492a6; font-size: 12px; }

.task-list { display: grid; gap: 12px; }
.task-item { display: flex; justify-content: space-between; align-items: flex-start; gap: 12px; padding: 16px; border: 1px solid rgba(27, 64, 92, .08); border-radius: 14px; background: #fbfdfe; }
.task-left { display: flex; gap: 12px; min-width: 0; }
.task-status { flex-shrink: 0; padding: 3px 9px; border-radius: 99px; font-size: 11px; font-weight: 700; align-self: flex-start; }
.task-status.open { background: #fff3d6; color: #b7791f; }
.task-status.in_progress { background: #e3effc; color: #2b6cb0; }
.task-status.done { background: #e7f7f3; color: #0b806c; }
.task-status.cancelled { background: #eef0f3; color: #718096; }
.task-item h3 { margin: 0 0 6px; font-size: 15px; }
.overdue-tag { margin-left: 8px; padding: 2px 8px; border-radius: 99px; background: #fdeaea; color: #dc2626; font-size: 11px; font-weight: 700; }
.task-item p { margin: 0 0 8px; color: #637083; font-size: 13px; line-height: 1.6; }
.task-meta { display: flex; flex-wrap: wrap; gap: 12px; color: #8492a6; font-size: 12px; }
.task-meta b { color: #176b87; }
.task-priority { padding: 2px 8px; border-radius: 99px; font-size: 11px; font-weight: 700; }
.task-priority.high { background: #fdeaea; color: #dc2626; }
.task-priority.medium { background: #fff3d6; color: #b7791f; }
.task-priority.low { background: #eef0f3; color: #718096; }
.done-mark { color: #0b806c; font-size: 13px; font-weight: 700; }

.comment-form { padding: 14px; border-radius: 14px; background: #f6f8fa; margin-bottom: 16px; }
.form-row { display: flex; gap: 10px; margin-bottom: 10px; }
.form-row:last-of-type { margin-bottom: 0; }
.mention-hint { margin: 10px 0 0; color: #9aa6b2; font-size: 11px; }

.comment-list { display: grid; gap: 12px; }
.comment-item { padding: 13px 15px; border-radius: 12px; background: #fbfdfe; border: 1px solid rgba(27, 64, 92, .07); }
.comment-head { display: flex; align-items: center; gap: 10px; margin-bottom: 6px; }
.comment-head b { font-size: 13px; }
.comment-head span { padding: 2px 7px; border-radius: 99px; background: #eef0f3; color: #52606f; font-size: 11px; }
.comment-head time { margin-left: auto; color: #9aa6b2; font-size: 11px; }
.comment-item p { margin: 0; color: #4a5a6b; font-size: 13px; line-height: 1.7; }
.mention-tags { margin-top: 8px; display: flex; gap: 6px; flex-wrap: wrap; }
.mention-tags span { padding: 2px 8px; border-radius: 99px; background: #e3effc; color: #2b6cb0; font-size: 11px; }

.dialog-form .form-item { margin-bottom: 14px; }
.form-item label { display: block; margin-bottom: 6px; font-size: 12px; color: #718096; }

@media (max-width: 1100px) {
  .collab-layout { grid-template-columns: 1fr; }
  .stat-grid { grid-template-columns: repeat(2, 1fr); }
}
</style>
