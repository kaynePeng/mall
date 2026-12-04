<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { Refresh, Wallet, RefreshLeft, Van, Bell, UserFilled, Goods } from '@element-plus/icons-vue'
import PageWrap from '../../components/PageWrap.vue'
import DataTable from '../../components/DataTable.vue'
import type { ColumnConfig } from '../../components/table.types'
import { adminDashboard } from '../../api'

interface OrderRow {
  id: string
  orderNo: string
  status: string
  payAmount: number
  receiverName?: string
  createTime: string
}

interface AfterSaleRow {
  id: string
  afterSaleNo: string
  orderNo?: string
  type: string
  amount: number
  status: string
  createTime: string
}

interface DashboardData {
  todayOrderCount: number
  todayAmount: number
  pendingShipCount: number
  pendingAfterSaleCount: number
  todayRefundAmount: number
  todayRefundCount: number
  totalRefundAmount: number
  recentAfterSales: AfterSaleRow[]
  memberCount: number
  goodsCount: number
  trend: { date: string; orderCount: number; amount: number }[]
  recentOrders: OrderRow[]
}

const data = ref<DashboardData | null>(null)
const loading = ref(false)
const updatedAt = ref('')
const todayText = new Date().toLocaleDateString('zh-CN', { year: 'numeric', month: 'long', day: 'numeric', weekday: 'long' })
const yuan = (fen?: number) => `¥${((fen ?? 0) / 100).toFixed(2)}`
const statusText: Record<string, string> = {
  unpaid: '待付款', paid: '待发货', shipped: '待收货', completed: '已完成', closed: '已关闭'
}
const afterSaleTypeText: Record<string, string> = {
  refund_only: '仅退款', return_refund: '退货退款'
}
const afterSaleStatusText: Record<string, string> = {
  pending: '待审核', approved: '已通过', rejected: '已拒绝', returned: '已退货', refunded: '已退款'
}
const afterSaleStatusType: Record<string, 'primary' | 'success' | 'warning' | 'danger' | 'info'> = {
  pending: 'warning', approved: 'primary', rejected: 'info', returned: 'warning', refunded: 'success'
}
const maxAmount = computed(() => Math.max(1, ...(data.value?.trend || []).map((i) => i.amount)))
const hasTrend = computed(() => (data.value?.trend || []).some((i) => i.amount > 0))
const weekAmount = computed(() => (data.value?.trend || []).reduce((sum, i) => sum + i.amount, 0))
const weekOrderCount = computed(() => (data.value?.trend || []).reduce((sum, i) => sum + i.orderCount, 0))
const columns: ColumnConfig[] = [
  { prop: 'orderNo', label: '订单号', minWidth: 190 },
  { prop: 'receiverName', label: '收货人', width: 110 },
  { prop: 'payAmount', label: '实付', width: 110, slot: 'amount' },
  { prop: 'status', label: '状态', width: 100, slot: 'status' },
  { prop: 'createTime', label: '下单时间', minWidth: 170 }
]
const afterSaleColumns: ColumnConfig[] = [
  { prop: 'afterSaleNo', label: '售后单号', minWidth: 190 },
  { prop: 'orderNo', label: '订单号', minWidth: 190 },
  { prop: 'type', label: '类型', width: 110, slot: 'type' },
  { prop: 'amount', label: '退款金额', width: 110, slot: 'amount' },
  { prop: 'status', label: '状态', width: 100, slot: 'status' },
  { prop: 'createTime', label: '申请时间', minWidth: 170 }
]

async function load() {
  loading.value = true
  try {
    data.value = await adminDashboard()
    updatedAt.value = new Date().toLocaleTimeString('zh-CN', { hour: '2-digit', minute: '2-digit' })
  } finally {
    loading.value = false
  }
}

onMounted(load)
</script>

<template>
  <PageWrap>
    <template #header>
      <div class="page-head">
        <div class="page-head__main">
          <span class="page-title">经营看板</span>
          <span class="page-head__sub">{{ todayText }} · 实时经营概览</span>
        </div>
        <div class="page-head__actions">
          <span v-if="updatedAt" class="updated-at">更新于 {{ updatedAt }}</span>
          <el-button :icon="Refresh" :loading="loading" @click="load">刷新</el-button>
        </div>
      </div>
    </template>

    <div v-if="data" class="stats">
      <div class="stat stat--brand">
        <div class="stat__top">
          <span class="stat__label">今日销售额</span>
          <span class="stat__icon"><el-icon><Wallet /></el-icon></span>
        </div>
        <div class="stat__value">{{ yuan(data.todayAmount) }}</div>
        <div class="stat__sub">今日支付 {{ data.todayOrderCount }} 单</div>
      </div>
      <div class="stat stat--refund">
        <div class="stat__top">
          <span class="stat__label">今日退款</span>
          <span class="stat__icon"><el-icon><RefreshLeft /></el-icon></span>
        </div>
        <div class="stat__value">{{ yuan(data.todayRefundAmount) }}</div>
        <div class="stat__sub">今日退款 {{ data.todayRefundCount ?? 0 }} 笔</div>
      </div>
      <div class="stat stat--ship">
        <div class="stat__top">
          <span class="stat__label">待发货订单</span>
          <span class="stat__icon"><el-icon><Van /></el-icon></span>
        </div>
        <div class="stat__value">{{ data.pendingShipCount }}</div>
        <div class="stat__sub">付款后等待出库</div>
      </div>
      <div class="stat stat--after">
        <div class="stat__top">
          <span class="stat__label">待处理售后</span>
          <span class="stat__icon"><el-icon><Bell /></el-icon></span>
        </div>
        <div class="stat__value">{{ data.pendingAfterSaleCount }}</div>
        <div class="stat__sub">需要审核的申请</div>
      </div>
      <div class="stat stat--member">
        <div class="stat__top">
          <span class="stat__label">会员总数</span>
          <span class="stat__icon"><el-icon><UserFilled /></el-icon></span>
        </div>
        <div class="stat__value">{{ data.memberCount }}</div>
        <div class="stat__sub">累计注册用户</div>
      </div>
      <div class="stat stat--goods">
        <div class="stat__top">
          <span class="stat__label">在售商品</span>
          <span class="stat__icon"><el-icon><Goods /></el-icon></span>
        </div>
        <div class="stat__value">{{ data.goodsCount }}</div>
        <div class="stat__sub">当前上架数量</div>
      </div>
    </div>

    <div v-if="data" class="panel panel--chart">
      <div class="panel__head">
        <div>
          <div class="panel__title">近 7 日销售趋势</div>
          <div class="panel__hint">按支付时间统计，金额为实付口径</div>
        </div>
        <div class="chart-summary">
          <div class="chart-summary__item">
            <span>7 日销售额</span>
            <b>{{ yuan(weekAmount) }}</b>
          </div>
          <div class="chart-summary__item">
            <span>支付订单</span>
            <b>{{ weekOrderCount }} 单</b>
          </div>
        </div>
      </div>
      <div v-if="hasTrend" class="chart">
        <div v-for="item in data.trend" :key="item.date" class="chart__col">
          <div class="chart__amount">{{ item.amount ? yuan(item.amount) : '' }}</div>
          <div class="chart__bar-wrap">
            <div class="chart__bar" :style="{ height: `${Math.max(4, (item.amount / maxAmount) * 100)}%` }">
              <span class="chart__bar-tip">{{ yuan(item.amount) }} · {{ item.orderCount }} 单</span>
            </div>
          </div>
          <div class="chart__date">{{ item.date.slice(5) }}</div>
          <div class="chart__count">{{ item.orderCount }} 单</div>
        </div>
      </div>
      <el-empty v-else description="近 7 日还没有支付订单" :image-size="72" />
    </div>

    <div v-if="data" class="panel panel--refund">
      <div class="panel__head">
        <div>
          <div class="panel__title">退货与退款</div>
          <div class="panel__hint">售后处理进度与退款资金概览</div>
        </div>
        <el-tag v-if="data.pendingAfterSaleCount" type="warning" effect="light" round>
          {{ data.pendingAfterSaleCount }} 笔待处理
        </el-tag>
        <el-tag v-else type="success" effect="light" round>暂无待办</el-tag>
      </div>
      <div class="refund-metrics">
        <div class="refund-metric">
          <div class="refund-metric__icon"><el-icon><RefreshLeft /></el-icon></div>
          <div>
            <div class="refund-metric__value">{{ data.todayRefundCount ?? 0 }}</div>
            <div class="refund-metric__label">今日退款笔数</div>
          </div>
        </div>
        <div class="refund-metric">
          <div class="refund-metric__icon"><el-icon><Wallet /></el-icon></div>
          <div>
            <div class="refund-metric__value">{{ yuan(data.totalRefundAmount) }}</div>
            <div class="refund-metric__label">累计退款金额</div>
          </div>
        </div>
        <div class="refund-metric">
          <div class="refund-metric__icon"><el-icon><Bell /></el-icon></div>
          <div>
            <div class="refund-metric__value">{{ data.pendingAfterSaleCount }}</div>
            <div class="refund-metric__label">待处理售后</div>
          </div>
        </div>
      </div>
      <DataTable :columns="afterSaleColumns" :data="data.recentAfterSales || []" :loading="loading" :show-pager="false">
        <template #type="{ row }">{{ afterSaleTypeText[row.type] || row.type }}</template>
        <template #amount="{ row }">{{ yuan(row.amount) }}</template>
        <template #status="{ row }">
          <el-tag size="small" :type="afterSaleStatusType[row.status] || 'info'" effect="plain">
            {{ afterSaleStatusText[row.status] || row.status }}
          </el-tag>
        </template>
      </DataTable>
    </div>

    <div v-if="data" class="panel">
      <div class="panel__head">
        <div>
          <div class="panel__title">最新订单</div>
          <div class="panel__hint">最近产生的订单记录</div>
        </div>
      </div>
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
.page-head { display: flex; align-items: center; justify-content: space-between; gap: 16px; width: 100%; }
.page-head__main { display: flex; align-items: baseline; gap: 10px; min-width: 0; }
.page-title { font-size: 17px; font-weight: 600; color: var(--ui-text-1); white-space: nowrap; }
.page-head__sub { font-size: 12px; font-weight: 400; color: var(--ui-text-3); }
.page-head__actions { display: flex; align-items: center; gap: 12px; }
.updated-at { font-size: 12px; color: var(--ui-text-3); white-space: nowrap; }

.stats { display: grid; grid-template-columns: repeat(6, minmax(0, 1fr)); gap: 14px; margin-bottom: 16px; }
.stat {
  position: relative; overflow: hidden; display: flex; flex-direction: column;
  background: var(--ui-card); border: 1px solid var(--ui-border); border-radius: 12px;
  padding: 16px 18px 14px; box-shadow: var(--ui-shadow-card);
  transition: transform .18s ease, box-shadow .18s ease;
}
.stat:hover { transform: translateY(-2px); box-shadow: var(--ui-shadow-lift); }
.stat__top { display: flex; align-items: center; justify-content: space-between; gap: 8px; }
.stat__label { font-size: 13px; color: var(--ui-text-2); }
.stat__icon {
  display: grid; place-items: center; width: 32px; height: 32px; border-radius: 9px;
  font-size: 17px; flex: none;
}
.stat__value { margin: 14px 0 4px; font-size: 26px; line-height: 1.15; font-weight: 700; letter-spacing: -.5px; font-variant-numeric: tabular-nums; color: var(--ui-text-1); }
.stat__sub { font-size: 12px; color: var(--ui-text-3); }

.stat--refund .stat__icon { color: var(--ui-danger); background: var(--ui-danger-weak); }
.stat--ship .stat__icon { color: var(--ui-orange); background: var(--ui-orange-weak); }
.stat--after .stat__icon { color: var(--ui-purple); background: var(--ui-purple-weak); }
.stat--member .stat__icon { color: var(--ui-cyan); background: var(--ui-cyan-weak); }
.stat--goods .stat__icon { color: var(--ui-success); background: var(--ui-success-weak); }

.stat--brand { border: 0; color: #fff; background: linear-gradient(135deg, var(--el-color-primary) 0%, var(--el-color-primary-light-3) 100%); box-shadow: 0 8px 20px -8px color-mix(in srgb, var(--el-color-primary) 70%, transparent); }
.stat--brand::before,
.stat--brand::after { content: ""; position: absolute; border-radius: 50%; background: rgba(255, 255, 255, .12); pointer-events: none; }
.stat--brand::before { width: 128px; height: 128px; right: -34px; top: -48px; }
.stat--brand::after { width: 58px; height: 58px; right: 34px; bottom: -26px; }
.stat--brand .stat__label { color: rgba(255, 255, 255, .78); }
.stat--brand .stat__value { color: #fff; }
.stat--brand .stat__sub { color: rgba(255, 255, 255, .7); }
.stat--brand .stat__icon { color: #fff; background: rgba(255, 255, 255, .18); }
.stat--brand > * { position: relative; z-index: 1; }

.panel {
  position: relative; background: var(--ui-card); border: 1px solid var(--ui-border); border-radius: 12px;
  padding: 18px 20px; margin-bottom: 16px; box-shadow: var(--ui-shadow-card);
}
.panel__head { display: flex; align-items: flex-start; justify-content: space-between; gap: 16px; margin-bottom: 16px; }
.panel__title { display: flex; align-items: center; gap: 8px; font-size: 15px; font-weight: 600; color: var(--ui-text-1); }
.panel__title::before { content: ""; width: 3px; height: 15px; border-radius: 2px; background: var(--el-color-primary); }
.panel__hint { margin: 5px 0 0 11px; font-size: 12px; color: var(--ui-text-3); }

.panel--chart { background: linear-gradient(180deg, var(--ui-card) 0%, #f8fbff 100%); }
.chart-summary { display: flex; align-items: center; gap: 24px; flex: none; }
.chart-summary__item { display: flex; flex-direction: column; gap: 4px; text-align: right; }
.chart-summary__item span { font-size: 12px; color: var(--ui-text-3); }
.chart-summary__item b { font-size: 17px; font-weight: 700; color: var(--ui-text-1); font-variant-numeric: tabular-nums; }

.chart { display: flex; align-items: flex-end; gap: 18px; height: 230px; padding: 0 6px; }
.chart__col { flex: 1; display: flex; flex-direction: column; align-items: center; height: 100%; min-width: 0; }
.chart__amount { height: 18px; font-size: 11px; color: var(--ui-text-2); white-space: nowrap; }
.chart__bar-wrap {
  position: relative; flex: 1; width: 100%; display: flex; align-items: flex-end; justify-content: center;
  padding-top: 6px;
  background-image: linear-gradient(to top, var(--ui-border) 1px, transparent 1px);
  background-size: 100% 48px; background-position: bottom;
}
.chart__bar {
  position: relative; width: min(46px, 58%); min-height: 4px; border-radius: 7px 7px 2px 2px;
  background: linear-gradient(180deg, var(--el-color-primary-light-3) 0%, var(--el-color-primary) 100%);
  box-shadow: 0 4px 10px -4px color-mix(in srgb, var(--el-color-primary) 65%, transparent);
  transition: filter .18s ease, transform .18s ease;
}
.chart__col:hover .chart__bar { filter: saturate(1.2) brightness(1.06); transform: scaleX(1.04); transform-origin: bottom; }
.chart__bar-tip {
  position: absolute; left: 50%; bottom: calc(100% + 8px); transform: translateX(-50%) translateY(4px);
  padding: 5px 8px; border-radius: 6px; background: #fff; border: 1px solid var(--ui-border);
  box-shadow: 0 4px 12px rgba(15, 23, 42, .12); color: var(--ui-text-1);
  font-size: 11px; white-space: nowrap; opacity: 0; pointer-events: none; transition: opacity .16s ease, transform .16s ease;
}
.chart__col:hover .chart__bar-tip { opacity: 1; transform: translateX(-50%) translateY(0); }
.chart__date { margin-top: 9px; font-size: 12px; color: var(--ui-text-2); }
.chart__count { margin-top: 2px; font-size: 11px; color: var(--ui-text-3); }

.panel--refund .panel__head { align-items: center; }
.refund-metrics {
  display: grid; grid-template-columns: repeat(3, minmax(0, 1fr)); gap: 12px;
  padding-bottom: 16px; margin-bottom: 14px; border-bottom: 1px dashed var(--ui-border);
}
.refund-metric { display: flex; align-items: center; gap: 12px; min-width: 0; padding: 12px 14px; background: #f8fafc; border: 1px solid var(--ui-border); border-radius: 10px; }
.refund-metric__icon { display: grid; place-items: center; width: 36px; height: 36px; flex: none; border-radius: 10px; font-size: 18px; }
.refund-metric:nth-child(1) .refund-metric__icon { color: var(--ui-danger); background: var(--ui-danger-weak); }
.refund-metric:nth-child(2) .refund-metric__icon { color: var(--ui-orange); background: var(--ui-orange-weak); }
.refund-metric:nth-child(3) .refund-metric__icon { color: var(--ui-purple); background: var(--ui-purple-weak); }
.refund-metric__value { font-size: 20px; line-height: 1.2; font-weight: 700; color: var(--ui-text-1); font-variant-numeric: tabular-nums; }
.refund-metric__label { margin-top: 3px; font-size: 12px; color: var(--ui-text-3); }

@media (max-width: 1500px) {
  .stats { grid-template-columns: repeat(3, minmax(0, 1fr)); }
}
@media (max-width: 900px) {
  .stats { grid-template-columns: repeat(2, minmax(0, 1fr)); }
  .page-head__sub, .updated-at { display: none; }
  .chart-summary { gap: 14px; }
  .refund-metrics { grid-template-columns: 1fr; }
}
</style>
