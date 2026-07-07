<template>
  <section class="panel">
    <div class="panel-head">
      <div>
        <h3>站点配置列表</h3>
        <p>所有品牌知识站配置</p>
      </div>
    </div>
    <div class="responsive-table">
      <table>
        <thead>
          <tr>
            <th>站点名称</th>
            <th>域名</th>
            <th>描述</th>
            <th>状态</th>
            <th>更新时间</th>
            <th>操作</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="site in sites" :key="site.id">
            <td><b>{{ site.siteName }}</b></td>
            <td>{{ site.domain || '-' }}</td>
            <td><small>{{ site.siteDescription || '-' }}</small></td>
            <td><span :class="['badge', site.isActive ? 'success' : 'neutral']">{{ site.isActive ? '启用' : '停用' }}</span></td>
            <td>{{ formatDate(site.updatedAt) }}</td>
            <td class="row-actions">
              <button @click="$emit('edit', site)" title="编辑">
                <svg xmlns="http://www.w3.org/2000/svg" width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
                  <path d="M17 3a2.85 2.83 0 1 1 4 4L7.5 20.5 2 22l1.5-5.5Z"></path><path d="m15 5 4 4"></path>
                </svg>
              </button>
              <button @click="$emit('delete', site)" title="删除">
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
    <div v-if="!loading && sites.length === 0" class="empty">暂无站点配置</div>
  </section>
</template>

<script setup lang="ts">
import type { SiteConfig } from '@/api/site'
import { formatDate } from '../utils'

defineProps<{
  sites: SiteConfig[]
  loading: boolean
}>()

defineEmits<{
  (event: 'edit', site: SiteConfig): void
  (event: 'delete', site: SiteConfig): void
}>()
</script>

<style scoped>
.loading,
.empty {
  padding: 24px;
  text-align: center;
  color: #6d7f7b;
}
</style>
