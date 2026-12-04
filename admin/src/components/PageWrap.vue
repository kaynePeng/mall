<template>
  <div class="page-wrap">
    <div v-if="$slots.header || title" class="page-wrap-header">
      <slot name="header">{{ title }}</slot>
    </div>
    <div class="page-wrap-body"><slot /></div>
  </div>
</template>

<script setup lang="ts">
/* 整页容器：统一白底/圆角/阴影/内边距，圆角由 --ui-radius-lg 全局变量控制（改 design-system.css 一处即全局生效）。
   一页屏高度链由全局样式 styles/table-layout.css 提供：PageWrap 内含 .table-fill 时自动生效（CSS :has 精确匹配，不影响其他页面）。
   页头两种用法：<PageWrap title="xxx"> 只显示标题；<template #header> 自定义（标题 + 右侧操作按钮）。 */
defineProps<{ title?: string }>()
</script>

<style scoped>
.page-wrap {
  background: var(--ui-card);
  border-radius: var(--ui-radius-lg);
  border: 1px solid var(--ui-border);
  box-shadow: var(--ui-shadow-card);
}
.page-wrap-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  border-bottom: 1px solid var(--ui-border);
  padding: 16px 15px;
  font-weight: 600;
  color: var(--ui-text-1);
  font-size: 15px;
}
/* 页头左右分靠 space-between 实现，别再给子元素 flex:1——那会把右侧按钮拉成整条横幅 */
.page-wrap-header > * { min-width: 0; }
.page-wrap-body { padding: 15px; }
</style>
