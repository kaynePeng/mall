<template>
  <!-- 表格操作列图标按钮：图标 + 悬停 tooltip 显示名称，替代“图标 + 文字”的 link 按钮。
       icon 传 Element Plus 图标组件（如 :icon="EditPen"），也可传自定义 SVG 的 symbolId
       （如 icon="svg-action-assign"，来自 src/assets/icons/action/assign.svg）。
       除 name / icon 外，其余属性（type / disabled / class / style / @click …）由 $attrs 原样透传给 el-button。 -->
  <el-tooltip :content="name" placement="top" :show-after="300" :offset="8">
    <el-button v-bind="buttonProps">
      <SvgIcon v-if="isSvg" :name="svgName" />
    </el-button>
  </el-tooltip>
</template>

<script setup lang="ts">
import { computed, useAttrs } from 'vue'
import type { Component } from 'vue'
import SvgIcon from './SvgIcon.vue'

defineOptions({ name: 'TableAction', inheritAttrs: false })

interface TableActionProps {
  /** 按钮名称：既是 tooltip 文案，也是无障碍 aria-label */
  name: string
  /** EP 图标组件，或自定义 SVG 的 symbolId（以 svg- 开头） */
  icon?: string | Component
}

const props = defineProps<TableActionProps>()
const attrs = useAttrs()

const isSvg = computed(() => typeof props.icon === 'string')
const svgName = computed(() => String(props.icon))
const buttonProps = computed(() => ({
  link: true,
  type: 'primary',
  'aria-label': props.name,
  ...attrs,
  // 自定义 SVG 由插槽渲染，不能用 el-button 的 icon 属性
  ...(isSvg.value ? {} : { icon: props.icon })
}))
</script>
