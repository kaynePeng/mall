<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { Search } from '@element-plus/icons-vue'
import PageWrap from '../../components/PageWrap.vue'
import DataTable from '../../components/DataTable.vue'
import { DEFAULT_PAGE_SIZE } from '../../utils/constants'
import type { ColumnConfig } from '../../components/table.types'
import { adminMemberSubscriptionList, adminMemberSubscriptionRevenue } from '../../api'

interface SubscriptionRow {
  userId: number
  nickname?: string
  phone?: string
  planName: string
  startTime: string
  endTime: string
  status: string
  paidAmount: number
}

const columns: ColumnConfig[] = [
  { prop: 'nickname', label: '用户', minWidth: 160 },
  { prop: 'phone', label: '手机号', width: 140 },
  { prop: 'planName', label: '套餐', width: 100, align: 'center' },
  { prop: 'endTime', label: '到期时间', width: 170, slot: 'endTime' },
  { prop: 'status', label: '状态', width: 100, align: 'center', slot: 'status' },
  { prop: 'paidAmount', label: '累计实付', width: 120, align: 'right', slot: 'paidAmount' }
]

const rows = ref<SubscriptionRow[]>([])
const total = ref(0)
const page = ref(1)
const size = ref(DEFAULT_PAGE_SIZE)
const keyword = ref('')
const status = ref<string | undefined>(undefined)
const loading = ref(false)
const revenue = ref({ activeCount: 0, totalRevenue: 0, monthRevenue: 0 })

const yuan = (fen: number) => (fen / 100).toFixed(2)

async function load() {
  loading.value = true
  try {
    const data = await adminMemberSubscriptionList({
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

async function loadRevenue() {
  revenue.value = await adminMemberSubscriptionRevenue().catch(() => revenue.value)
}

function search() {
  page.value = 1
  load()
}

onMounted(() => {
  load()
  loadRevenue()
})
</script>

<template>
  <PageWrap>
    <template #header>
      <span class="page-title">会员订阅</span>
    </template>

    <div class="stats">
      <div class="stat">
        <span class="stat__label">生效中的卡</span>
        <span class="stat__value">{{ revenue.activeCount }}</span>
      </div>
      <div class="stat">
        <span class="stat__label">累计收款</span>
        <span class="stat__value">¥{{ yuan(revenue.totalRevenue) }}</span>
      </div>
      <div class="stat">
        <span class="stat__label">本月收款</span>
        <span class="stat__value">¥{{ yuan(revenue.monthRevenue) }}</span>
      </div>
    </div>
    <el-alert type="info" :closable="false" show-icon style="margin-bottom: 14px"
              title="收款按支付时间归属，只统计已支付的会员卡订单，未做按月摊销；退款本期不支持。" />

    <div class="filters">
      <el-input v-model="keyword" placeholder="昵称 / 手机号" clearable style="width: 220px" @keyup.enter="search" />
      <el-select v-model="status" placeholder="全部状态" clearable style="width: 140px" @change="search">
        <el-option label="生效中" value="active" />
        <el-option label="已过期" value="expired" />
      </el-select>
      <el-button type="primary" :icon="Search" @click="search">查询</el-button>
    </div>

    <DataTable v-model:page="page" v-model:size="size" :columns="columns" :data="rows" :loading="loading"
               :total="total" show-pager @change="load">
      <template #endTime="{ row }">{{ (row.endTime || '').replace('T', ' ').slice(0, 16) }}</template>
      <template #status="{ row }">
        <el-tag :type="row.status === 'active' ? 'success' : 'info'" effect="plain">
          {{ row.status === 'active' ? '生效中' : '已过期' }}
        </el-tag>
      </template>
      <template #paidAmount="{ row }">¥{{ yuan(row.paidAmount) }}</template>
    </DataTable>
  </PageWrap>
</template>

<style scoped>
.page-title { margin-right: auto; font-size: 16px; font-weight: 600; color: var(--ui-text-1); }
.filters { display: flex; gap: 10px; margin-bottom: 14px; }
.stats { display: flex; gap: 12px; margin-bottom: 14px; }
.stat {
  flex: 1;
  padding: 14px 18px;
  border-radius: 8px;
  background: var(--ui-bg-2, #fff);
  border: 1px solid var(--ui-border, #e5e7eb);
  display: flex;
  flex-direction: column;
  gap: 6px;
}
.stat__label { font-size: 12px; color: var(--ui-text-3); }
.stat__value { font-size: 22px; font-weight: 600; color: var(--ui-text-1); }
</style>