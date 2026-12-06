<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Search, View, Van, CircleClose, Download, Refresh } from '@element-plus/icons-vue'
import PageWrap from '../../components/PageWrap.vue'
import TableAction from '../../components/TableAction.vue'
import { DEFAULT_PAGE_SIZE } from '../../utils/constants'
import { saveExcel } from '../../utils/download'
import {
  adminOrderClose,
  adminOrderDetail,
  adminOrderExport,
  adminOrderList,
  adminOrderRefreshTraces,
  adminOrderRemark,
  adminOrderShip,
  adminOrderTraces
} from '../../api'

interface OrderItem {
  goodsId: string
  skuId?: string
  name: string
  spec?: string
  cover: string
  price: number
  quantity: number
  payAmount?: number
  refundedAmount?: number
}

interface OrderRow {
  id: string
  orderNo: string
  userId: string
  status: string
  totalAmount: number
  discountAmount: number
  freightAmount?: number
  payAmount: number
  receiverName: string
  receiverPhone: string
  receiverAddress: string
  remark?: string
  adminRemark?: string
  transactionId?: string
  company?: string
  trackingNo?: string
  shipTime?: string
  shipRemark?: string
  createTime: string
  payTime?: string
  /** 支付方式文案，已支付才有 */
  payChannelText?: string
  closeTime?: string
  items: OrderItem[]
  refundedAmount?: number
}

const statusMap: Record<string, { label: string; type: 'warning' | 'primary' | 'success' | 'info' | 'danger' }> = {
  unpaid: { label: '待付款', type: 'warning' },
  paid: { label: '待发货', type: 'primary' },
  shipped: { label: '待收货', type: 'success' },
  completed: { label: '已完成', type: 'info' },
  closed: { label: '已关闭', type: 'info' }
}

const companies = ['顺丰速运', '京东物流', '中通快递', '圆通速递', '韵达快递', '邮政EMS', '其他']

const loading = ref(false)
const rows = ref<OrderRow[]>([])
const total = ref(0)
const page = ref(1)
const size = ref(DEFAULT_PAGE_SIZE)
const keyword = ref('')
const status = ref<string | undefined>(undefined)
const dateRange = ref<[string, string] | null>(null)

const detailVisible = ref(false)
const detailLoading = ref(false)
const currentOrder = ref<OrderRow | null>(null)

interface OrderTrace {
  state: string
  stateText: string
  context: string
  traceTime: string
}

const traces = ref<OrderTrace[]>([])
const traceLoading = ref(false)
const traceMessage = ref('')

const shipVisible = ref(false)
const shipping = ref(false)
const shipForm = ref({ id: '', company: companies[0], trackingNo: '', shipRemark: '' })

const yuan = (fen?: number) => `¥${((fen ?? 0) / 100).toFixed(2)}`
const statusOf = (value: string) => statusMap[value] ?? { label: value, type: 'info' as const }
const maskPhone = (phone?: string) => (phone ? phone.replace(/(\d{3})\d{4}(\d{4})/, '$1****$2') : '-')

async function load() {
  loading.value = true
  try {
    const data = await adminOrderList({
      page: page.value,
      size: size.value,
      keyword: keyword.value || undefined,
      status: status.value,
      startDate: dateRange.value?.[0],
      endDate: dateRange.value?.[1]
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
  dateRange.value = null
  search()
}

const exporting = ref(false)

async function exportExcel() {
  exporting.value = true
  try {
    await saveExcel(await adminOrderExport({
      keyword: keyword.value || undefined,
      status: status.value,
      startDate: dateRange.value?.[0],
      endDate: dateRange.value?.[1]
    }), '订单导出')
    ElMessage.success('导出完成')
  } finally {
    exporting.value = false
  }
}

async function openDetail(row: OrderRow) {
  detailVisible.value = true
  detailLoading.value = true
  traces.value = []
  traceMessage.value = ''
  try {
    currentOrder.value = await adminOrderDetail(row.id)
    // 详情先出来，轨迹慢一点不影响看单
    if (currentOrder.value?.trackingNo) loadTraces(row.id)
  } finally {
    detailLoading.value = false
  }
}

async function loadTraces(id: string) {
  traceLoading.value = true
  try {
    const data = await adminOrderTraces(id)
    traces.value = data.list || []
    traceMessage.value = data.message || ''
  } catch (err) {
    traceMessage.value = err instanceof Error ? err.message : '轨迹加载失败'
  } finally {
    traceLoading.value = false
  }
}

async function refreshTraces() {
  if (!currentOrder.value) return
  traceLoading.value = true
  try {
    const data = await adminOrderRefreshTraces(currentOrder.value.id)
    traces.value = data.list || []
    traceMessage.value = data.message || ''
    ElMessage.success(data.message || '轨迹已刷新')
  } catch (err) {
    traceMessage.value = err instanceof Error ? err.message : '刷新失败'
  } finally {
    traceLoading.value = false
  }
}

const timelineType = (state: string) => {
  if (state === 'signed') return 'success'
  if (state === 'problem') return 'danger'
  if (state === 'delivering') return 'warning'
  return 'primary'
}

function openShip(row: OrderRow) {
  if (row.status !== 'paid') {
    ElMessage.warning('仅待发货订单可发货')
    return
  }
  shipForm.value = { id: row.id, company: companies[0], trackingNo: '', shipRemark: '' }
  shipVisible.value = true
}

async function submitShip() {
  if (!shipForm.value.trackingNo.trim()) {
    ElMessage.warning('请填写物流单号')
    return
  }
  shipping.value = true
  try {
    await adminOrderShip(shipForm.value.id, {
      company: shipForm.value.company,
      trackingNo: shipForm.value.trackingNo.trim(),
      shipRemark: shipForm.value.shipRemark.trim() || undefined
    })
    ElMessage.success('发货成功')
    shipVisible.value = false
    load()
  } catch (err) {
    ElMessage.error(err instanceof Error ? err.message : '发货失败')
  } finally {
    shipping.value = false
  }
}

async function closeOrder(row: OrderRow) {
  const ok = await ElMessageBox.confirm(
    '关闭后会释放库存和优惠券，且无法恢复。确定关闭该待付款订单吗？',
    '关闭订单',
    { type: 'warning' }
  ).then(() => true).catch(() => false)
  if (!ok) return
  await adminOrderClose(row.id)
  ElMessage.success('订单已关闭')
  await load()
  if (currentOrder.value?.id === row.id) currentOrder.value = await adminOrderDetail(row.id)
}

async function saveRemark() {
  if (!currentOrder.value) return
  await adminOrderRemark(currentOrder.value.id, { adminRemark: currentOrder.value.adminRemark || '' })
  ElMessage.success('备注已保存')
  await load()
}

onMounted(load)
</script>

<template>
  <PageWrap title="订单管理">
    <div class="filters">
      <el-input v-model="keyword" placeholder="订单号 / 收货人 / 手机号" clearable style="width: 240px" @keyup.enter="search" />
      <el-select v-model="status" placeholder="全部状态" clearable style="width: 140px">
        <el-option v-for="(item, key) in statusMap" :key="key" :label="item.label" :value="key" />
      </el-select>
      <el-date-picker
        v-model="dateRange"
        type="daterange"
        value-format="YYYY-MM-DD"
        start-placeholder="下单开始"
        end-placeholder="下单结束"
        style="width: 260px"
      />
      <el-button type="primary" :icon="Search" @click="search">查询</el-button>
      <el-button @click="reset">重置</el-button>
      <el-button :icon="Download" :loading="exporting" @click="exportExcel">导出 Excel</el-button>
    </div>

    <el-table v-loading="loading" :data="rows" border stripe>
      <el-table-column prop="orderNo" label="订单号" min-width="180" />
      <el-table-column label="商品" min-width="240">
        <template #default="{ row }">
          <div class="goods-cell">
            <el-image v-if="row.items?.[0]?.cover" :src="row.items[0].cover" fit="cover" class="goods-cover" />
            <div class="goods-text">
              <div class="goods-name">{{ row.items?.[0]?.name || '-' }}</div>
              <div class="goods-sub">共 {{ row.items?.reduce((sum, i) => sum + i.quantity, 0) || 0 }} 件</div>
            </div>
          </div>
        </template>
      </el-table-column>
      <el-table-column label="收货人" width="170">
        <template #default="{ row }">
          <div>{{ row.receiverName || '-' }}</div>
          <div class="muted">{{ maskPhone(row.receiverPhone) }}</div>
        </template>
      </el-table-column>
      <el-table-column label="实付" width="120">
        <template #default="{ row }">{{ yuan(row.payAmount) }}</template>
      </el-table-column>
      <el-table-column label="状态" width="100">
        <template #default="{ row }">
          <el-tag :type="statusOf(row.status).type">{{ statusOf(row.status).label }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="createTime" label="下单时间" width="180" />
      <el-table-column label="操作" width="110" fixed="right" align="center">
        <template #default="{ row }">
          <TableAction name="订单详情" :icon="View" @click="openDetail(row)" />
          <TableAction v-if="row.status === 'paid'" name="发货" :icon="Van" type="success" @click="openShip(row)" />
          <TableAction v-if="row.status === 'unpaid'" name="关闭订单" :icon="CircleClose" type="danger" @click="closeOrder(row)" />
        </template>
      </el-table-column>
    </el-table>

    <div class="pager">
      <el-pagination
        v-model:current-page="page"
        v-model:page-size="size"
        :page-sizes="[10, 20, 50]"
        :total="total"
        layout="total, sizes, prev, pager, next"
        @size-change="search"
        @current-change="load"
      />
    </div>

    <el-dialog v-model="detailVisible" title="订单详情" width="760px">
      <div v-loading="detailLoading">
        <template v-if="currentOrder">
          <el-descriptions :column="2" border>
            <el-descriptions-item label="订单号">{{ currentOrder.orderNo }}</el-descriptions-item>
            <el-descriptions-item label="状态">
              <el-tag :type="statusOf(currentOrder.status).type">{{ statusOf(currentOrder.status).label }}</el-tag>
            </el-descriptions-item>
            <el-descriptions-item label="收货人">{{ currentOrder.receiverName }}</el-descriptions-item>
            <el-descriptions-item label="电话">{{ currentOrder.receiverPhone }}</el-descriptions-item>
            <el-descriptions-item label="地址" :span="2">{{ currentOrder.receiverAddress }}</el-descriptions-item>
            <el-descriptions-item label="买家备注" :span="2">{{ currentOrder.remark || '无' }}</el-descriptions-item>
            <el-descriptions-item label="后台备注" :span="2">
              <el-input v-model="currentOrder.adminRemark" maxlength="255" placeholder="内部备注，用户不可见">
                <template #append><el-button @click="saveRemark">保存</el-button></template>
              </el-input>
            </el-descriptions-item>
            <el-descriptions-item label="下单时间">{{ currentOrder.createTime }}</el-descriptions-item>
            <el-descriptions-item label="支付时间">{{ currentOrder.payTime || '-' }}</el-descriptions-item>
            <el-descriptions-item label="支付方式">{{ currentOrder.payChannelText || '-' }}</el-descriptions-item>
            <el-descriptions-item label="支付交易号" :span="2">{{ currentOrder.transactionId || '-' }}</el-descriptions-item>
            <el-descriptions-item v-if="currentOrder.company" label="物流" :span="2">
              {{ currentOrder.company }}　{{ currentOrder.trackingNo }}　{{ currentOrder.shipTime }}
            </el-descriptions-item>
          </el-descriptions>

          <el-table :data="currentOrder.items" border size="small" class="detail-table">
            <el-table-column prop="name" label="商品" min-width="200" />
            <el-table-column prop="spec" label="规格" width="140" />
            <el-table-column label="单价" width="110">
              <template #default="{ row }">{{ yuan(row.price) }}</template>
            </el-table-column>
            <el-table-column prop="quantity" label="数量" width="80" />
            <el-table-column label="实付" width="110" align="right">
              <template #default="{ row }">{{ yuan(row.payAmount ?? row.price * row.quantity) }}</template>
            </el-table-column>
            <el-table-column label="已退" width="110" align="right">
              <template #default="{ row }">{{ yuan(row.refundedAmount) }}</template>
            </el-table-column>
          </el-table>

          <div class="amounts">
            <span>商品总额 {{ yuan(currentOrder.totalAmount) }}</span>
            <span>优惠 {{ yuan(currentOrder.discountAmount) }}</span>
            <span>运费 {{ yuan(currentOrder.freightAmount) }}</span>
            <span class="pay">实付 {{ yuan(currentOrder.payAmount) }}</span>
            <span v-if="currentOrder.refundedAmount">已退 {{ yuan(currentOrder.refundedAmount) }}</span>
          </div>

          <div v-if="currentOrder.trackingNo" class="trace-panel">
            <div class="trace-head">
              <span class="trace-title">物流轨迹</span>
              <el-button size="small" :icon="Refresh" :loading="traceLoading" @click="refreshTraces">刷新轨迹</el-button>
            </div>
            <el-timeline v-if="traces.length" class="trace-list">
              <el-timeline-item
                v-for="(trace, index) in traces"
                :key="`${trace.traceTime}-${index}`"
                :timestamp="trace.traceTime"
                :type="timelineType(trace.state)"
                :hollow="index !== 0"
              >
                {{ trace.context }}
              </el-timeline-item>
            </el-timeline>
            <div v-else class="muted trace-empty">{{ traceMessage || '暂无轨迹' }}</div>
          </div>
        </template>
      </div>
      <template #footer>
        <el-button @click="detailVisible = false">关闭</el-button>
        <el-button v-if="currentOrder?.status === 'paid'" type="primary" @click="openShip(currentOrder)">去发货</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="shipVisible" title="订单发货" width="460px">
      <el-form label-width="90px">
        <el-form-item label="物流公司" required>
          <el-select v-model="shipForm.company" style="width: 100%">
            <el-option v-for="item in companies" :key="item" :label="item" :value="item" />
          </el-select>
        </el-form-item>
        <el-form-item label="物流单号" required>
          <el-input v-model="shipForm.trackingNo" maxlength="32" placeholder="6-32 位字母或数字" />
        </el-form-item>
        <el-form-item label="发货备注">
          <el-input v-model="shipForm.shipRemark" type="textarea" :rows="2" maxlength="255" placeholder="选填" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="shipVisible = false">取消</el-button>
        <el-button type="primary" :loading="shipping" @click="submitShip">确认发货</el-button>
      </template>
    </el-dialog>
  </PageWrap>
</template>

<style scoped>
.filters {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  margin-bottom: 14px;
}
.goods-cell {
  display: flex;
  align-items: center;
  gap: 10px;
}
.goods-cover {
  width: 44px;
  height: 44px;
  border-radius: 6px;
  flex: none;
}
.goods-name {
  font-size: 13px;
  color: var(--ui-text-1);
  line-height: 18px;
}
.goods-sub,
.muted {
  font-size: 12px;
  color: var(--ui-text-3);
}
.pager {
  display: flex;
  justify-content: flex-end;
  margin-top: 14px;
}
.detail-table {
  margin-top: 16px;
}
.amounts {
  display: flex;
  justify-content: flex-end;
  gap: 24px;
  margin-top: 14px;
  font-size: 13px;
  color: var(--ui-text-2);
}
.amounts .pay {
  color: var(--ui-danger, #f56c6c);
  font-weight: 600;
}
.trace-panel {
  margin-top: 18px;
  padding-top: 14px;
  border-top: 1px solid var(--ui-border, #ebeef5);
}
.trace-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 10px;
}
.trace-title {
  font-size: 14px;
  font-weight: 600;
  color: var(--ui-text-1);
}
.trace-list {
  padding-left: 2px;
}
.trace-empty {
  padding: 8px 0;
}
</style>
