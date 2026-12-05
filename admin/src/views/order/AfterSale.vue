<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Search, View, Check, Close, Box, Money } from '@element-plus/icons-vue'
import PageWrap from '../../components/PageWrap.vue'
import BaseDialog from '../../components/BaseDialog.vue'
import DataTable from '../../components/DataTable.vue'
import TableAction from '../../components/TableAction.vue'
import type { ColumnConfig } from '../../components/table.types'
import { DEFAULT_PAGE_SIZE } from '../../utils/constants'
import { adminAfterSaleAction, adminAfterSaleDetail, adminAfterSaleList } from '../../api'

interface AfterSaleRow {
  id: string
  afterSaleNo: string
  orderId: string
  orderNo: string
  orderStatus: string
  orderPayAmount: number
  orderRefundedAmount?: number
  orderItemId?: string
  itemName?: string
  itemSpec?: string
  itemQuantity?: number
  receiverName: string
  receiverPhone: string
  type: 'refund_only' | 'return_refund'
  reason: string
  description?: string
  amount: number
  status: string
  auditRemark?: string
  auditTime?: string
  returnTime?: string
  refundTime?: string
  createTime: string
}

const statusMap: Record<string, { label: string; type: 'warning' | 'primary' | 'success' | 'info' | 'danger' }> = {
  pending: { label: '待审核', type: 'warning' },
  approved: { label: '待退货', type: 'primary' },
  rejected: { label: '已拒绝', type: 'info' },
  returned: { label: '待退款', type: 'success' },
  refunded: { label: '已退款', type: 'info' }
}

const typeMap: Record<string, string> = { refund_only: '仅退款', return_refund: '退货退款' }
const columns: ColumnConfig[] = [
  { prop: 'afterSaleNo', label: '售后单号', minWidth: 190 },
  { prop: 'orderNo', label: '订单号', minWidth: 190 },
  { prop: 'itemName', label: '售后商品', minWidth: 180, slot: 'item' },
  { prop: 'type', label: '类型', width: 100, slot: 'type' },
  { prop: 'amount', label: '退款金额', width: 110, slot: 'amount', align: 'right' },
  { prop: 'receiverName', label: '买家', width: 150, slot: 'buyer' },
  { prop: 'status', label: '状态', width: 100, slot: 'status', align: 'center' },
  { prop: 'createTime', label: '申请时间', width: 180 },
  { label: '操作', width: 180, fixed: 'right', align: 'center', slot: 'actions' }
]
const reasonMap: Record<string, string> = {
  quality: '商品质量问题',
  wrong_item: '发错货 / 少件',
  not_as_described: '商品与描述不符',
  no_reason: '不想要了'
}

const loading = ref(false)
const rows = ref<AfterSaleRow[]>([])
const total = ref(0)
const page = ref(1)
const size = ref(DEFAULT_PAGE_SIZE)
const keyword = ref('')
const status = ref<string | undefined>(undefined)

const detailVisible = ref(false)
const detailLoading = ref(false)
const current = ref<AfterSaleRow | null>(null)

const yuan = (fen?: number) => `¥${((fen ?? 0) / 100).toFixed(2)}`
const statusOf = (value: string) => statusMap[value] ?? { label: value, type: 'info' as const }

async function load() {
  loading.value = true
  try {
    const data = await adminAfterSaleList({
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

async function openDetail(row: AfterSaleRow) {
  detailVisible.value = true
  detailLoading.value = true
  try {
    current.value = await adminAfterSaleDetail(row.id)
  } finally {
    detailLoading.value = false
  }
}

async function runAction(row: AfterSaleRow, action: 'approve' | 'reject' | 'receive' | 'refund') {
  const labels = { approve: '审核通过', reject: '审核拒绝', receive: '确认收到退货', refund: '登记已退款' }
  let remark: string | undefined
  try {
    if (action === 'reject') {
      const result = await ElMessageBox.prompt('请填写拒绝原因', labels[action], {
        inputPlaceholder: '会展示给买家',
        inputValidator: (value: string) => (value && value.trim() ? true : '拒绝原因不能为空')
      })
      remark = result.value
    } else {
      const tip = action === 'refund'
        ? '请确认已在微信商户平台完成退款，本操作只登记结果。'
        : `确定${labels[action]}吗？`
      await ElMessageBox.confirm(tip, labels[action], { type: 'warning' })
    }
  } catch {
    return
  }
  try {
    await adminAfterSaleAction(row.id, action, remark ? { remark } : {})
    ElMessage.success(`${labels[action]}成功`)
    load()
    if (detailVisible.value) current.value = await adminAfterSaleDetail(row.id)
  } catch (err) {
    ElMessage.error(err instanceof Error ? err.message : '操作失败')
  }
}

onMounted(load)
</script>

<template>
  <PageWrap title="售后管理">
    <div class="filters">
      <el-input v-model="keyword" placeholder="售后单号 / 订单号" clearable style="width: 240px" @keyup.enter="search" />
      <el-select v-model="status" placeholder="全部状态" clearable style="width: 140px">
        <el-option v-for="(item, key) in statusMap" :key="key" :label="item.label" :value="key" />
      </el-select>
      <el-button type="primary" :icon="Search" @click="search">查询</el-button>
      <el-button @click="reset">重置</el-button>
    </div>

    <DataTable v-model:page="page" v-model:size="size" :columns="columns" :data="rows" :loading="loading"
               :total="total" show-pager @change="load">
      <template #type="{ row }">{{ typeMap[row.type] }}</template>
      <template #item="{ row }">
        <template v-if="row.itemName">
          <div>{{ row.itemName }}</div>
          <div class="muted">{{ row.itemSpec || '-' }} × {{ row.itemQuantity }}</div>
        </template>
        <span v-else class="muted">整单</span>
      </template>
      <template #amount="{ row }">{{ yuan(row.amount) }}</template>
      <template #buyer="{ row }">
        <div>{{ row.receiverName || '-' }}</div>
        <div class="muted">{{ row.receiverPhone || '-' }}</div>
      </template>
      <template #status="{ row }">
        <el-tag :type="statusOf(row.status).type">{{ statusOf(row.status).label }}</el-tag>
      </template>
      <template #actions="{ row }">
        <TableAction name="详情" :icon="View" @click="openDetail(row)" />
        <TableAction v-if="row.status === 'pending'" name="通过" :icon="Check" type="success" @click="runAction(row, 'approve')" />
        <TableAction v-if="row.status === 'pending'" name="拒绝" :icon="Close" type="danger" @click="runAction(row, 'reject')" />
        <TableAction v-if="row.status === 'approved' && row.type === 'return_refund'" name="确认收货" :icon="Box"
                     type="warning" @click="runAction(row, 'receive')" />
        <TableAction v-if="(row.status === 'approved' && row.type === 'refund_only') || row.status === 'returned'"
                     name="登记退款" :icon="Money" type="success" @click="runAction(row, 'refund')" />
      </template>
    </DataTable>

    <BaseDialog v-model="detailVisible" title="售后详情" width="680px">
      <div v-loading="detailLoading">
        <template v-if="current">
          <el-descriptions :column="2" border>
            <el-descriptions-item label="售后单号">{{ current.afterSaleNo }}</el-descriptions-item>
            <el-descriptions-item label="状态">
              <el-tag :type="statusOf(current.status).type">{{ statusOf(current.status).label }}</el-tag>
            </el-descriptions-item>
            <el-descriptions-item label="订单号">{{ current.orderNo }}</el-descriptions-item>
            <el-descriptions-item label="订单状态">{{ current.orderStatus }}</el-descriptions-item>
            <el-descriptions-item label="售后类型">{{ typeMap[current.type] }}</el-descriptions-item>
            <el-descriptions-item label="售后商品">
              <template v-if="current.itemName">{{ current.itemName }}（{{ current.itemSpec || '-' }}）× {{ current.itemQuantity }}</template>
              <template v-else>整单</template>
            </el-descriptions-item>
            <el-descriptions-item label="退款金额">{{ yuan(current.amount) }}</el-descriptions-item>
            <el-descriptions-item label="订单累计已退">
              {{ yuan(current.orderRefundedAmount) }} / {{ yuan(current.orderPayAmount) }}
            </el-descriptions-item>
            <el-descriptions-item label="买家">{{ current.receiverName }}</el-descriptions-item>
            <el-descriptions-item label="电话">{{ current.receiverPhone }}</el-descriptions-item>
            <el-descriptions-item label="申请原因">{{ reasonMap[current.reason] || current.reason }}</el-descriptions-item>
            <el-descriptions-item label="申请时间">{{ current.createTime }}</el-descriptions-item>
            <el-descriptions-item label="问题描述" :span="2">{{ current.description || '无' }}</el-descriptions-item>
            <el-descriptions-item v-if="current.auditRemark" label="审核备注" :span="2">{{ current.auditRemark }}</el-descriptions-item>
          </el-descriptions>
        </template>
      </div>
      <template #footer>
        <el-button @click="detailVisible = false">关闭</el-button>
      </template>
    </BaseDialog>
  </PageWrap>
</template>

<style scoped>
.filters {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  margin-bottom: 14px;
}
.muted {
  font-size: 12px;
  color: var(--ui-text-3);
}
</style>
