<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Delete, EditPen, Plus } from '@element-plus/icons-vue'
import PageWrap from '../../components/PageWrap.vue'
import DataTable from '../../components/DataTable.vue'
import BaseDialog from '../../components/BaseDialog.vue'
import TableAction from '../../components/TableAction.vue'
import RemoteSelect from '../../components/RemoteSelect.vue'
import type { ColumnConfig } from '../../components/table.types'
import {
  adminGoodsDetail,
  adminSeckillDelete,
  adminSeckillList,
  adminSeckillSave,
  adminSeckillStatus
} from '../../api'

interface SkuOption {
  id: number
  spec: string
  price: number
  stock: number
}

interface SeckillRow {
  id?: number
  goodsId?: number
  goodsName?: string
  goodsPrice?: number
  skuId?: number | string | null
  skuSpec?: string | null
  seckillPrice: number
  stock: number
  sold?: number
  perUserLimit: number
  startTime: string
  endTime: string
  sort?: number
  status?: number
  phase?: 'live' | 'upcoming' | 'ended'
}

const columns: ColumnConfig[] = [
  { prop: 'goodsName', label: '商品', minWidth: 180 },
  { prop: 'skuSpec', label: '规格', width: 120, slot: 'skuSpec' },
  { prop: 'seckillPrice', label: '秒杀价', width: 110, slot: 'price' },
  { prop: 'stock', label: '库存/已抢', width: 130, slot: 'stock' },
  { prop: 'perUserLimit', label: '限购', width: 80 },
  { prop: 'startTime', label: '开始', minWidth: 170 },
  { prop: 'endTime', label: '结束', minWidth: 170 },
  { prop: 'phase', label: '场次', width: 100, slot: 'phase' },
  { prop: 'status', label: '启用', width: 80, slot: 'status' },
  { label: '操作', align: 'center', width: 120, slot: 'ops', fixed: 'right' }
]

const rows = ref<SeckillRow[]>([])
const loading = ref(false)
const dialogVisible = ref(false)
const saving = ref(false)
const skus = ref<SkuOption[]>([])
const form = ref<SeckillRow>(emptyForm())

const yuan = (fen?: number) => `¥${((fen ?? 0) / 100).toFixed(2)}`

function emptyForm(): SeckillRow {
  return {
    goodsId: undefined,
    goodsName: '',
    skuId: '',
    seckillPrice: 0,
    stock: 0,
    perUserLimit: 1,
    startTime: '',
    endTime: '',
    sort: 0,
    status: 1
  }
}

async function load() {
  loading.value = true
  try {
    rows.value = (await adminSeckillList()) || []
  } finally {
    loading.value = false
  }
}

async function loadSkus(goodsId?: number) {
  skus.value = []
  if (!goodsId) return
  const detail = await adminGoodsDetail(goodsId)
  skus.value = (detail.skus || []).map((s: any) => ({
    id: Number(s.id),
    spec: s.spec,
    price: s.price,
    stock: s.stock
  }))
}

async function onGoodsChange(value: number | string) {
  form.value.goodsId = Number(value)
  form.value.skuId = ''
  const goods = rows.value.find((r) => r.goodsId === form.value.goodsId)
  if (goods) form.value.goodsName = goods.goodsName || ''
  await loadSkus(form.value.goodsId)
}

function openCreate() {
  form.value = emptyForm()
  skus.value = []
  dialogVisible.value = true
}

async function openEdit(row: SeckillRow) {
  form.value = {
    ...row,
    skuId: row.skuId ?? '',
    seckillPrice: (row.seckillPrice || 0) / 100
  }
  await loadSkus(row.goodsId)
  dialogVisible.value = true
}

async function save() {
  if (!form.value.goodsId) {
    ElMessage.warning('请选择商品')
    return
  }
  if (!form.value.startTime || !form.value.endTime) {
    ElMessage.warning('请选择开始与结束时间')
    return
  }
  if (Number(form.value.seckillPrice) <= 0) {
    ElMessage.warning('秒杀价必须大于 0')
    return
  }
  saving.value = true
  try {
    await adminSeckillSave({
      id: form.value.id,
      goodsId: form.value.goodsId,
      skuId: form.value.skuId ? Number(form.value.skuId) : null,
      seckillPrice: Math.round(Number(form.value.seckillPrice) * 100),
      stock: Number(form.value.stock),
      perUserLimit: Number(form.value.perUserLimit),
      startTime: form.value.startTime,
      endTime: form.value.endTime,
      sort: Number(form.value.sort || 0),
      status: form.value.status ?? 1
    })
    ElMessage.success('已保存')
    dialogVisible.value = false
    await load()
  } finally {
    saving.value = false
  }
}

async function toggle(row: SeckillRow, value: number) {
  try {
    await adminSeckillStatus(row.id as number, value)
    row.status = value
  } catch {
    row.status = value === 1 ? 0 : 1
  }
}

async function remove(row: SeckillRow) {
  await ElMessageBox.confirm(`确定删除「${row.goodsName}」的这场秒杀吗？`, '删除秒杀', { type: 'warning' })
  await adminSeckillDelete(row.id as number)
  ElMessage.success('已删除')
  await load()
}

onMounted(load)
</script>

<template>
  <PageWrap>
    <template #header>
      <span class="page-title">秒杀管理</span>
      <el-button type="primary" :icon="Plus" @click="openCreate">新建秒杀</el-button>
    </template>

    <DataTable :columns="columns" :data="rows" :loading="loading" :show-pager="false">
      <template #skuSpec="{ row }">{{ row.skuSpec || '不限规格' }}</template>
      <template #price="{ row }">{{ yuan(row.seckillPrice) }}</template>
      <template #stock="{ row }">{{ row.stock }} / {{ row.sold || 0 }}</template>
      <template #phase="{ row }">
        <el-tag v-if="row.phase === 'live'" type="danger">进行中</el-tag>
        <el-tag v-else-if="row.phase === 'upcoming'" type="warning">未开始</el-tag>
        <el-tag v-else type="info">已结束</el-tag>
      </template>
      <template #status="{ row }">
        <el-switch :model-value="row.status" :active-value="1" :inactive-value="0"
                   @change="(v: number) => toggle(row, v)" />
      </template>
      <template #ops="{ row }">
        <TableAction name="编辑" :icon="EditPen" @click="openEdit(row)" />
        <TableAction name="删除" :icon="Delete" type="danger" @click="remove(row)" />
      </template>
    </DataTable>

    <BaseDialog v-model="dialogVisible" title="秒杀活动" width="560px"
                :confirm-loading="saving" confirm-text="保存" @confirm="save">
      <el-form label-width="100px">
        <el-form-item label="商品" required>
          <RemoteSelect
            v-model="form.goodsId"
            url="/admin/goods/list"
            :params="{ page: 1, pageSize: 100 }"
            label-field="name"
            value-field="id"
            search-param="keyword"
            placeholder="输入商品名称搜索"
            style="width: 100%"
            @change="onGoodsChange"
          />
        </el-form-item>
        <el-form-item label="规格">
          <el-select v-model="form.skuId" clearable placeholder="不限规格" style="width: 100%">
            <el-option v-for="sku in skus" :key="sku.id" :label="`${sku.spec}（库存 ${sku.stock}）`" :value="sku.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="秒杀价" required>
          <el-input v-model="form.seckillPrice" type="number" placeholder="单位：元">
            <template #append>元</template>
          </el-input>
        </el-form-item>
        <el-form-item label="活动库存" required>
          <el-input v-model="form.stock" type="number" placeholder="独立于商品库存" />
        </el-form-item>
        <el-form-item label="每人限购" required>
          <el-input v-model="form.perUserLimit" type="number" />
        </el-form-item>
        <el-form-item label="开始时间" required>
          <el-date-picker v-model="form.startTime" type="datetime" value-format="YYYY-MM-DDTHH:mm:ss"
                          placeholder="选择开始时间" style="width: 100%" />
        </el-form-item>
        <el-form-item label="结束时间" required>
          <el-date-picker v-model="form.endTime" type="datetime" value-format="YYYY-MM-DDTHH:mm:ss"
                          placeholder="选择结束时间" style="width: 100%" />
        </el-form-item>
        <el-form-item label="排序">
          <el-input v-model="form.sort" type="number" placeholder="越小越靠前" />
        </el-form-item>
        <el-form-item label="启用">
          <el-switch v-model="form.status" :active-value="1" :inactive-value="0" />
        </el-form-item>
      </el-form>
    </BaseDialog>
  </PageWrap>
</template>

<style scoped>
.page-title { margin-right: auto; font-size: 16px; font-weight: 600; color: var(--ui-text-1); }
</style>
