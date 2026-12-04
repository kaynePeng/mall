<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { ArrowDown, ArrowUp, Delete, EditPen, Plus } from '@element-plus/icons-vue'
import PageWrap from '../../components/PageWrap.vue'
import DataTable from '../../components/DataTable.vue'
import BaseDialog from '../../components/BaseDialog.vue'
import TableAction from '../../components/TableAction.vue'
import type { ColumnConfig } from '../../components/table.types'
import { adminCategoryDelete, adminCategoryList, adminCategorySave, adminCategoryStatus } from '../../api'

interface CategoryRow { id?: number; parentId?: number; name: string; icon?: string; sort?: number; status?: number }

const columns: ColumnConfig[] = [
  { prop: 'id',     label: 'ID',       width: 90 },
  { prop: 'name',   label: '分类名称', minWidth: 180 },
  { prop: 'parentId', label: '层级', width: 120, slot: 'level' },
  { prop: 'sort',   label: '排序',     width: 100 },
  { prop: 'status', label: '启用',     width: 100, slot: 'status' },
  { label: '操作',  align: 'center',   width: 190, slot: 'ops', fixed: 'right' }
]

const rows = ref<CategoryRow[]>([])
const loading = ref(false)
const dialogVisible = ref(false)
const saving = ref(false)
const form = ref<CategoryRow>({ parentId: 0, name: '', icon: '', sort: 0, status: 1 })
const parentOptions = computed(() => rows.value.filter((r) => (r.parentId || 0) === 0))
const parentName = (parentId?: number) => parentId ? (rows.value.find((r) => r.id === parentId)?.name || `#${parentId}`) : '一级'

async function load() {
  loading.value = true
  try {
    rows.value = (await adminCategoryList()) || []
  } finally {
    loading.value = false
  }
}

function openCreate() {
  form.value = { parentId: 0, name: '', icon: '', sort: 0, status: 1 }
  dialogVisible.value = true
}

function openEdit(row: CategoryRow) {
  form.value = { ...row, parentId: row.parentId || 0 }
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

async function move(row: CategoryRow, dir: -1 | 1) {
  const list = [...rows.value]
  const index = list.findIndex((r) => r.id === row.id)
  const target = index + dir
  if (index < 0 || target < 0 || target >= list.length) return
  ;[list[index], list[target]] = [list[target], list[index]]
  // 相邻两条 sort 常常相同，直接交换值会「移不动」，这里按新顺序重排成 10 的整数倍
  const changed = list.filter((r, i) => (r.sort ?? 0) !== i * 10)
  await Promise.all(changed.map((r) => adminCategorySave({ ...r, sort: list.indexOf(r) * 10 })))
  await load()
}

async function toggle(row: CategoryRow, value: number) {
  try {
    await adminCategoryStatus(row.id as number, value)
    row.status = value
  } catch {
    row.status = value === 1 ? 0 : 1
  }
}

async function remove(row: CategoryRow) {
  await ElMessageBox.confirm(`确定删除分类「${row.name}」吗？分类下有商品或子分类时不能删除。`, '删除分类', { type: 'warning' })
  await adminCategoryDelete(row.id as number)
  ElMessage.success('已删除')
  await load()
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
      <template #level="{ row }">
        <el-tag v-if="row.parentId" size="small" type="info">{{ parentName(row.parentId) }}</el-tag>
        <el-tag v-else size="small">一级</el-tag>
      </template>
      <template #status="{ row }">
        <el-switch :model-value="row.status" :active-value="1" :inactive-value="0"
                   @change="(v: number) => toggle(row, v)" />
      </template>
      <template #ops="{ row }">
        <TableAction name="上移" :icon="ArrowUp" @click="move(row, -1)" />
        <TableAction name="下移" :icon="ArrowDown" @click="move(row, 1)" />
        <TableAction name="编辑" :icon="EditPen" @click="openEdit(row)" />
        <TableAction name="删除" :icon="Delete" type="danger" @click="remove(row)" />
      </template>
    </DataTable>

    <BaseDialog v-model="dialogVisible" title="分类" width="460px"
                :confirm-loading="saving" confirm-text="保存" @confirm="save">
      <el-form label-width="90px">
        <el-form-item label="上级分类">
          <el-select v-model="form.parentId" placeholder="一级分类" clearable>
            <el-option label="一级分类" :value="0" />
            <el-option v-for="p in parentOptions" :key="p.id" :label="p.name" :value="p.id as number" />
          </el-select>
        </el-form-item>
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
