<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { Edit } from '@element-plus/icons-vue'
import PageWrap from '../../components/PageWrap.vue'
import DataTable from '../../components/DataTable.vue'
import BaseDialog from '../../components/BaseDialog.vue'
import TableAction from '../../components/TableAction.vue'
import type { ColumnConfig } from '../../components/table.types'
import { adminMemberLevelList, adminMemberLevelSave } from '../../api'

interface LevelRow {
  id: number
  level: number
  name: string
  growthThreshold: number
  pointsRate: number
  discountRate: number
  freeShipping: number
  benefitDesc?: string
}

const columns: ColumnConfig[] = [
  { prop: 'level', label: '等级', width: 80, align: 'center' },
  { prop: 'name', label: '名称', width: 120 },
  { prop: 'growthThreshold', label: '成长值门槛', width: 120, align: 'right' },
  { prop: 'pointsRate', label: '积分倍率', width: 110, align: 'right', slot: 'pointsRate' },
  { prop: 'discountRate', label: '会员折扣', width: 110, align: 'right', slot: 'discountRate' },
  { prop: 'freeShipping', label: '免运费', width: 100, align: 'center', slot: 'freeShipping' },
  { prop: 'benefitDesc', label: '权益文案', minWidth: 220 },
  { prop: 'actions', label: '操作', width: 110, align: 'center', slot: 'actions' }
]

const rows = ref<LevelRow[]>([])
const loading = ref(false)

async function load() {
  loading.value = true
  try {
    rows.value = await adminMemberLevelList()
  } finally {
    loading.value = false
  }
}

const visible = ref(false)
const saving = ref(false)
const editing = ref<LevelRow | null>(null)
const form = reactive({
  name: '',
  growthThreshold: 0,
  pointsRate: 100,
  discountRate: 100,
  freeShipping: 0,
  benefitDesc: ''
})

function openEdit(row: LevelRow) {
  editing.value = row
  form.name = row.name
  form.growthThreshold = row.growthThreshold
  form.pointsRate = row.pointsRate
  form.discountRate = row.discountRate
  form.freeShipping = row.freeShipping
  form.benefitDesc = row.benefitDesc || ''
  visible.value = true
}

async function submit() {
  if (!editing.value) return
  saving.value = true
  try {
    await adminMemberLevelSave(editing.value.id, { ...form })
    ElMessage.success('已保存，新规则对下一笔订单立即生效')
    visible.value = false
    await load()
  } finally {
    saving.value = false
  }
}

// 98 表示 98 折；100 显示原价
const formatDiscount = (rate: number) => (rate >= 100 ? '原价' : `${(rate / 10).toFixed(1)} 折`)

onMounted(load)
</script>

<template>
  <PageWrap>
    <template #header>
      <span class="page-title">会员等级规则</span>
    </template>

    <el-alert type="info" :closable="false" show-icon style="margin-bottom: 14px"
              title="等级固定 4 级，只能改门槛与权益；门槛必须逐级递增，普通会员固定为 0。改完立即生效，无需重启。" />

    <DataTable :columns="columns" :data="rows" :loading="loading">
      <template #pointsRate="{ row }">{{ (row.pointsRate / 100).toFixed(1) }} 倍</template>
      <template #discountRate="{ row }">{{ formatDiscount(row.discountRate) }}</template>
      <template #freeShipping="{ row }">
        <el-tag :type="row.freeShipping === 1 ? 'success' : 'info'" effect="plain">
          {{ row.freeShipping === 1 ? '免运' : '按门槛' }}
        </el-tag>
      </template>
      <template #actions="{ row }">
        <TableAction name="编辑" :icon="Edit" @click="openEdit(row)" />
      </template>
    </DataTable>

    <BaseDialog v-model="visible" title="编辑等级规则" :confirm-loading="saving" width="520px" @confirm="submit">
      <el-form label-width="110px">
        <el-form-item label="等级">
          <span>{{ editing?.level }} 级（固定，不可改）</span>
        </el-form-item>
        <el-form-item label="名称">
          <el-input v-model="form.name" maxlength="32" />
        </el-form-item>
        <el-form-item label="成长值门槛">
          <el-input-number v-model="form.growthThreshold" :min="0" :step="100" style="width: 100%" />
        </el-form-item>
        <el-form-item label="积分倍率">
          <el-input-number v-model="form.pointsRate" :min="100" :max="500" :step="10" style="width: 100%" />
          <span class="hint">100 为 1 倍，150 为 1.5 倍</span>
        </el-form-item>
        <el-form-item label="会员折扣">
          <el-input-number v-model="form.discountRate" :min="1" :max="100" style="width: 100%" />
          <span class="hint">95 为 95 折，100 为原价</span>
        </el-form-item>
        <el-form-item label="免运费">
          <el-switch v-model="form.freeShipping" :active-value="1" :inactive-value="0" />
        </el-form-item>
        <el-form-item label="权益文案">
          <el-input v-model="form.benefitDesc" maxlength="200" type="textarea" :rows="2" />
        </el-form-item>
      </el-form>
    </BaseDialog>
  </PageWrap>
</template>

<style scoped>
.page-title { margin-right: auto; font-size: 16px; font-weight: 600; color: var(--ui-text-1); }
.hint { margin-left: 8px; font-size: 12px; color: var(--ui-text-3); }
</style>