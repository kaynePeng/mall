<template>
    <PageWrap>
      <el-form inline>
        <el-form-item>
          <el-input v-model="keyword" placeholder="搜索操作内容/操作人/TraceId" clearable style="width: 240px" @keyup.enter="reload" />
        </el-form-item>
        <el-form-item>
          <el-select v-model="platform" placeholder="端" clearable style="width: 130px">
            <el-option label="管理后台" value="admin" />
            <el-option label="小程序/H5" value="mall" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-select v-model="result" placeholder="结果" clearable style="width: 110px">
            <el-option label="成功" value="成功" />
            <el-option label="失败" value="失败" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-select v-model="method" placeholder="方法" clearable style="width: 110px">
            <el-option label="GET" value="GET" />
            <el-option label="POST" value="POST" />
            <el-option label="PUT" value="PUT" />
            <el-option label="DELETE" value="DELETE" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" :icon="Search" @click="reload">查询</el-button>
        </el-form-item>
        <el-form-item style="margin-left: auto">
          <el-button v-permission="'system:audit:clean'" type="danger" plain :icon="Delete" @click="confirmClean">清理日志</el-button>
        </el-form-item>
      </el-form>

      <div class="table-screen">
      <DataTable
        v-model:page="page"
        v-model:size="size"
        :columns="columns"
        :data="rows"
        :loading="loading"
        :total="total"
        @change="load"
      >
        <template #platform="{ row }">
          <el-tag :type="row.platform === 'mall' ? 'warning' : 'info'" size="small" effect="plain">
            {{ row.platform === 'mall' ? '小程序/H5' : '管理后台' }}
          </el-tag>
        </template>
        <template #trace="{ row }">
          <code class="trace">{{ row.traceId || '—' }}</code>
        </template>
        <template #result="{ row }">
          <el-tag :type="row.result === '成功' ? 'success' : 'danger'" size="small" effect="light">
            {{ row.result }}
          </el-tag>
        </template>
        <template #operator="{ row }">
          <div class="cell-main">{{ row.operatorName || '—' }}</div>
          <div class="cell-sub">IP:{{ row.ip || '—' }}</div>
        </template>
        <template #time="{ row }">
          <span>{{ fmt(row.createTime).text }}</span>
          <el-tag v-if="fmt(row.createTime).rel" size="small" effect="light" class="rel">{{ fmt(row.createTime).rel }}</el-tag>
        </template>
        <template #method="{ row }">
          <el-tag :type="methodTag(row.method)" size="small" effect="plain">{{ row.method }}</el-tag>
        </template>
        <template #uri="{ row }">
          <code class="trace">{{ row.uri || '—' }}</code>
        </template>
        <template #cost="{ row }">
          <span :class="row.slow ? 'slow' : ''">{{ row.costMs }}ms</span>
        </template>
        <template #ops="{ row }">
          <TableAction name="详情" :icon="View" @click="goDetail(row.id)" />
        </template>
      </DataTable>
      </div>
    </PageWrap>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Search, Delete, View } from '@element-plus/icons-vue'
import { listAudits, cleanAudits } from '../../../api'
import DataTable from '../../../components/DataTable.vue'
import TableAction from '../../../components/TableAction.vue'
import type { ColumnConfig } from '../../../components/table.types'
import { DEFAULT_PAGE_SIZE } from '../../../utils/constants'

/** 列配置：prop/label/width…由 DataTable 统一渲染，需自定义单元格的列声明 slot 并提供同名具名插槽 */
const columns: ColumnConfig[] = [
  { prop: 'platform',   label: '端',         width: 100, slot: 'platform' },
  { prop: 'traceId',    label: 'TraceId',   width: 160, slot: 'trace' },
  { prop: 'result',     label: '结果',       minWidth: 90, slot: 'result' },
  { prop: 'operatorName', label: '操作人',   width: 150, slot: 'operator' },
  { prop: 'createTime', label: '时间',       width: 190, slot: 'time' },
  { prop: 'method',     label: '方法',       minWidth: 80, slot: 'method' },
  { prop: 'uri',        label: '接口地址',   width: 260, slot: 'uri' },
  { prop: 'module',     label: '操作内容',   width: 160 },
  { prop: 'page',       label: '来源页面',   width: 150 },
  { prop: 'costMs',     label: '耗时',       minWidth: 80, slot: 'cost' },
  { label: '操作', align: 'center',       width: 80, slot: 'ops', fixed: 'right' }
]

const router = useRouter()
const loading = ref(false)
const rows = ref([])
const total = ref(0)
const page = ref(1)
const size = ref(DEFAULT_PAGE_SIZE)
const keyword = ref('')
const result = ref(null)
const method = ref(null)
const platform = ref(null)

const load = async () => {
  loading.value = true
  try {
    const res = await listAudits({
      page: page.value, size: size.value,
      keyword: keyword.value || undefined,
      result: result.value || undefined,
      method: method.value || undefined,
      platform: platform.value || undefined
    })
    rows.value = res.list
    total.value = res.total
  } finally {
    loading.value = false
  }
}

const reload = () => { page.value = 1; load() }

const goDetail = (id) => router.push({ path: '/system/log/auditDetail', query: { id } })

const confirmClean = async () => {
  try {
    await ElMessageBox.confirm(
      '将删除保留期之前的全部操作审计日志（保留月数由服务端配置决定），删除后不可恢复，确定继续？',
      '清理日志',
      { type: 'warning', confirmButtonText: '确定清理', cancelButtonText: '取消' }
    )
  } catch {
    return
  }
  try {
    const res = await cleanAudits()
    ElMessage.success(`已清理 ${res ?? 0} 条过期的审计日志`)
    reload()
  } catch {
    /* 失败提示已由 http 拦截器统一处理 */
  }
}

const fmt = (t) => {
  if (!t) return { text: '—', rel: '' }
  const d = new Date(t)
  const pad = (n) => String(n).padStart(2, '0')
  const text = `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())} ` +
               `${pad(d.getHours())}:${pad(d.getMinutes())}:${pad(d.getSeconds())}`
  const days = Math.floor((Date.now() - d.getTime()) / 86400000)
  const rel = days <= 0 ? '今天' : (days === 1 ? '昨天' : '')
  return { text, rel }
}

const methodTag = (m) => ({ GET: 'info', POST: 'success', PUT: 'warning', DELETE: 'danger' })[m] || 'info'

onMounted(load)
</script>

<style scoped>
.cell-main { line-height: 1.5; }
.cell-sub { color: var(--ui-text-3, #94a3b8); font-size: 12px; line-height: 1.5; }
.cell-sub.err { color: var(--ui-danger, #ef4444); max-width: 200px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.trace { font-size: 12px; color: var(--ui-text-2, #475569); }
.slow { color: var(--ui-danger, #ef4444); font-weight: 600; }
.rel { margin-left: 6px; }
</style>

