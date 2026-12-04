<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { Plus, EditPen } from '@element-plus/icons-vue'
import PageWrap from '../components/PageWrap.vue'
import DataTable from '../components/DataTable.vue'
import BaseDialog from '../components/BaseDialog.vue'
import TableAction from '../components/TableAction.vue'
import type { ColumnConfig } from '../components/table.types'
import { adminCategoryList, adminCategorySave, adminCategoryStatus } from '../api'

interface CategoryRow { id?: number; name: string; icon?: string; sort?: number; status?: number }

const columns: ColumnConfig[] = [
  { prop: 'id',     label: 'ID',       width: 90 },
  { prop: 'name',   label: '分类名称', minWidth: 180 },
  { prop: 'sort',   label: '排序',     width: 100 },
  { prop: 'status', label: '启用',     width: 100, slot: 'status' },
  { label: '操作',  align: 'center',   width: 100, slot: 'ops', fixed: 'right' }
]

const rows = ref<CategoryRow[]>([])
const loading = ref(false)
const dialogVisible = ref(false)
const saving = ref(false)
const form = ref<CategoryRow>({ name: '', icon: '', sort: 0, status: 1 })

async function load() {
  loading.value = true
  try {
    rows.value = (await adminCategoryList()) || []
  } finally {
    loading.value = false
  }
}

function openCreate() {
  form.value = { name: '', icon: '', sort: 0, status: 1 }
  dialogVisible.value = true
}

function openEdit(row: CategoryRow) {
  form.value = { ...row }
  dialogVisible.value = true
}

async function save() {
  if (!form.value.name) {
    ElMessage.warning('请填写分类名称')
    return
  }
  saving.value = true
  try {
    await adminCategorySave(form.value)
    ElMessage.success('已保存')
    dialogVisible.value = false
    await load()
  } finally {
    saving.value = false
  }
}

async function toggle(row: CategoryRow, value: number) {
  try {
    await adminCategoryStatus(row.id as number, value)
    row.status = value
  } catch {
    row.status = value === 1 ? 0 : 1
  }
}

onMounted(load)
</script>

<template>
  <PageWrap>
    <template #header>
      <span class="page-title">分类管理</span>
      <el-button type="primary" :icon="Plus" @click="openCreate">新增分类</el-button>
    </template>

    <DataTable :columns="columns" :data="rows" :loading="loading" :show-pager="false">
      <template #status="{ row }">
        <el-switch :model-value="row.status" :active-value="1" :inactive-value="0"
                   @change="(v: number) => toggle(row, v)" />
      </template>
      <template #ops="{ row }">
        <TableAction name="编辑" :icon="EditPen" @click="openEdit(row)" />
      </template>
    </DataTable>

    <BaseDialog v-model="dialogVisible" title="分类" width="460px"
                :confirm-loading="saving" confirm-text="保存" @confirm="save">
      <el-form label-width="90px">
        <el-form-item label="名称" required><el-input v-model="form.name" /></el-form-item>
        <el-form-item label="图标地址"><el-input v-model="form.icon" placeholder="可留空" /></el-form-item>
        <el-form-item label="排序"><el-input-number v-model="form.sort" :min="0" /></el-form-item>
      </el-form>
    </BaseDialog>
  </PageWrap>
</template>

<style scoped>
.page-title {
  margin-right: auto;
  font-size: 16px;
  font-weight: 600;
  color: var(--ui-text-1);
}
</style>
