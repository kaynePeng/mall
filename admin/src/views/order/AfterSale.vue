<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Search, View, Check, Close, Box, Money, Van, Download, Refresh } from '@element-plus/icons-vue'
import PageWrap from '../../components/PageWrap.vue'
import BaseDialog from '../../components/BaseDialog.vue'
import DataTable from '../../components/DataTable.vue'
import TableAction from '../../components/TableAction.vue'
import type { ColumnConfig } from '../../components/table.types'
import { DEFAULT_PAGE_SIZE } from '../../utils/constants'
import { saveExcel } from '../../utils/download'
import { adminAfterSaleAction, adminAfterSaleDetail, adminAfterSaleExport, adminAfterSaleList } from '../../api'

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
  type: 'refund_only' | 'return_refund' | 'exchange'
  reason: string
  description?: string
  /** 凭证图，逗号分隔 */
  images?: string
  amount: number
  actualAmount?: number
  refundableAmount?: number
  orderWaivedAmount?: number
  status: string
  auditRemark?: string
  auditTime?: string
  returnTime?: string
  refundTime?: string
  refundNo?: string
  refundId?: string
  exchangeCompany?: string
  exchangeTrackingNo?: string
  exchangeShipTime?: string
  createTime: string
}

const statusMap: Record<string, { label: string; type: 'warning' | 'primary' | 'success' | 'info' | 'danger' }> = {
  pending: { label: '待审核', type: 'warning' },
  approved: { label: '待退货', type: 'primary' },
  rejected: { label: '已拒绝', type: 'info' },
  returned: { label: '待处理', type: 'success' },
  refunding: { label: '退款中', type: 'warning' },
  refunded: { label: '已退款', type: 'info' },
  exchanged: { label: '已换货发出', type: 'success' }
}

const typeMap: Record<string, string> = { refund_only: '仅退款', return_refund: '退货退款', exchange: '换货' }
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

const companies = ['顺丰速运', '京东物流', '中通快递', '圆通速递', '韵达快递', '邮政EMS', '其他']
const shipVisible = ref(false)
const shipping = ref(false)
const shipForm = ref({ id: '', company: companies[0], trackingNo: '', remark: '' })

const statusLabel = (row: AfterSaleRow) => {
  const item = statusOf(row.status)
  if (row.status === 'returned') return row.type === 'exchange' ? '待换货发出' : '待退款'
  if (row.status === 'approved') return row.type === 'exchange' ? '待买家寄回' : '待退货'
  if (row.status === 'refunding') return '退款中'
  return item.label
}

/** 退款方式：wx 原路退回微信 / offline 线下已退只登记；金额可改小，差额记为运营减免 */
const refundVisible = ref(false)
const refunding = ref(false)
const refundForm = ref({ id: '', mode: 'wx' as 'wx' | 'offline', remark: '', payable: 0, amountYuan: '' })

function openRefund(row: AfterSaleRow) {
  const payable = row.refundableAmount ?? row.amount ?? 0
  refundForm.value = { id: row.id, mode: 'wx', remark: '', payable, amountYuan: (payable / 100).toFixed(2) }
  refundVisible.value = true
}

/** 输入框里的元换算成分；非法输入按 0 处理，交给下面的校验拦 */
const refundFen = () => Math.round(Number(refundForm.value.amountYuan) * 100) || 0
const waivedFen = () => Math.max(0, refundForm.value.payable - refundFen())

async function submitRefund() {
  const fen = refundFen()
  if (fen <= 0 || fen > refundForm.value.payable) {
    ElMessage.warning(`实退金额需在 0.01 到 ${yuan(refundForm.value.payable)} 之间`)
    return
  }
  if (fen < refundForm.value.payable && !refundForm.value.remark.trim()) {
    ElMessage.warning('改小退款金额必须填写原因，会写进审核备注')
    return
  }
  refunding.value = true
  try {
    await adminAfterSaleAction(refundForm.value.id, 'refund', {
      remark: refundForm.value.remark.trim() || undefined,
      offline: refundForm.value.mode === 'offline',
      // 全额时传空，让服务端按它自己的口径算，避免前端算出的应退和规则漂移
      amount: fen < refundForm.value.payable ? fen : undefined
    })
    ElMessage.success(refundForm.value.mode === 'offline' ? '已登记退款' : '已提交微信退款')
    refundVisible.value = false
    load()
    if (detailVisible.value && current.value) current.value = await adminAfterSaleDetail(current.value.id)
  } catch (err) {
    ElMessage.error(err instanceof Error ? err.message : '退款失败')
  } finally {
    refunding.value = false
  }
}

/** 退款回调没到时的兜底：主动查微信退款单，成功即结算，失败退回可重试 */
const queryingId = ref('')

async function queryRefund(row: AfterSaleRow) {
  queryingId.value = row.id
  try {
    const data = await adminAfterSaleAction(row.id, 'refund-query', {})
    const tips: Record<string, string> = {
      refunded: '微信已退款，本地已结算',
      approved: '微信退款失败，已退回可重新发起',
      returned: '微信退款失败，已退回可重新发起',
      refunding: '微信仍在处理中，稍后再查'
    }
    ElMessage.success(tips[data?.status] || '已刷新退款状态')
    load()
    if (detailVisible.value && current.value) current.value = await adminAfterSaleDetail(current.value.id)
  } catch (err) {
    ElMessage.error(err instanceof Error ? err.message : '查询失败')
  } finally {
    queryingId.value = ''
  }
}

function openShip(row: AfterSaleRow) {
  shipForm.value = { id: row.id, company: companies[0], trackingNo: '', remark: '' }
  shipVisible.value = true
}

async function submitShip() {
  if (!shipForm.value.trackingNo.trim()) {
    ElMessage.warning('请填写物流单号')
    return
  }
  shipping.value = true
  try {
    await adminAfterSaleAction(shipForm.value.id, 'exchange-ship', {
      company: shipForm.value.company,
      trackingNo: shipForm.value.trackingNo.trim(),
      remark: shipForm.value.remark.trim() || undefined
    })
    ElMessage.success('换货已发出')
    shipVisible.value = false
    load()
    if (detailVisible.value && current.value) current.value = await adminAfterSaleDetail(current.value.id)
  } catch (err) {
    ElMessage.error(err instanceof Error ? err.message : '操作失败')
  } finally {
    shipping.value = false
  }
}

const yuan = (fen?: number) => `¥${((fen ?? 0) / 100).toFixed(2)}`
const statusOf = (value: string) => statusMap[value] ?? { label: value, type: 'info' as const }
const imageList = (value?: string) => (value || '').split(',').map((s) => s.trim()).filter(Boolean)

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

const exporting = ref(false)

async function exportExcel() {
  exporting.value = true
  try {
    await saveExcel(await adminAfterSaleExport({
      keyword: keyword.value || undefined,
      status: status.value
    }), '售后导出')
    ElMessage.success('导出完成')
  } finally {
    exporting.value = false
  }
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

async function runAction(row: AfterSaleRow, action: 'approve' | 'reject' | 'receive') {
  const labels = { approve: '审核通过', reject: '审核拒绝', receive: '确认收到退货' }
  let remark: string | undefined
  try {
    if (action === 'reject') {
      const result = await ElMessageBox.prompt('请填写拒绝原因', labels[action], {
        inputPlaceholder: '会展示给买家',
        inputValidator: (value: string) => (value && value.trim() ? true : '拒绝原因不能为空')
      })
      remark = result.value
    } else {
      await ElMessageBox.confirm(`确定${labels[action]}吗？`, labels[action], { type: 'warning' })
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
      <el-button :icon="Download" :loading="exporting" @click="exportExcel">导出 Excel</el-button>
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
      <template #amount="{ row }">{{ row.type === 'exchange' ? '—' : yuan(row.amount) }}</template>
      <template #buyer="{ row }">
        <div>{{ row.receiverName || '-' }}</div>
        <div class="muted">{{ row.receiverPhone || '-' }}</div>
      </template>
      <template #status="{ row }">
        <el-tag :type="statusOf(row.status).type">{{ statusLabel(row) }}</el-tag>
      </template>
      <template #actions="{ row }">
        <TableAction name="详情" :icon="View" @click="openDetail(row)" />
        <TableAction v-if="row.status === 'pending'" name="通过" :icon="Check" type="success" @click="runAction(row, 'approve')" />
        <TableAction v-if="row.status === 'pending'" name="拒绝" :icon="Close" type="danger" @click="runAction(row, 'reject')" />
        <TableAction v-if="row.status === 'approved' && row.type !== 'refund_only'" name="确认收货" :icon="Box"
                     type="warning" @click="runAction(row, 'receive')" />
        <TableAction v-if="row.status === 'returned' && row.type === 'exchange'" name="换货发货" :icon="Van"
                     type="success" @click="openShip(row)" />
        <TableAction v-if="(row.status === 'approved' && row.type === 'refund_only') || (row.status === 'returned' && row.type === 'return_refund')"
                     name="退款" :icon="Money" type="success" @click="openRefund(row)" />
        <TableAction v-if="row.status === 'refunding'" name="查询退款" :icon="Refresh" type="warning"
                     :loading="queryingId === row.id" @click="queryRefund(row)" />
        <TableAction v-if="row.status === 'refunding'" name="详情" :icon="View" @click="openDetail(row)" />
      </template>
    </DataTable>

    <BaseDialog v-model="shipVisible" title="换货发货" width="520px">
      <el-form label-width="90px">
        <el-form-item label="物流公司" required>
          <el-select v-model="shipForm.company" style="width: 100%">
            <el-option v-for="item in companies" :key="item" :label="item" :value="item" />
          </el-select>
        </el-form-item>
        <el-form-item label="物流单号" required>
          <el-input v-model="shipForm.trackingNo" placeholder="补发商品的运单号" maxlength="64" />
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model="shipForm.remark" type="textarea" :rows="2" maxlength="255" show-word-limit />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="shipVisible = false">取消</el-button>
        <el-button type="primary" :loading="shipping" @click="submitShip">确认发货</el-button>
      </template>
    </BaseDialog>

    <BaseDialog v-model="refundVisible" title="退款" width="520px">
      <el-form label-width="90px">
        <el-form-item label="退款方式">
          <el-radio-group v-model="refundForm.mode">
            <el-radio value="wx">微信原路退回</el-radio>
            <el-radio value="offline">线下已退，仅登记</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="应退金额">
          <span class="refund-amount">{{ yuan(refundForm.payable) }}</span>
        </el-form-item>
        <el-form-item label="实退金额">
          <el-input v-model="refundForm.amountYuan" style="width: 160px">
            <template #append>元</template>
          </el-input>
          <span v-if="waivedFen() > 0" class="muted refund-waived">
            比应退少 {{ yuan(waivedFen()) }}，记为运营减免
          </span>
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model="refundForm.remark" type="textarea" :rows="2" maxlength="255" show-word-limit
                    :placeholder="waivedFen() > 0
                      ? '改小金额必须填原因，例如：外包装破损扣磨损 10 元'
                      : (refundForm.mode === 'wx' ? '会写入售后单，可作为退款说明' : '请填写线下退款凭证信息')" />
        </el-form-item>
        <div class="muted refund-tip">
          {{ refundForm.mode === 'wx'
            ? '调用微信退款接口，受理成功后自动结算；未配置微信支付时会直接报错，不会假装成功。'
            : '确认已在微信商户平台或线下把钱退给买家，本操作只登记结果。' }}
        </div>
      </el-form>
      <template #footer>
        <el-button @click="refundVisible = false">取消</el-button>
        <el-button type="primary" :loading="refunding" @click="submitRefund">确认退款</el-button>
      </template>
    </BaseDialog>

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
            <el-descriptions-item label="退款金额">
              <template v-if="current.type === 'exchange'">不退款（换货）</template>
              <template v-else>
                {{ yuan(current.actualAmount ?? current.amount) }}
                <span v-if="current.actualAmount != null && current.actualAmount !== current.amount" class="muted">
                  （申请 {{ yuan(current.amount) }}，减免 {{ yuan(current.amount - current.actualAmount) }}）
                </span>
              </template>
            </el-descriptions-item>
            <el-descriptions-item label="订单累计已退">
              {{ yuan(current.orderRefundedAmount) }} / {{ yuan(current.orderPayAmount) }}
              <span v-if="(current.orderWaivedAmount ?? 0) > 0" class="muted">
                （减免 {{ yuan(current.orderWaivedAmount) }}）
              </span>
            </el-descriptions-item>
            <el-descriptions-item label="买家">{{ current.receiverName }}</el-descriptions-item>
            <el-descriptions-item label="电话">{{ current.receiverPhone }}</el-descriptions-item>
            <el-descriptions-item label="申请原因">{{ reasonMap[current.reason] || current.reason }}</el-descriptions-item>
            <el-descriptions-item label="申请时间">{{ current.createTime }}</el-descriptions-item>
            <el-descriptions-item label="问题描述" :span="2">{{ current.description || '无' }}</el-descriptions-item>
            <el-descriptions-item label="凭证图" :span="2">
              <div v-if="imageList(current.images).length" class="proofs">
                <el-image
                  v-for="img in imageList(current.images)"
                  :key="img"
                  class="proofs__img"
                  :src="img"
                  :preview-src-list="imageList(current.images)"
                  preview-teleported
                  fit="cover"
                />
              </div>
              <span v-else class="muted">无</span>
            </el-descriptions-item>
            <el-descriptions-item v-if="current.auditRemark" label="审核备注" :span="2">{{ current.auditRemark }}</el-descriptions-item>
            <el-descriptions-item v-if="current.refundNo" label="商户退款单号">{{ current.refundNo }}</el-descriptions-item>
            <el-descriptions-item v-if="current.refundId" label="微信退款单号">{{ current.refundId }}</el-descriptions-item>
            <el-descriptions-item v-if="current.exchangeTrackingNo" label="换货物流" :span="2">
              {{ current.exchangeCompany }}　{{ current.exchangeTrackingNo }}　{{ current.exchangeShipTime }}
            </el-descriptions-item>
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
.refund-tip {
  line-height: 1.6;
  padding-left: 90px;
}
.refund-amount {
  font-weight: 600;
}
.refund-waived {
  margin-left: 8px;
}
.proofs {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}
.proofs__img {
  width: 72px;
  height: 72px;
  border-radius: 4px;
}
</style>
