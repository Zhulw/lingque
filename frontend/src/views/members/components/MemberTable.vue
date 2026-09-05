<template>
  <section class="panel">
    <div class="panel-head">
      <div>
        <h3>成员列表</h3>
        <p>所有团队成员</p>
      </div>
      <div class="page-actions">
        <input
          :value="keyword"
          placeholder="搜索成员..."
          class="search-input"
          @input="updateKeyword"
          @keyup.enter="$emit('search')"
        />
      </div>
    </div>
    <div class="responsive-table">
      <table>
        <thead>
          <tr>
            <th>用户名</th>
            <th>姓名</th>
            <th>邮箱</th>
            <th>手机</th>
            <th>角色</th>
            <th>状态</th>
            <th>最后登录</th>
            <th>操作</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="user in users" :key="user.id">
            <td><b>{{ user.username }}</b></td>
            <td>{{ user.realName || '-' }}</td>
            <td>{{ user.email || '-' }}</td>
            <td>{{ user.phone || '-' }}</td>
            <td><span class="badge neutral">{{ getRoleLabel(user.role) }}</span></td>
            <td><span :class="['badge', user.status?.toLowerCase() === 'active' ? 'success' : 'neutral']">{{ user.status?.toLowerCase() === 'active' ? '正常' : '停用' }}</span></td>
            <td>{{ formatDate(user.lastLoginAt) }}</td>
            <td class="row-actions">
              <button @click="$emit('edit', user)" title="编辑">
                <svg xmlns="http://www.w3.org/2000/svg" width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
                  <path d="M17 3a2.85 2.83 0 1 1 4 4L7.5 20.5 2 22l1.5-5.5Z"></path><path d="m15 5 4 4"></path>
                </svg>
              </button>
              <button @click="$emit('delete', user)" title="删除">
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
    <div v-if="!loading && users.length === 0" class="empty">暂无成员</div>
  </section>
</template>

<script setup lang="ts">
import type { User } from '@/api/user'
import { formatDate, getRoleLabel } from '../utils'

defineProps<{
  users: User[]
  loading: boolean
  keyword: string
}>()

const emit = defineEmits<{
  (event: 'update:keyword', value: string): void
  (event: 'search'): void
  (event: 'edit', user: User): void
  (event: 'delete', user: User): void
}>()

function updateKeyword(event: Event) {
  const target = event.target as HTMLInputElement
  emit('update:keyword', target.value)
}
</script>

<style scoped>
.search-input { border: 1px solid #e7ebe7; border-radius: 8px; padding: 8px 12px; font-size: 13px; background: #fff; width: 200px; }
.loading, .empty { padding: 24px; text-align: center; color: #6b5c4a; }
</style>
