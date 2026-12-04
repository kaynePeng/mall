/**
 * 通用表格列配置类型（DataTable 组件使用）。
 * 前端只需按此结构声明列配置数组，即可生成风格统一的 el-table 列表。
 */
export interface ColumnConfig {
  /** 列唯一标识，缺省时用 type || prop || label 兜底 */
  key?: string
  /** 特殊列类型：'selection' 渲染 Element Plus 多选列（宽度默认 46）；缺省为普通列 */
  type?: 'selection'
  /** 字段名（对应数据行属性）；不设 prop 时依赖 slot/formatter 渲染 */
  prop?: string
  /** 列标题：普通数据列必须提供；多选列（type='selection'）可省略，渲染为无标题选择框 */
  label?: string
  /** 固定列宽（px），与 minWidth 二选一；设置后不参与弹性压缩 */
  width?: number
  /** 最小列宽（px），内容超出时压缩到该宽度；与 width 二选一 */
  minWidth?: number
  /** 固定列（左右吸附），如操作列 fixed="right" */
  fixed?: boolean | 'left' | 'right'
  /** 对齐方式 */
  align?: 'left' | 'center' | 'right'
  /** 是否溢出省略（hover 显示 tooltip），默认 true */
  showOverflowTooltip?: boolean
  /** 具名插槽名：需要自定义单元格时声明，并在使用组件处提供同名 <template #slot名="{ row }"> */
  slot?: string
  /** 格式化函数：无 slot 时对单元格文本做格式化，返回 string/number */
  formatter?: (row: any, value: any) => string | number
  /** 空值占位文案，默认 '—' */
  emptyText?: string
  /**
   * 列级属性透传：写 el-table-column 支持的任意属性/事件（sortable、sort-method、resizable、
   * className、header-align、filters、filter-method …），原样展开到 el-table-column 上。
   * 同名时优先级高于上面的快捷字段（如 props.width 覆盖 width）。
   */
  props?: Record<string, any>
}
