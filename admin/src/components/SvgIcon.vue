<template>
  <!-- 通过 <use> 引用 SVG Sprite 里的 symbol：symbol 只定义一份，多处引用共享，复用/性能最优。
       颜色由 color 驱动（图标内为 stroke=currentColor），尺寸默认 1em 便于和 el-icon 对齐 -->
  <span class="svg-icon">
    <svg :style="iconStyle" aria-hidden="true">
      <use :href="symbolId" :xlink:href="symbolId" />
    </svg>
  </span>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import type { CSSProperties } from 'vue'

defineOptions({ name: 'SvgIcon' })

interface SvgIconProps {
  /** 图标完整 symbolId（不含 #），即数据库 icon 字段存的值，如 svg-rocket / svg-menu-dashboard */
  name: string
  /** 宽：number 视为 px，string 直接使用（如 '1em'）。默认 '1em' 跟随父级字号 */
  width?: number | string
  /** 高：number 视为 px，string 直接使用（如 '1em'）。默认 '1em' 跟随父级字号 */
  height?: number | string
  /** 颜色：线性图标由 color 驱动 stroke（currentColor）。默认跟随文字色 */
  color?: string
}

const props = withDefaults(defineProps<SvgIconProps>(), {
  width: '1em',
  height: '1em',
  color: 'currentColor'
})

const symbolId = computed(() => `#${props.name}`)

const toSize = (v: number | string) => (typeof v === 'number' ? `${v}px` : v)

const iconStyle = computed<CSSProperties>(() => ({
  width: toSize(props.width),
  height: toSize(props.height),
  color: props.color
}))
</script>

<style scoped>
.svg-icon {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  line-height: 0;
}
</style>
