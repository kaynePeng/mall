<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus, EditPen, Delete, Lock } from '@element-plus/icons-vue'
import PageWrap from '../../../components/PageWrap.vue'
import DataTable from '../../../components/DataTable.vue'
import BaseDialog from '../../../components/BaseDialog.vue'
import TableAction from '../../../components/TableAction.vue'
import type { ColumnConfig } from '../../../components/table.types'
import {
  adminRoleList, adminRoleCreate, adminRoleUpdate, adminRoleDelete,
  adminRoleMenus, adminRoleMenusSave, adminMenuTreeAll
} from '../../../api'

interface RoleRow {
  id: number
  roleCode: string
  roleName: string
  status: number
  remark?: string
  menuIds?: number[]
}
interface RoleForm {
  id?: number
  roleCode: string
  roleName: string
  status: number
  remark?: string
}
interface MenuNode {
  id: number
  title: string
  perm?: string
  children?: MenuNode[]
}

const columns: ColumnConfig[] = [
  { prop: 'roleCode', label: '角色编码',   minWidth: 180 },
  { prop: 'roleName', label: '角色名称',   minWidth: 160 },
  { prop: 'menuIds',  label: '授权菜单数', width: 120, slot: 'menuCount', align: 'center' },
  { prop: 'status',   label: '状态',       width: 100, slot: 'status' },
  { prop: 'remark',   label: '备注',       minWidth: 180 },
  { label: '操作',    align: 'center',     width: 170, slot: 'ops', fixed: 'right' }
]

const loading = ref(false)
const rows = ref<RoleRow[]>([])

const dialogVisible = ref(false)
const saving = ref(false)
const form = ref<RoleForm>(emptyForm())

const grantVisible = ref(false)
const grantSaving = ref(false)
const grantRole = ref<RoleRow | null>(null)
const menuTree = ref<MenuNode[]>([])
const checkedMenuIds = ref<number[]>([])
const treeRef = ref<any>(null)

function emptyForm(): RoleForm {
  return { roleCode: '', roleName: '', status: 1, remark: '' }
}

async function load() {
  loading.value = true
  try {
    rows.value = (await adminRoleList()) || []
  } finally {
    loading.value = false
  }
}

function openCreate() {
  form.value = emptyForm()
  dialogVisible.value = true
}

function openEdit(row: RoleRow) {
  form.value = { id: row.id, roleCode: row.roleCode, roleName: row.roleName, status: row.status, remark: row.remark }
  dialogVisible.value = true
}

async function save() {
  if (!form.value.roleCode || !form.value.roleName) {
    ElMessage.warning('角色编码与名称必填')
    return
  }
  saving.value = true
  try {
    if (form.value.id) {
      await adminRoleUpdate(form.value.id, form.value)
    } else {
      await adminRoleCreate(form.value)
    }
    ElMessage.success('已保存')
    dialogVisible.value = false
    await load()
  } finally {
    saving.value = false
  }
}

async function remove(row: RoleRow) {
  await ElMessageBox.confirm(`确定删除角色「${row.roleName}」吗？其授权会一并清除。`, '删除角色', { type: 'warning' })
  await adminRoleDelete(row.id)
  ElMessage.success('已删除')
  await load()
}

/** 打开权限分配：菜单树 + 回显已授权菜单（父级半选交给 el-tree 自己处理） */
async function openGrant(row: RoleRow) {
  grantRole.value = row
  menuTree.value = (await adminMenuTreeAll()) || []
  const granted = (await adminRoleMenus(row.id)) || []
  grantVisible.value = true
  // 只回显叶子节点，父级由 el-tree 半选推导
  const leafIds = granted.filter((id) => !hasChild(id))
  checkedMenuIds.value = leafIds
  // 等树渲染完再设置勾选
  requestAnimationFrame(() => treeRef.value?.setCheckedKeys(leafIds, false))
}

function hasChild(id: number, nodes = menuTree.value): boolean {
  for (const n of nodes) {
    if (n.id === id) return !!n.children?.length
    if (n.children?.length && hasChild(id, n.children)) return true
  }
  return false
}

async function saveGrant() {
  if (!grantRole.value) return
  grantSaving.value = true
  try {
    const ids: number[] = [
      ...(treeRef.value?.getCheckedKeys() || []),
      ...(treeRef.value?.getHalfCheckedKeys() || [])
    ]
    await adminRoleMenusSave(grantRole.value.id, ids)
    ElMessage.success('授权已保存，相关账号刷新后生效')
    grantVisible.value = false
    await load()
  } finally {
    grantSaving.value = false
  }
}

onMounted(load)
</script>

<template>
  <PageWrap>
    <template #header>
      <span class="page-title">角色权限</span>
      <el-button type="primary" :icon="Plus" @click="openCreate">新增角色</el-button>
    </template>

    <el-alert type="info" :closable="false" style="margin-bottom: 12px"
              title="权限来自菜单：角色勾选菜单后，账号就获得该菜单及其 perm 权限码；不挂任何角色 = 超级管理员（全部可见）。" />

    <DataTable :columns="columns" :data="rows" :loading="loading" :show-pager="false">
      <template #menuCount="{ row }">{{ row.menuIds?.length || 0 }}</template>
      <template #status="{ row }">
        <el-tag :type="row.status === 1 ? 'success' : 'info'" size="small" effect="plain">
          {{ row.status === 1 ? '启用' : '停用' }}
        </el-tag>
      </template>
      <template #ops="{ row }">
        <TableAction name="分配权限" :icon="Lock" @click="openGrant(row)" />
        <TableAction name="编辑" :icon="EditPen" @click="openEdit(row)" />
        <TableAction name="删除" :icon="Delete" type="danger" @click="remove(row)" />
      </template>
    </DataTable>

    <BaseDialog v-model="dialogVisible" :title="form.id ? '编辑角色' : '新增角色'" width="520px"
                :confirm-loading="saving" confirm-text="保存" @confirm="save">
      <el-form label-width="96px">
        <el-form-item label="角色编码" required>
          <el-input v-model="form.roleCode" maxlength="64" placeholder="如 STORE_OPERATOR" />
        </el-form-item>
        <el-form-item label="角色名称" required>
          <el-input v-model="form.roleName" maxlength="64" />
        </el-form-item>
        <el-form-item label="状态">
          <el-switch v-model="form.status" :active-value="1" :inactive-value="0" active-text="启用" inactive-text="停用" />
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model="form.remark" type="textarea" :rows="2" maxlength="255" />
        </el-form-item>
      </el-form>
    </BaseDialog>

    <BaseDialog v-model="grantVisible" :title="`分配权限 · ${grantRole?.roleName || ''}`" width="560px"
                :confirm-loading="grantSaving" confirm-text="保存授权" @confirm="saveGrant">
      <div class="grant-tree">
        <el-tree ref="treeRef" :data="menuTree" show-checkbox node-key="id" default-expand-all
                 :props="{ label: 'title', children: 'children' }">
          <template #default="{ data }">
            <span>{{ data.title }}</span>
            <code v-if="data.perm" class="perm">{{ data.perm }}</code>
          </template>
        </el-tree>
      </div>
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
.grant-tree {
  border: 1px solid var(--el-border-color-lighter);
  border-radius: 6px;
  padding: 8px;
}
.perm {
  margin-left: 8px;
  font-size: 12px;
  color: var(--ui-text-3, #909399);
}
</style>
