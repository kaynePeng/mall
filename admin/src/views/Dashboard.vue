<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import PageWrap from '../components/PageWrap.vue'
import DataTable from '../components/DataTable.vue'
import type { ColumnConfig } from '../components/table.types'
import { adminDashboard } from '../api'

interface OrderRow {
  id: string
  orderNo: string
  status: string
  payAmount: number
  receiverName?: string
  createTime: string
}

interface DashboardData {
  todayOrderCount: number
  todayAmount: number
  pendingShipCount: number
  pendingAfterSaleCount: number
  memberCount: number
  goodsCount: number
  trend: { date: string; orderCount: number; amount: number }[]
  recentOrders: OrderRow[]
}

const data = ref<DashboardData | null>(null)
const loading = ref(false)
const yuan = (fen?: number) => `¥${((fen ?? 0) / 100).toFixed(2)}`
const statusText: Record<string, string> = {
  unpaid: '待付款', paid: '待发货', shipped: '待收货', completed: '已完成', closed: '已关闭'
}
const maxAmount = computed(() => Math.max(1, ...(data.value?.trend || []).map((i) => i.amount)))
const hasTrend = computed(() => (data.value?.trend || []).some((i) => i.amount > 0))
const columns: ColumnConfig[] = [
  { prop: 'orderNo', label: '订单号', minWidth: 190 },
  { prop: 'receiverName', label: '收货人', width: 110 },
  { prop: 'payAmount', label: '实付', width: 110, slot: 'amount' },
  { prop: 'status', label: '状态', width: 100, slot: 'status' },
  { prop: 'createTime', label: '下单时间', minWidth: 170 }
]

async function load() {
  loading.value = true
  try {
    data.value = await adminDashboard()
  } finally {
    loading.value = false
  }
}

onMounted(load)
</script>

<template>
  <PageWrap>
    <template #header>
      <span class="page-title">经营看板</span>
      <el-button :loading="loading" @click="load">刷新</el-button>
    </template>

    <div v-if="data" class="stats">
      <div class="stat stat--brand">
        <div class="stat__label">今日销售额</div>
        <div class="stat__value">{{ yuan(data.todayAmount) }}</div>
        <div class="stat__sub">今日支付 {{ data.todayOrderCount }} 单</div>
      </div>
      <div class="stat">
        <div class="stat__label">待发货订单</div>
        <div class="stat__value">{{ data.pendingShipCount }}</div>
        <div class="stat__sub">付款后等待出库</div>
      </div>
      <div class="stat">
        <div class="stat__label">待处理售后</div>
        <div class="stat__value">{{ data.pendingAfterSaleCount }}</div>
        <div class="stat__sub">需要审核的申请</div>
      </div>
      <div class="stat">
        <div class="stat__label">会员总数</div>
        <div class="stat__value">{{ data.memberCount }}</div>
        <div class="stat__sub">累计注册用户</div>
      </div>
      <div class="stat">
        <div class="stat__label">在售商品</div>
        <div class="stat__value">{{ data.goodsCount }}</div>
        <div class="stat__sub">当前上架数量</div>
      </div>
    </div>

    <div v-if="data" class="panel">
      <div class="panel__title">近 7 日销售</div>
      <div v-if="hasTrend" class="chart">
        <div v-for="item in data.trend" :key="item.date" class="chart__col">
          <div class="chart__amount">{{ item.amount ? yuan(item.amount) : '' }}</div>
          <div class="chart__bar-wrap">
            <div class="chart__bar" :style="{ height: `${Math.max(4, (item.amount / maxAmount) * 100)}%` }" />
          </div>
          <div class="chart__date">{{ item.date.slice(5) }}</div>
          <div class="chart__count">{{ item.orderCount }} 单</div>
        </div>
      </div>
      <el-empty v-else description="近 7 日还没有支付订单" :image-size="72" />
    </div>

    <div v-if="data" class="panel">
      <div class="panel__title">最新订单</div>
      <DataTable :columns="columns" :data="data.recentOrders" :loading="loading" :show-pager="false">
        <template #amount="{ row }">{{ yuan(row.payAmount) }}</template>
        <template #status="{ row }">
          <el-tag size="small" effect="plain">{{ statusText[row.status] || row.status }}</el-tag>
        </template>
      </DataTable>
    </div>
  </PageWrap>
</template>

<style scoped>
.page-title { margin-right: auto; font-size: 16px; font-weight: 600; color: var(--ui-text-1); }
.stats { display: grid; grid-template-columns: repeat(5, minmax(0, 1fr)); gap: 14px; margin-bottom: 18px; }
.stat { background: var(--ui-bg-card); border: 1px solid var(--ui-border); border-radius: 10px; padding: 18px; }
.stat--brand { background: linear-gradient(135deg, #ff327e, #ff6b9d); color: #fff; border: 0; }
.stat__label { font-size: 13px; opacity: .8; }
.stat__value { font-size: 28px; font-weight: 700; margin: 8px 0 4px; }
.stat__sub { font-size: 12px; opacity: .65; }
.panel { background: var(--ui-bg-card); border: 1px solid var(--ui-border); border-radius: 10px; padding: 18px; margin-bottom: 18px; }
.panel__title { font-size: 15px; font-weight: 600; margin-bottom: 16px; }
.chart { display: flex; align-items: flex-end; gap: 16px; height: 210px; padding: 0 8px; }
.chart__col { flex: 1; display: flex; flex-direction: column; align-items: center; height: 100%; }
.chart__amount { font-size: 11px; color: var(--ui-text-2); height: 18px; }
.chart__bar-wrap { flex: 1; width: 100%; display: flex; align-items: flex-end; justify-content: center; }
.chart__bar { width: 42px; border-radius: 6px 6px 0 0; background: linear-gradient(180deg, #ff6b9d, #ff327e); min-height: 4px; }
.chart__date { font-size: 12px; margin-top: 8px; color: var(--ui-text-2); }
.chart__count { font-size: 11px; color: var(--ui-text-3); }
@media (max-width: 1200px) { .stats { grid-template-columns: repeat(3, minmax(0, 1fr)); } }
</style>
