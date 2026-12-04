<template>
    <PageWrap>
      <el-form inline>
        <el-form-item>
          <el-input v-model="keyword" placeholder="搜索用户名/姓名/工号/IP/地点" clearable style="width: 260px" @keyup.enter="reload" />
        </el-form-item>
        <el-form-item>
          <el-select v-model="platform" placeholder="端" clearable style="width: 130px">
            <el-option label="管理后台" value="admin" />
            <el-option label="小程序/H5" value="mall" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-select v-model="result" placeholder="结果" clearable style="width: 120px">
            <el-option label="成功" value="成功" />
            <el-option label="失败" value="失败" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" :icon="Search" @click="reload">查询</el-button>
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
        <template #username="{ row }">
          <div class="cell-main">{{ row.realName || row.username }}</div>
        </template>
        <template #account="{ row }">
          <code class="ip">{{ row.username || '—' }}</code>
        </template>
        <template #result="{ row }">
          <el-tag :type="row.result === '成功' ? 'success' : 'danger'" size="small" effect="light">
            {{ row.result }}
          </el-tag>
        </template>
        <template #message="{ row }">
          <span :class="row.result === '成功' ? '' : 'err'" :title="row.message">{{ row.message || '—' }}</span>
        </template>
        <template #ip="{ row }">
          <code class="ip">{{ row.ip || '—' }}</code>
          <div v-if="row.location" class="cell-sub loc" :title="row.location">{{ row.location }}</div>
        </template>
        <template #loginTime="{ row }">
          <span>{{ fmt(row.loginTime).text }}</span>
          <el-tag v-if="fmt(row.loginTime).rel" size="small" effect="light" class="rel">{{ fmt(row.loginTime).rel }}</el-tag>
        </template>
        <template #userAgent="{ row }">
          <span class="cell-sub ua">{{ row.userAgent || '—' }}</span>
        </template>
      </DataTable>
      </div>
    </PageWrap>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { Search } from '@element-plus/icons-vue'
import { listLoginLogs } from '../../../api'
import DataTable from '../../../components/DataTable.vue'
import type { ColumnConfig } from '../../../components/table.types'
import { DEFAULT_PAGE_SIZE } from '../../../utils/constants'

/** 列配置：需要换行/标签的列声明 slot 并提供同名具名插槽，工号这类直接走 prop */
const columns: ColumnConfig[] = [
  { prop: 'platform', label: '端', minWidth: 100, slot: 'platform' },
  { prop: 'username', label: '登录人', minWidth: 110, slot: 'username' },
  { prop: 'username', label: '登录名/openid', minWidth: 160, slot: 'account' },
  { prop: 'result', label: '登录结果', minWidth: 100, slot: 'result' },
  { prop: 'message', label: '说明', minWidth: 150, slot: 'message' },
  { prop: 'ip', label: 'IP / 登录地点', minWidth: 175, slot: 'ip' },
  { prop: 'loginTime', label: '登录时间', minWidth: 180, slot: 'loginTime' },
  { prop: 'userAgent', label: '客户端', minWidth: 165, slot: 'userAgent' }
]

const loading = ref(false)
const rows = ref([])
const total = ref(0)
const page = ref(1)
const size = ref(DEFAULT_PAGE_SIZE)
const keyword = ref('')
const result = ref(null)
const platform = ref(null)

const load = async () => {
  loading.value = true
  try {
    const res = await listLoginLogs({
      page: page.value, size: size.value,
      keyword: keyword.value || undefined,
      result: result.value || undefined,
      platform: platform.value || undefined
    })
    rows.value = res.list
    total.value = res.total
  } finally {
    loading.value = false
  }
}

const reload = () => { page.value = 1; load() }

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

onMounted(load)
</script>

<style scoped>
.cell-main { line-height: 1.5; }
.cell-sub { color: var(--ui-text-3, #94a3b8); font-size: 12px; line-height: 1.35; }
.err { color: var(--ui-danger, #ef4444); }
.ip { font-size: 12px; color: var(--ui-text-2, #475569); }
.loc { margin-top: 2px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.ua { display: block; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.rel { margin-left: 6px; }
/* 日志表是读多写少的信息密集表，行高收紧一点，一屏能多看几行 */
:deep(.el-table__cell) { padding: 5px 0; }
</style>

