<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { Search, Download } from '@element-plus/icons-vue'
import PageWrap from '../../components/PageWrap.vue'
import DataTable from '../../components/DataTable.vue'
import { DEFAULT_PAGE_SIZE } from '../../utils/constants'
import { saveExcel } from '../../utils/download'
import type { ColumnConfig } from '../../components/table.types'
import { adminMemberExport, adminMemberList, adminMemberStatus } from '../../api'

interface MemberRow {
  id: number
  nickname?: string
  phone?: string
  avatar?: string
  status: number
  level: number
  levelName: string
  growthValue: number
  createdAt: string
}

const columns: ColumnConfig[] = [
  { prop: 'id', label: 'ID', width: 80 },
  { prop: 'avatar', label: '头像', width: 76, slot: 'avatar' },
  { prop: 'nickname', label: '昵称', minWidth: 140 },
  { prop: 'phone', label: '手机号', minWidth: 140 },
  { prop: 'levelName', label: '会员等级', width: 110, slot: 'level' },
  { prop: 'growthValue', label: '成长值', width: 100, align: 'right' },
  { prop: 'createdAt', label: '注册时间', minWidth: 170 },
  { prop: 'status', label: '正常', width: 90, slot: 'status' }
]

const rows = ref<MemberRow[]>([])
const total = ref(0)
const page = ref(1)
const size = ref(DEFAULT_PAGE_SIZE)
const keyword = ref('')
const status = ref<number | undefined>(undefined)
const loading = ref(false)

const maskPhone = (phone?: string) => (phone ? phone.replace(/(\d{3})\d{4}(\d{4})/, '$1****$2') : '-')

async function load() {
  loading.value = true
  try {
    const data = await adminMemberList({
      page: page.value,
      size: size.value,
      keyword: keyword.value || undefined,
      status: status.value
    })
    rows.value = data.list
    total.value = data.total
  } finally {
    loading.value = false
  }
}

function search() {
  page.value = 1
  load()
}

function reset() {
  keyword.value = ''
  status.value = undefined
  search()
}

const exporting = ref(false)

async function exportExcel() {
  exporting.value = true
  try {
    await saveExcel(await adminMemberExport({
      keyword: keyword.value || undefined,
      status: status.value
    }), '会员导出')
    ElMessage.success('导出完成')
  } finally {
    exporting.value = false
  }
}

async function toggle(row: MemberRow, value: number) {
  try {
    await adminMemberStatus(row.id, value)
    row.status = value
    ElMessage.success(value === 1 ? '已启用' : '已停用')
  } catch {
    row.status = value === 1 ? 0 : 1
  }
}

onMounted(load)
</script>

<template>
  <PageWrap>
    <template #header>
      <span class="page-title">会员管理</span>
    </template>

    <div class="filters">
      <el-input v-model="keyword" placeholder="昵称或手机号" clearable style="width: 220px" @keyup.enter="search" />
      <el-select v-model="status" placeholder="全部状态" clearable style="width: 140px">
        <el-option label="正常" :value="1" />
        <el-option label="停用" :value="0" />
      </el-select>
      <el-button type="primary" :icon="Search" @click="search">查询</el-button>
      <el-button @click="reset">重置</el-button>
      <el-button :icon="Download" :loading="exporting" @click="exportExcel">导出 Excel</el-button>
    </div>

    <DataTable v-model:page="page" v-model:size="size" :columns="columns" :data="rows" :loading="loading"
               :total="total" show-pager @change="load">
      <template #avatar="{ row }">
        <el-avatar :src="row.avatar" :size="36">{{ (row.nickname || '客')[0] }}</el-avatar>
      </template>
      <template #level="{ row }">
        <el-tag :type="row.level === 4 ? 'danger' : row.level === 3 ? 'warning' : row.level === 2 ? 'info' : 'primary'"
                effect="plain">{{ row.levelName }}</el-tag>
      </template>
      <template #status="{ row }">
        <el-switch :model-value="row.status" :active-value="1" :inactive-value="0"
                   @change="(v: number) => toggle(row, v)" />
      </template>
    </DataTable>
  </PageWrap>
</template>

<style scoped>
.page-title { margin-right: auto; font-size: 16px; font-weight: 600; color: var(--ui-text-1); }
.filters { display: flex; gap: 10px; margin-bottom: 14px; }
</style>
