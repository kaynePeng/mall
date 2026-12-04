<template>
  <template v-for="item in visibleItems" :key="item.id">
    <!-- 有子菜单：渲染 el-sub-menu，递归 -->
    <el-sub-menu v-if="item.children && item.children.length"
                 :index="'m' + item.id"
                 :class="{ 'is-active-parent': collapsed && item.id === activeParentId }">
      <template #title>
        <el-icon v-if="iconOf(item)"><component :is="iconOf(item)" /></el-icon>
        <span>{{ item.name }}</span>
      </template>
      <SidebarMenu :items="item.children" :collapsed="collapsed" :active-parent-id="activeParentId" />
    </el-sub-menu>
    <!-- 叶子菜单 -->
    <el-menu-item v-else :index="item.path || ('/m' + item.id)">
      <el-icon v-if="iconOf(item)"><component :is="iconOf(item)" /></el-icon>
      <span>{{ item.name }}</span>
    </el-menu-item>
  </template>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import { resolveIcon } from '../utils/icons'

const props = defineProps({
  items: { type: Array as any, default: () => [] },
  collapsed: { type: Boolean, default: false },
  activeParentId: { type: [Number, String], default: null }
})

/* visible=0 为隐藏页：不进侧边栏（但仍在菜单树里供路由注册与审计归属），此处仅做展示过滤 */
const visibleItems = computed(() =>
  (props.items || [])
    .filter((n) => n.visible !== 0)
    .map((n) => ({ ...n, children: (n.children || []).filter((c) => c.visible !== 0) }))
)

const iconOf = (item) => resolveIcon(item.icon)
</script>

<script lang="ts">
export default { name: 'SidebarMenu' }
</script>
