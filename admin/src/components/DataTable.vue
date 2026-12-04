<template>
  <div class="table-wrap">
    <!-- 横向滚动由 el-table 内部 el-scrollbar 处理（固定列 sticky 吸附依赖内部滚动容器） -->
    <div class="table-scroll">
        <el-table
          :key="page"
          v-bind="tableProps"
          :data="data"
          v-loading="loading"
          @selection-change="(sel: any[]) => emit('selection-change', sel)"
          @row-click="(row: any, column: any, event: any) => emit('row-click', row, column, event)"
        >
          <el-table-column
            v-for="col in columns"
            :key="col.key || col.type || col.prop || col.label"
            :type="col.type === 'selection' ? 'selection' : undefined"
            :prop="col.type === 'selection' ? undefined : col.prop"
            :label="col.type === 'selection' ? undefined : col.label"
            :width="col.type === 'selection' ? (col.width || 46) : col.width"
            :min-width="col.minWidth"
            :fixed="col.fixed"
            :align="col.align"
            :show-overflow-tooltip="col.showOverflowTooltip !== false"
            v-bind="col.props"
          >
            <!-- 自定义单元格：声明 slot 时使用调用方提供的同名具名插槽。
                 注意 $index === -1：el-table-column 在挂载时会用「空 row」试渲染一次列插槽
                 （row: {}、$index: -1），用于收集嵌套列；若把这一趟也转给页面，页面插槽里
                 的副作用组件（如 el-switch 的 @change）会被误触发。真行渲染的 $index 恒 >= 0。 -->
            <template v-if="col.type !== 'selection' && col.slot" #default="{ row, $index }">
              <slot v-if="$index !== -1" :name="col.slot" :row="row" />
            </template>
            <!-- 默认单元格：formatter 格式化，否则原样输出，空值用 emptyText 占位 -->
            <template v-else-if="col.type !== 'selection'" #default="{ row }">
              <span>{{ cellText(col, row) }}</span>
            </template>
          </el-table-column>

          <!-- el-table 自带的表尾 / 空数据插槽，按 Element Plus 写法直接传即可 -->
          <template v-if="$slots.append" #append>
            <slot name="append" />
          </template>
          <template v-if="$slots.empty" #empty>
            <slot name="empty" />
          </template>
        </el-table>
    </div>

    <!-- 分页：showPager 时显示，页码/每页条数支持外部 v-model 双向绑定 -->
    <el-pagination
      v-if="showPager"
      class="pager"
      v-model:current-page="page"
      v-model:page-size="size"
      :total="total"
      :page-sizes="PAGE_SIZES"
      layout="total, sizes, prev, pager, next"
      @change="emit('change')"
    />
  </div>
</template>

<script setup lang="ts">
import { computed, useAttrs } from 'vue'
import { PAGE_SIZES, DEFAULT_PAGE_SIZE } from '../utils/constants'
import type { ColumnConfig } from './table.types'

/**
 * 通用表格组件：基于 el-table 封装。
 * - 列定义完全由 columns 配置驱动，风格统一；
 * - 内置横向滚动容器 + 分页（含统一分页档位），改本组件一处即对所有使用页面生效；
 * - 自定义单元格：columns 中声明 slot 名，调用方提供同名具名插槽；纯文本列用 prop + formatter 即可。
 *
 * 属性透传（与 BaseDialog 同一套做法）：
 * - 组件只声明自有属性（columns / data / loading / total / showPager / rowClassName
 *   以及 v-model:page、v-model:size）；
 * - 其余 el-table 属性与事件一律走 $attrs 自动透传：`<DataTable border height="100%"
 *   row-key="id" :tree-props="{ children: 'children' }" max-height="420"
 *   :show-summary="true" empty-text="暂无数据" @sort-change="onSort">` 直接生效，
 *   不需要在组件里逐个声明；
 * - 组件预置 stripe=true（斑马纹），使用者传 :stripe="false" 可关掉。
 */
defineOptions({ inheritAttrs: false })

const props = withDefaults(
  defineProps<{
    /** 列配置数组（见 table.types.ts 的 ColumnConfig） */
    columns: ColumnConfig[]
    /** 表格数据行 */
    data: any[]
    /** 加载态 */
    loading?: boolean
    /** 总条数（分页用） */
    total?: number
    /** 是否显示分页，默认 true */
    showPager?: boolean
    /** 行样式类名回调：返回追加到该行的 class 字符串（如超时高亮 'overdue-row'） */
    rowClassName?: (row: any) => string
  }>(),
  { loading: false, total: 0, showPager: true, rowClassName: undefined }
)

/** 未声明为 props 的属性（即使用者传的 el-table 原生属性/事件） */
const attrs = useAttrs() as Record<string, any>

// 分页：页码与每页条数，支持外部 v-model:page / v-model:size 双向绑定
const page = defineModel<number>('page', { default: 1 })
const size = defineModel<number>('size', { default: DEFAULT_PAGE_SIZE })

const emit = defineEmits<{
  /** 翻页（页码/每页条数变化）时触发，调用方在此重新加载数据 */
  (e: 'change'): void
  /** 行点击（参数与 el-table 原生一致：row / column / event） */
  (e: 'row-click', row: any, column: any, event: any): void
  /** 多选列选中变化（columns 中声明 type:'selection' 时触发），返回当前选中行数组 */
  (e: 'selection-change', rows: any[]): void
}>()

/**
 * 传给 el-table 的全部属性：
 * 1. 先放组件默认值（stripe 斑马纹，可被使用者覆盖）；
 * 2. 再展开 $attrs —— border / height / max-height / row-key / tree-props / default-sort /
 *    show-summary / span-method / empty-text / @sort-change 等全部透传；
 * 3. 最后包装 row-class-name：组件对外维持 (row) => string 签名（el-table 原生是 ({ row }) => string）。
 */
const tableProps = computed(() => ({
  stripe: true,
  ...attrs,
  rowClassName: props.rowClassName ? ({ row }: any) => props.rowClassName?.(row) : undefined
}))

/** 默认单元格文本：formatter 优先，空值占位 */
const cellText = (col: ColumnConfig, row: any) => {
  const v = col.prop ? row[col.prop] : undefined
  if (col.formatter) return col.formatter(row, v)
  return v === null || v === undefined ? (col.emptyText ?? '—') : v
}

/** 重置到第一页（搜索/筛选后调用） */
defineExpose({ reset: () => { page.value = 1 } })
</script>

<style scoped>
.table-scroll { width: 100%; overflow-x: auto; }
.pager { margin-top: 14px; justify-content: flex-end; }
</style>
