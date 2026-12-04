<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus, Search, EditPen, Delete } from '@element-plus/icons-vue'
import PageWrap from '../../../components/PageWrap.vue'
import DataTable from '../../../components/DataTable.vue'
import BaseDialog from '../../../components/BaseDialog.vue'
import TableAction from '../../../components/TableAction.vue'
import type { ColumnConfig } from '../../../components/table.types'
import { DEFAULT_PAGE_SIZE } from '../../../utils/constants'
import { adminAccountList, adminAccountCreate, adminAccountUpdate, adminAccountDelete, adminRoleList } from '../../../api'

interface AccountRow {
  id: number
  username: string
  realName?: string
  status: number
  roleIds?: number[]
  createdAt?: string
}
interface RoleOption {
  id: number
  roleCode: string
  roleName: string
}
interface AccountForm {
  id?: number
  username: string
  realName?: string
  password?: string
  status: number
  roleIds: number[]
}

const columns: ColumnConfig[] = [
  { prop: 'username',  label: '登录名',   minWidth: 160 },
  { prop: 'realName',  label: '姓名',     minWidth: 140 },
  { prop: 'roleIds',   label: '角色',     minWidth: 180, slot: 'roles' },
  { prop: 'status',    label: '状态',     width: 110,   slot: 'status' },
  { prop: 'createdAt', label: '创建时间', width: 180 },
  { label: '操作',     align: 'center',   width: 110,   slot: 'ops', fixed: 'right' }
]

const loading = ref(false)
const rows = ref<AccountRow[]>([])
const total = ref(0)
const page = ref(1)
const size = ref(DEFAULT_PAGE_SIZE)
const keyword = ref('')

const dialogVisible = ref(false)
const saving = ref(false)
const form = ref<AccountForm>(emptyForm())
const roleOptions = ref<RoleOption[]>([])

function emptyForm(): AccountForm {
  return { username: '', realName: '', password: '', status: 1, roleIds: [] }
}

async function load() {
  loading.value = true
  try {
    const data = await adminAccountList({ page: page.value, pageSize: size.value, keyword: keyword.value || undefined })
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
  search()
}

function openCreate() {
  form.value = emptyForm()
  dialogVisible.value = true
}

function openEdit(row: AccountRow) {
  form.value = {
    id: row.id, username: row.username, realName: row.realName, password: '',
    status: row.status, roleIds: [...(row.roleIds || [])]
  }
  dialogVisible.value = true
}

async function save() {
  if (!form.value.username) {
    ElMessage.warning('登录名为必填')
    return
  }
  if (!form.value.id && !form.value.password) {
    ElMessage.warning('新增账号必须设置口令')
    return
  }
  saving.value = true
  try {
    if (form.value.id) {
      await adminAccountUpdate(form.value.id, form.value)
    } else {
      await adminAccountCreate(form.value)
    }
    ElMessage.success('已保存')
    dialogVisible.value = false
    await load()
  } finally {
    saving.value = false
  }
}

async function remove(row: AccountRow) {
  await ElMessageBox.confirm(`确定删除账号「${row.username}」吗？`, '删除账号', { type: 'warning' })
  await adminAccountDelete(row.id)
  ElMessage.success('已删除')
  await load()
}

const roleName = (id: number) => roleOptions.value.find((r) => r.id === id)?.roleName || `#${id}`

async function loadRoles() {
  roleOptions.value = (await adminRoleList(true)) || []
}

onMounted(async () => {
  await Promise.all([load(), loadRoles()])
})
</script>

<template>
  <PageWrap>
    <template #header>
      <span class="page-title">管理员账号</span>
      <el-button type="primary" :icon="Plus" @click="openCreate">新增账号</el-button>
    </template>

    <div class="filter-bar">
      <el-form inline @submit.prevent>
        <el-form-item label="关键词">
          <el-input v-model="keyword" placeholder="登录名 / 姓名" clearable style="width: 200px" @keyup.enter="search" />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" :icon="Search" @click="search">查询</el-button>
          <el-button @click="reset">重置</el-button>
        </el-form-item>
      </el-form>
    </div>

    <DataTable v-model:page="page" v-model:size="size" :columns="columns" :data="rows"
               :loading="loading" :total="total" @change="load">
      <template #roles="{ row }">
        <el-tag v-if="!row.roleIds?.length" type="warning" size="small">超级管理员</el-tag>
        <el-tag v-for="rid in row.roleIds || []" :key="rid" size="small" effect="plain" class="role-tag">
          {{ roleName(rid) }}
        </el-tag>
      </template>
      <template #status="{ row }">
        <el-tag :type="row.status === 1 ? 'success' : 'info'" size="small" effect="plain">
          {{ row.status === 1 ? '正常' : '停用' }}
        </el-tag>
      </template>
      <template #ops="{ row }">
        <TableAction name="编辑" :icon="EditPen" @click="openEdit(row)" />
        <TableAction name="删除" :icon="Delete" type="danger" @click="remove(row)" />
      </template>
    </DataTable>

    <BaseDialog v-model="dialogVisible" :title="form.id ? '编辑账号' : '新增账号'" width="520px"
                :confirm-loading="saving" confirm-text="保存" @confirm="save">
      <el-form label-width="96px">
        <el-form-item label="登录名" required>
          <el-input v-model="form.username" maxlength="32" :disabled="!!form.id"
                    placeholder="字母、数字、下划线、点、短横线" />
        </el-form-item>
        <el-form-item label="姓名">
          <el-input v-model="form.realName" maxlength="32" />
        </el-form-item>
        <el-form-item :label="form.id ? '重置口令' : '口令'" :required="!form.id">
          <el-input v-model="form.password" type="password" show-password
                    :placeholder="form.id ? '留空表示不修改' : '至少 6 位'" />
        </el-form-item>
        <el-form-item label="角色">
          <el-select v-model="form.roleIds" multiple clearable placeholder="不选 = 超级管理员（全部权限）"
                     style="width: 100%">
            <el-option v-for="r in roleOptions" :key="r.id" :label="`${r.roleName}（${r.roleCode}）`" :value="r.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="状态">
          <el-switch v-model="form.status" :active-value="1" :inactive-value="0"
                     active-text="正常" inactive-text="停用" />
        </el-form-item>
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
.filter-bar :deep(.el-form-item) {
  margin-bottom: 0;
}
.role-tag { margin-right: 6px; }
</style>
