<template>
  <!-- 业务主数据下拉：只负责"按接口拉选项 + 渲染 + 透传属性"，不承担字典缓存那套语义 -->
  <el-select
    v-model="innerValue"
    v-bind="$attrs"
    :placeholder="placeholder"
    :clearable="clearable"
    :filterable="filterable"
    :multiple="multiple"
    :loading="loading"
    :remote="!!searchParam"
    :remote-method="onRemoteSearch"
    :remote-show-suffix="!!searchParam"
    @visible-change="onVisibleChange"
  >
    <el-option
      v-for="option in shownOptions"
      :key="option.value"
      :label="option.label"
      :value="option.value"
    />
  </el-select>
</template>

<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue'
import http from '../api/http'

/**
 * RemoteSelect —— 接口驱动的下拉框：**不认识任何具体业务**，接口地址、参数、字段映射全部由调用方传入。
 *
 * ```vue
 * <!-- 商品：值取 id、显示 name，输入关键字走服务端搜索 -->
 * <RemoteSelect
 *   v-model="form.link"
 *   url="/admin/goods/list"
 *   :params="{ page: 1, pageSize: 100 }"
 *   label-field="name"
 *   value-field="id"
 *   search-param="keyword"
 *   placeholder="输入商品名称搜索"
 * />
 *
 * <!-- 同一页面再加一个别的搜索（如分类）：只换 url 与字段名，两个实例互不影响 -->
 * <RemoteSelect v-model="query.categoryId" url="/admin/category/list"
 *               label-field="name" value-field="id" placeholder="全部分类" />
 * ```
 *
 * 请求形态：默认 `GET` + query；接口是 `POST` 查列表时传 `method="post"`，`params` 自动变成 body。
 * 本组件只用于**取列表**，不要传写接口（新增/删除之类）。
 *
 * 缓存：多个实例按「method + url + 参数」各存一份，同参数只请求一次，不同 url / 不同搜索条件不会串。
 */
defineOptions({ name: 'RemoteSelect', inheritAttrs: false })

interface Option { label: string; value: string | number }

const props = withDefaults(defineProps<{
  modelValue?: string | number | Array<string | number> | null
  /** 接口路径，相对 /api，例如 /admin/goods/list */
  url: string
  /** 请求方法：列表查询以 GET 为主，复杂分页条件的 POST 也支持；默认 GET */
  method?: 'get' | 'post'
  /** 请求参数：GET 走 query string，POST 走 body（同时参与缓存 key） */
  params?: Record<string, any>
  /** 返回行里取显示文案的字段名，找不到时回退 name/label/code */
  labelField?: string
  /** 返回行里取值的字段名，找不到时回退 code/value/id */
  valueField?: string
  /** 需要的行（如过滤停用项）；返回 false 的行不进下拉 */
  optionFilter?: (row: any) => boolean
  /** 挂载即拉取；false 则首次展开再拉 */
  immediate?: boolean
  /** 同一 url+params 只请求一次（页面内有多个同类下拉时省请求） */
  cache?: boolean
  /** 接口失败或返回空时的兜底选项 */
  fallbackOptions?: Option[]
  /**
   * 远端搜索参数名：配了就把下拉切成「输入关键字 → 调接口」的远程模式，
   * 关键字以该参数名传进接口（如 search-param="keyword" → ?keyword=xxx）。
   * 数据量大（商品、用户等）时用，避免一次拉全量。
   */
  searchParam?: string
  /** 远端搜索防抖毫秒数，默认 300 */
  searchDelay?: number
  placeholder?: string
  clearable?: boolean
  filterable?: boolean
  multiple?: boolean
}>(), {
  modelValue: null,
  method: 'get',
  params: () => ({}),
  labelField: 'label',
  valueField: 'value',
  immediate: true,
  cache: false,
  fallbackOptions: () => [],
  searchParam: '',
  searchDelay: 300,
  placeholder: '请选择',
  clearable: true,
  filterable: true,
  multiple: false
})

const emit = defineEmits<{
  (e: 'update:modelValue', value: string | number | Array<string | number> | null): void
  (e: 'change', value: string | number | Array<string | number> | null): void
  /** 拉取成功：把原始行抛给调用方，页面可复用同一份数据做展示/翻译 */
  (e: 'loaded', rows: any[]): void
}>()

/** 模块级缓存：同一 方法+url+参数 的原始行在页面间共享，避免同类下拉各拉一次 */
const optionCache = new Map<string, any[]>()
/**
 * 缓存 key：方法 + 路径 + 按键名排序后的参数。
 * 排序是为了让 `{a,b}` 与 `{b,a}` 得到同一个 key，否则同一组条件会存出两份互不命中的缓存。
 */
function cacheKey(): string {
  const params = { ...(props.params || {}) }
  // 远端搜索模式下关键字也算缓存维度，否则换关键字会命中上一次的结果
  if (props.searchParam && keyword.value) params[props.searchParam] = keyword.value
  const parts = Object.keys(params)
    .sort()
    .map((key) => `${key}=${JSON.stringify(params[key])}`)
  return `${props.method}:${props.url}?${parts.join('&')}`
}

/** 实际发出的请求参数：基础参数 + 远端搜索关键字 */
function requestParams(): Record<string, any> {
  if (!props.searchParam || !keyword.value) return { ...(props.params || {}) }
  return { ...(props.params || {}), [props.searchParam]: keyword.value }
}

/** 用户在下拉框里输入关键字：防抖后带关键字重拉（el-select 的 remote-method） */
function onRemoteSearch(query: string) {
  keyword.value = (query || '').trim()
  if (searchTimer) clearTimeout(searchTimer)
  searchTimer = setTimeout(() => loadOptions(true), props.searchDelay)
}

/** 请求进行中（给 el-select 显示 loading） */
const loading = ref(false)
/** 远端搜索关键字（searchParam 模式下由输入触发） */
const keyword = ref('')
let searchTimer: ReturnType<typeof setTimeout> | null = null
/** 接口返回的原始行，展示与过滤都基于它 */
const rows = ref<any[]>([])
/** 是否已经成功拉过一次（配合 immediate=false 判断"首次展开才拉"） */
const fetched = ref(false)

/** 取显示文案：优先调用方指定的字段，其次常见命名兜底，最后退回 id */
function pickLabel(row: any): string {
  return row[props.labelField] ?? row.name ?? row.label ?? row.code ?? String(row.id ?? '')
}

/** 取选项值：优先调用方指定的字段，其次常见命名兜底 */
function pickValue(row: any): string | number {
  return row[props.valueField] ?? row.code ?? row.value ?? row.id ?? ''
}

/** 兼容三种常见返回：数组（直接列表）/ PageResult.records / { list } */
function toRows(payload: any): any[] {
  if (Array.isArray(payload)) return payload
  if (Array.isArray(payload?.records)) return payload.records
  if (Array.isArray(payload?.list)) return payload.list
  return []
}

/** 原始行 → 下拉选项：先按 optionFilter 过滤（如去掉停用项），再映射 label/value */
const computedOptions = computed<Option[]>(() => {
  const list = props.optionFilter ? rows.value.filter((row) => props.optionFilter!(row)) : rows.value
  return list.map((row) => ({ label: pickLabel(row), value: pickValue(row) }))
})

/** 最终渲染用的选项：接口没数据（未拉到 / 拉空 / 失败）时回落到 fallbackOptions */
const shownOptions = computed<Option[]>(() => {
  if (computedOptions.value.length > 0) return computedOptions.value
  return props.fallbackOptions
})

/** v-model 桥接：读父组件传进来的值，改动同时抛 update:modelValue 与 change */
const innerValue = computed({
  get: () => {
    const value = props.modelValue
    // el-select 按全等匹配选项：库里存的是 "3"、接口回的是数字 3 时会匹配不上，只显示裸值。
    // 这里按字符串对齐一次，命中后回填接口给的原始值，保证回显的是文案而不是 id。
    if (Array.isArray(value) || value === null || value === undefined || value === '') return value as any
    const hit = computedOptions.value.find((option) => String(option.value) === String(value))
    return hit ? hit.value : (value as any)
  },
  set: (value: any) => {
    emit('update:modelValue', value)
    emit('change', value)
  }
})

/**
 * 拉取选项。
 * @param force 忽略缓存强制重拉（外部数据被改过后调 reload 用）
 */
async function loadOptions(force = false) {
  if (!props.url) return
  const key = cacheKey()
  // 命中缓存：直接复用同一份行，不再发请求
  if (!force && props.cache && optionCache.has(key)) {
    rows.value = optionCache.get(key)!
    fetched.value = true
    emit('loaded', rows.value)
    return
  }
  loading.value = true
  try {
    // 统一走 api/http，token 注入与 401 处理与全站一致；
    // GET 把参数放 query，POST 放 body，两种都用同一个 params 入口，调用方不用区分
    const res = props.method === 'post'
      ? await http.post(props.url, requestParams())
      : await http.get(props.url, { params: requestParams() })
    // http 拦截器已把 Result.data 解包出来；这里保留三层兜底，兼容直接返回数组或再包一层的接口
    const list = toRows(res?.data?.data ?? res?.data ?? res)
    rows.value = list
    fetched.value = true
    if (props.cache) optionCache.set(key, list)
    // 原始行回抛给调用方：页面可复用同一份数据做 code → 名称翻译，避免二次请求
    emit('loaded', list)
  } catch (e) {
    // 接口失败不阻塞页面：留给 fallbackOptions，页面照常可用
    rows.value = []
  } finally {
    loading.value = false
  }
}

/** 展开下拉时，若配了 immediate=false 且还没拉过，这时才请求 */
function onVisibleChange(visible: boolean) {
  if (!visible) return
  if (!fetched.value && !props.immediate) loadOptions()
}

/** 对外暴露的刷新方法：清掉本组件相关缓存后强制重拉（类型管理页保存后调用） */
function reload() {
  if (props.cache) optionCache.delete(cacheKey())
  fetched.value = false
  loadOptions(true)
}

defineExpose({ reload })

// 挂载即拉取；immediate=false 的懒加载场景交给 onVisibleChange
onMounted(() => {
  if (props.immediate) loadOptions()
})

// 参数或请求方法变化（如切换机构/类型）时重新拉取，保证下拉与当前上下文一致
watch(
  () => `${props.method}${JSON.stringify(props.params || {})}`,
  () => reload()
)
</script>
