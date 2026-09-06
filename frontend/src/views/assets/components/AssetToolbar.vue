<template>
  <div class="asset-toolbar">
    <label class="search-field">
      <svg viewBox="0 0 24 24" aria-hidden="true">
        <circle cx="11" cy="11" r="6.5" />
        <path d="m16 16 4 4" />
      </svg>
      <input
        :value="keyword"
        placeholder="搜索素材名称"
        @input="$emit('update:keyword', ($event.target as HTMLInputElement).value)"
        @keyup.enter="$emit('search')"
      />
    </label>

    <select
      :value="assetType"
      aria-label="素材类型"
      @change="$emit('update:assetType', ($event.target as HTMLSelectElement).value)"
    >
      <option value="">全部类型</option>
      <option value="image">图片</option>
      <option value="document">文档</option>
    </select>

    <select
      :value="assetRole"
      aria-label="素材用途"
      @change="$emit('update:assetRole', ($event.target as HTMLSelectElement).value)"
    >
      <option value="">全部用途</option>
      <option value="source_material">企业资料</option>
      <option value="product">产品素材</option>
      <option value="case">客户案例</option>
      <option value="proof">资质证明</option>
      <option value="article_image">文章配图</option>
      <option value="cover">文章封面</option>
    </select>

    <div class="toolbar-spacer" />

    <button
      v-if="selectedCount"
      class="batch-button"
      type="button"
      @click="$emit('batch-delete')"
    >
      删除已选 {{ selectedCount }} 项
    </button>

    <div class="view-switch" aria-label="视图切换">
      <button type="button" :class="{ active: viewMode === 'grid' }" @click="$emit('update:viewMode', 'grid')">
        <svg viewBox="0 0 24 24" aria-hidden="true"><rect x="4" y="4" width="6" height="6" /><rect x="14" y="4" width="6" height="6" /><rect x="4" y="14" width="6" height="6" /><rect x="14" y="14" width="6" height="6" /></svg>
      </button>
      <button type="button" :class="{ active: viewMode === 'list' }" @click="$emit('update:viewMode', 'list')">
        <svg viewBox="0 0 24 24" aria-hidden="true"><path d="M9 6h11M9 12h11M9 18h11" /><circle cx="5" cy="6" r="1" /><circle cx="5" cy="12" r="1" /><circle cx="5" cy="18" r="1" /></svg>
      </button>
    </div>

    <span class="total">共 {{ total }} 项</span>
  </div>
</template>

<script setup lang="ts">
defineProps<{
  keyword: string
  assetType: string
  assetRole: string
  viewMode: 'grid' | 'list'
  selectedCount: number
  total: number
}>()

defineEmits<{
  (event: 'update:keyword', value: string): void
  (event: 'update:assetType', value: string): void
  (event: 'update:assetRole', value: string): void
  (event: 'update:viewMode', value: 'grid' | 'list'): void
  (event: 'search'): void
  (event: 'batch-delete'): void
}>()
</script>

<style scoped>
.asset-toolbar {
  display: flex;
  align-items: center;
  gap: 10px;
  min-height: 58px;
  padding: 10px 16px;
  border-bottom: 1px solid #e9edf1;
}

.search-field {
  display: flex;
  align-items: center;
  gap: 8px;
  width: min(320px, 32vw);
  height: 38px;
  padding: 0 11px;
  border: 1px solid #dce3e8;
  border-radius: 9px;
  color: #8b98a7;
}

.search-field svg,
.view-switch svg {
  width: 17px;
  height: 17px;
  fill: none;
  stroke: currentColor;
  stroke-linecap: round;
  stroke-linejoin: round;
  stroke-width: 1.7;
}

.search-field input {
  width: 100%;
  min-width: 0;
  border: 0;
  outline: 0;
  background: transparent;
  color: #172033;
  font: inherit;
  font-size: 13px;
}

select {
  height: 38px;
  min-width: 128px;
  padding: 0 32px 0 11px;
  border: 1px solid #dce3e8;
  border-radius: 9px;
  outline: 0;
  background: #fff;
  color: #425064;
  font: inherit;
  font-size: 13px;
}

.toolbar-spacer { flex: 1; }

.batch-button {
  height: 36px;
  padding: 0 12px;
  border: 1px solid #f1c9c9;
  border-radius: 8px;
  background: #fff;
  color: #b42318;
  cursor: pointer;
}

.view-switch {
  display: flex;
  overflow: hidden;
  border: 1px solid #dce3e8;
  border-radius: 8px;
}

.view-switch button {
  display: grid;
  width: 35px;
  height: 34px;
  place-items: center;
  border: 0;
  border-right: 1px solid #e5e9ee;
  background: #fff;
  color: #64748b;
  cursor: pointer;
}

.view-switch button:last-child { border-right: 0; }
.view-switch button.active { background: #edf7f5; color: #0f766e; }
.total { color: #64748b; font-size: 13px; white-space: nowrap; }

@media (max-width: 980px) {
  .asset-toolbar { flex-wrap: wrap; }
  .search-field { width: 100%; }
  .toolbar-spacer { display: none; }
}
</style>
