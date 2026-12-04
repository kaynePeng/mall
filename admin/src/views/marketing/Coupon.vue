<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Delete, EditPen, Plus, Promotion } from '@element-plus/icons-vue'
import PageWrap from '../../components/PageWrap.vue'
import DataTable from '../../components/DataTable.vue'
import BaseDialog from '../../components/BaseDialog.vue'
import TableAction from '../../components/TableAction.vue'
import type { ColumnConfig } from '../../components/table.types'
import {
  adminCouponDelete,
  adminCouponIssue,
  adminCouponList,
  adminCouponSave,
  adminCouponStatus
} from '../../api'

interface CouponRow {
  id?: number
  title: string
  discount: number
  threshold?: number
  totalQty?: number
  perUserLimit?: number
  startTime?: string
  endTime?: string
  status?: number
  issuedCount?: number
}

const columns: ColumnConfig[] = [
  { prop: 'title', label: '券名称', minWidth: 160 },
  { prop: 'discount', label: '抵扣', width: 100, slot: 'discount' },
  { prop: 'threshold', label: '门槛', width: 110, slot: 'threshold' },
  { prop: 'startTime', label: '生效时间', minWidth: 170 },
  { prop: 'endTime', label: '失效时间', minWidth: 170 },
  { label: '发放进度', width: 120, align: 'right', slot: 'issued' },
  { prop: 'status', label: '启用', width: 90, slot: 'status' },
  { label: '操作', align: 'center', width: 180, slot: 'ops', fixed: 'right' }
]

const rows = ref<CouponRow[]>([])
const loading = ref(false)
const dialogVisible = ref(false)
const saving = ref(false)
const form = ref<CouponRow>({ title: '', discount: 1000, threshold: 0, totalQty: 0, perUserLimit: 1, status: 1 })

const yuan = (fen?: number) => `¥${((fen ?? 0) / 100).toFixed(2)}`
const quotaText = (row: CouponRow) => (row.totalQty ? `${row.issuedCount ?? 0} / ${row.totalQty}` : `${row.issuedCount ?? 0} / 不限`)

async function load() {
  loading.value = true
  try {
    rows.value = (await adminCouponList()) || []
  } finally {
    loading.value = false
  }
}

function openCreate() {
  form.value = { title: '', discount: 1000, threshold: 0, totalQty: 0, perUserLimit: 1, status: 1, startTime: '', endTime: '' }
  dialogVisible.value = true
}

function openEdit(row: CouponRow) {
  form.value = {
    ...row,
    discount: (row.discount || 0) / 100,
    threshold: (row.threshold || 0) / 100,
    totalQty: row.totalQty || 0,
    perUserLimit: row.perUserLimit || 1
  }
  dialogVisible.value = true
}

async function save() {
  if (!form.value.title.trim()) {
    ElMessage.warning('请填写券名称')
    return
  }
  if (!form.value.startTime || !form.value.endTime) {
    ElMessage.warning('请选择生效与失效时间')
    return
  }
  saving.value = true
  try {
    await adminCouponSave({
      ...form.value,
      discount: Math.round(Number(form.value.discount) * 100),
      threshold: Math.round(Number(form.value.threshold || 0) * 100),
      totalQty: Math.round(Number(form.value.totalQty || 0)),
      perUserLimit: Math.max(1, Math.round(Number(form.value.perUserLimit || 1)))
    })
    ElMessage.success('已保存')
    dialogVisible.value = false
    await load()
  } finally {
    saving.value = false
  }
}

async function toggle(row: CouponRow, value: number) {
  try {
    await adminCouponStatus(row.id as number, value)
    row.status = value
  } catch {
    row.status = value === 1 ? 0 : 1
  }
}

async function issue(row: CouponRow) {
  const remain = row.totalQty ? row.totalQty - (row.issuedCount ?? 0) : 0
  const tip = row.totalQty
    ? `该券限量 ${row.totalQty} 张，已发 ${row.issuedCount ?? 0} 张，最多还能发 ${Math.max(0, remain)} 张。`
    : '该券未设发放总量（不限量）。'
  const ok = await ElMessageBox.confirm(
    `确定把「${row.title}」发放给全部正常会员吗？已领过的用户不会重复发放。${tip}`,
    '发放优惠券',
    { type: 'warning' }
  ).then(() => true).catch(() => false)
  if (!ok) return
  const count = await adminCouponIssue(row.id as number)
  ElMessage.success(`已发放 ${count} 张`)
  await load()
}

async function remove(row: CouponRow) {
  await ElMessageBox.confirm(`确定删除「${row.title}」吗？已发放到用户账户的券不受影响。`, '删除优惠券', { type: 'warning' })
  await adminCouponDelete(row.id as number)
  ElMessage.success('已删除')
  await load()
}

onMounted(load)
</script>

<template>
  <PageWrap>
    <template #header>
      <span class="page-title">优惠券</span>
      <el-button type="primary" :icon="Plus" @click="openCreate">新建优惠券</el-button>
    </template>

    <DataTable :columns="columns" :data="rows" :loading="loading" :show-pager="false">
      <template #discount="{ row }">{{ yuan(row.discount) }}</template>
      <template #threshold="{ row }">{{ row.threshold ? `满 ${yuan(row.threshold)}` : '无门槛' }}</template>
      <template #issued="{ row }">{{ quotaText(row) }}</template>
      <template #status="{ row }">
        <el-switch :model-value="row.status" :active-value="1" :inactive-value="0"
                   @change="(v: number) => toggle(row, v)" />
      </template>
      <template #ops="{ row }">
        <TableAction name="发放" :icon="Promotion" type="success" @click="issue(row)" />
        <TableAction name="编辑" :icon="EditPen" @click="openEdit(row)" />
        <TableAction name="删除" :icon="Delete" type="danger" @click="remove(row)" />
      </template>
    </DataTable>

    <BaseDialog v-model="dialogVisible" title="优惠券" width="520px"
                :confirm-loading="saving" confirm-text="保存" @confirm="save">
      <el-form label-width="100px">
        <el-form-item label="券名称" required>
          <el-input v-model="form.title" maxlength="64" placeholder="如 新人立减 10 元" />
        </el-form-item>
        <el-form-item label="抵扣金额" required>
          <el-input v-model="form.discount" type="number" placeholder="单位：元">
            <template #append>元</template>
          </el-input>
        </el-form-item>
        <el-form-item label="使用门槛">
          <el-input v-model="form.threshold" type="number" placeholder="0 表示无门槛，单位：元">
            <template #append>元</template>
          </el-input>
        </el-form-item>
        <el-form-item label="发放总量">
          <el-input v-model="form.totalQty" type="number" placeholder="0 或不填表示不限量">
            <template #append>张</template>
          </el-input>
        </el-form-item>
        <el-form-item label="每人限领">
          <el-input v-model="form.perUserLimit" type="number" placeholder="默认 1 张">
            <template #append>张</template>
          </el-input>
        </el-form-item>
        <el-form-item label="生效时间" required>
          <el-date-picker v-model="form.startTime" type="datetime" value-format="YYYY-MM-DDTHH:mm:ss"
                          placeholder="选择生效时间" style="width: 100%" />
        </el-form-item>
        <el-form-item label="失效时间" required>
          <el-date-picker v-model="form.endTime" type="datetime" value-format="YYYY-MM-DDTHH:mm:ss"
                          placeholder="选择失效时间" style="width: 100%" />
        </el-form-item>
      </el-form>
    </BaseDialog>
  </PageWrap>
</template>

<style scoped>
.page-title { margin-right: auto; font-size: 16px; font-weight: 600; color: var(--ui-text-1); }
</style>
