<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { Edit } from '@element-plus/icons-vue'
import PageWrap from '../../components/PageWrap.vue'
import DataTable from '../../components/DataTable.vue'
import BaseDialog from '../../components/BaseDialog.vue'
import TableAction from '../../components/TableAction.vue'
import type { ColumnConfig } from '../../components/table.types'
import { adminMemberPlanList, adminMemberPlanSave } from '../../api'

interface PlanRow {
  id: number
  name: string
  durationDays: number
  price: number
  freeShipping: number
  monthlyCouponCount: number
  monthlyCouponAmount: number
  birthdayCouponAmount: number
  description?: string
  sort: number
  status: number
}

const columns: ColumnConfig[] = [
  { prop: 'name', label: '套餐', width: 110 },
  { prop: 'price', label: '售价', width: 110, align: 'right', slot: 'price' },
  { prop: 'durationDays', label: '有效期', width: 100, align: 'right', slot: 'duration' },
  { prop: 'monthlyCouponCount', label: '每月券包', width: 150, slot: 'coupon' },
  { prop: 'freeShipping', label: '免运费', width: 100, align: 'center', slot: 'freeShipping' },
  { prop: 'birthdayCouponAmount', label: '生日礼', width: 110, align: 'right', slot: 'birthday' },
  { prop: 'status', label: '状态', width: 100, align: 'center', slot: 'status' },
  { prop: 'actions', label: '操作', width: 110, align: 'center', slot: 'actions' }
]

const rows = ref<PlanRow[]>([])
const loading = ref(false)

async function load() {
  loading.value = true
  try {
    rows.value = await adminMemberPlanList()
  } finally {
    loading.value = false
  }
}

const yuan = (fen: number) => (fen / 100).toFixed(2)

const visible = ref(false)
const saving = ref(false)
const editing = ref<PlanRow | null>(null)
const form = reactive({
  name: '',
  durationDays: 30,
  price: 990,
  freeShipping: 1,
  monthlyCouponCount: 2,
  monthlyCouponAmount: 500,
  birthdayCouponAmount: 1000,
  description: '',
  sort: 0,
  status: 1
})

const pricePerMonth = computed(() => {
  if (!form.durationDays) return '—'
  const months = form.durationDays / 30
  return `折合每月 ¥${(form.price / 100 / months).toFixed(2)}`
})

function openEdit(row: PlanRow) {
  editing.value = row
  Object.assign(form, {
    name: row.name,
    durationDays: row.durationDays,
    price: row.price,
    freeShipping: row.freeShipping,
    monthlyCouponCount: row.monthlyCouponCount,
    monthlyCouponAmount: row.monthlyCouponAmount,
    birthdayCouponAmount: row.birthdayCouponAmount,
    description: row.description || '',
    sort: row.sort,
    status: row.status
  })
  visible.value = true
}

async function submit() {
  if (!editing.value) return
  saving.value = true
  try {
    await adminMemberPlanSave(editing.value.id, { ...form })
    ElMessage.success('已保存，新价格对之后购买的卡生效')
    visible.value = false
    await load()
  } finally {
    saving.value = false
  }
}

onMounted(load)
</script>

<template>
  <PageWrap>
    <template #header>
      <span class="page-title">付费会员套餐</span>
    </template>

    <el-alert type="info" :closable="false" show-icon style="margin-bottom: 14px"
              title="会员卡与成长等级互不替代：卡只发权益（券包、免邮、生日礼），折扣与积分倍率仍按等级。改价不影响已售出的卡，续期按原到期时间累加。" />

    <DataTable :columns="columns" :data="rows" :loading="loading">
      <template #price="{ row }">¥{{ yuan(row.price) }}</template>
      <template #duration="{ row }">{{ row.durationDays }} 天</template>
      <template #coupon="{ row }">
        <span v-if="row.monthlyCouponCount > 0">
          {{ row.monthlyCouponCount }} 张 × {{ yuan(row.monthlyCouponAmount) }} 元
        </span>
        <span v-else>不发</span>
      </template>
      <template #freeShipping="{ row }">
        <el-tag :type="row.freeShipping === 1 ? 'success' : 'info'" effect="plain">
          {{ row.freeShipping === 1 ? '免运' : '不免' }}
        </el-tag>
      </template>
      <template #birthday="{ row }">
        {{ row.birthdayCouponAmount > 0 ? `${yuan(row.birthdayCouponAmount)} 元券` : '不送' }}
      </template>
      <template #status="{ row }">
        <el-tag :type="row.status === 1 ? 'success' : 'info'" effect="plain">
          {{ row.status === 1 ? '上架' : '下架' }}
        </el-tag>
      </template>
      <template #actions="{ row }">
        <TableAction name="编辑" :icon="Edit" @click="openEdit(row)" />
      </template>
    </DataTable>

    <BaseDialog v-model="visible" title="编辑付费会员套餐" :confirm-loading="saving" width="560px" @confirm="submit">
      <el-form label-width="120px">
        <el-form-item label="套餐名称">
          <el-input v-model="form.name" maxlength="32" />
        </el-form-item>
        <el-form-item label="有效期（天）">
          <el-input-number v-model="form.durationDays" :min="1" :max="3650" :step="30" style="width: 100%" />
        </el-form-item>
        <el-form-item label="售价（分）">
          <el-input-number v-model="form.price" :min="1" :step="100" style="width: 100%" />
          <span class="hint">{{ pricePerMonth }}</span>
        </el-form-item>
        <el-form-item label="每月券包张数">
          <el-input-number v-model="form.monthlyCouponCount" :min="0" :max="20" style="width: 100%" />
        </el-form-item>
        <el-form-item label="券包单张面额">
          <el-input-number v-model="form.monthlyCouponAmount" :min="0" :step="100" style="width: 100%" />
          <span class="hint">单位分，500 即 5 元无门槛</span>
        </el-form-item>
        <el-form-item label="生日礼券面额">
          <el-input-number v-model="form.birthdayCouponAmount" :min="0" :step="100" style="width: 100%" />
          <span class="hint">0 表示不送，生日当天自动发</span>
        </el-form-item>
        <el-form-item label="免运费">
          <el-switch v-model="form.freeShipping" :active-value="1" :inactive-value="0" />
        </el-form-item>
        <el-form-item label="权益文案">
          <el-input v-model="form.description" maxlength="200" type="textarea" :rows="2" />
        </el-form-item>
        <el-form-item label="排序号">
          <el-input-number v-model="form.sort" :min="0" :step="10" style="width: 100%" />
        </el-form-item>
        <el-form-item label="状态">
          <el-switch v-model="form.status" :active-value="1" :inactive-value="0" active-text="上架" inactive-text="下架" />
        </el-form-item>
      </el-form>
    </BaseDialog>
  </PageWrap>
</template>

<style scoped>
.page-title { margin-right: auto; font-size: 16px; font-weight: 600; color: var(--ui-text-1); }
.hint { margin-left: 8px; font-size: 12px; color: var(--ui-text-3); }
</style>