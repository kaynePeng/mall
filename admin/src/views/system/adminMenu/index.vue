<script setup lang="ts">
import { onMounted, ref, watch } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus, EditPen, Delete } from '@element-plus/icons-vue'
import PageWrap from '../../../components/PageWrap.vue'
import DataTable from '../../../components/DataTable.vue'
import BaseDialog from '../../../components/BaseDialog.vue'
import TableAction from '../../../components/TableAction.vue'
import IconSelect from '../../../components/IconSelect.vue'
import type { ColumnConfig } from '../../../components/table.types'
import { adminMenuTreeAll, adminMenuCreate, adminMenuUpdate, adminMenuDelete } from '../../../api'

interface MenuNode {
  id: number
  parentId: number
  title: string
  path?: string
  component?: string
  icon?: string
  perm?: string
  visible?: number
  sort: number
  status: number
  children?: MenuNode[]
}
interface MenuForm {
  id?: number
  parentId: number
  title: string
  path?: string
  component?: string
  icon?: string
  perm?: string
  visible: number
  sort: number
  status: number
}

/** 列配置：树形字段（row-key / tree-props / default-expand-all）由 DataTable 透传给 el-table */
const columns: ColumnConfig[] = [
  { prop: 'title',     label: '菜单名称',  minWidth: 200 },
  { prop: 'path',      label: '路由地址',  minWidth: 200 },
  { prop: 'component', label: '组件地址',  minWidth: 240 },
  { prop: 'icon',      label: '图标',      width: 120 },
  { prop: 'perm',      label: '权限码',    minWidth: 150 },
  { prop: 'visible',   label: '侧栏',      width: 80,  slot: 'visible' },
  { prop: 'sort',      label: '排序',      width: 80 },
  { prop: 'status',    label: '状态',      width: 100, slot: 'status' },
  { label: '操作',     align: 'center',    width: 150, slot: 'ops', fixed: 'right' }
]

const loading = ref(false)
const tree = ref<MenuNode[]>([])

const dialogVisible = ref(false)
const saving = ref(false)
const form = ref<MenuForm>(emptyForm())
/** 路由地址是否被手改过：没改过就一直跟着组件地址走，改过就不再覆盖 */
const pathEdited = ref(false)
/** 父菜单下拉：只列已存在的节点（顶层用 0 表示） */
const parentOptions = ref<{ id: number; title: string; children?: unknown[] }[]>([])

/** 组件地址 → 默认路由地址：/ + 去掉 .vue 与末尾 /index（system/adminAccount/index → /system/adminAccount） */
function pathFromComponent(comp?: string): string {
  return '/' + String(comp || '').trim()
    .replace(/^\/+/, '')
    .replace(/\.vue$/, '')
    .replace(/\/index$/, '')
}

function emptyForm(): MenuForm {
  return { parentId: 0, title: '', path: '', component: '', icon: '', perm: '', visible: 1, sort: 0, status: 1 }
}

async function load() {
  loading.value = true
  try {
    tree.value = (await adminMenuTreeAll()) || []
    parentOptions.value = [{ id: 0, title: '顶级菜单', children: tree.value }]
  } finally {
    loading.value = false
  }
}

function openCreate(parent?: MenuNode) {
  form.value = { ...emptyForm(), parentId: parent?.id ?? 0 }
  pathEdited.value = false
  dialogVisible.value = true
}

function openEdit(row: MenuNode) {
  form.value = {
    id: row.id, parentId: row.parentId, title: row.title, path: row.path,
    component: row.component, icon: row.icon, perm: row.perm, visible: row.visible ?? 1, sort: row.sort, status: row.status
  }
  // 编辑已有菜单：路由地址保留库里原值，不再跟着组件地址自动变
  pathEdited.value = !!row.path
  dialogVisible.value = true
}

/** 组件地址变动时把路由地址带出来（手改过路由地址后不再自动覆盖） */
watch(() => form.value.component, (v) => {
  if (!pathEdited.value) form.value.path = pathFromComponent(v)
})

async function save() {
  if (!form.value.title) {
    ElMessage.warning('菜单名称不能为空')
    return
  }
  saving.value = true
  try {
    if (form.value.id) {
      await adminMenuUpdate(form.value.id, form.value)
    } else {
      await adminMenuCreate(form.value)
    }
    ElMessage.success('已保存，重新登录或刷新后生效')
    dialogVisible.value = false
    await load()
  } finally {
    saving.value = false
  }
}

async function remove(row: MenuNode) {
  await ElMessageBox.confirm(`确定删除菜单「${row.title}」吗？`, '删除菜单', { type: 'warning' })
  await adminMenuDelete(row.id)
  ElMessage.success('已删除')
  await load()
}

onMounted(load)
</script>

<template>
  <PageWrap>
    <template #header>
      <span class="page-title">菜单管理</span>
      <el-button type="primary" :icon="Plus" @click="openCreate()">新增菜单</el-button>
    </template>

    <el-alert type="info" :closable="false" style="margin-bottom: 12px"
              title="菜单驱动前端动态路由：组件地址填相对 src/views 的路径（如 system/adminAccount/index）；父级分组菜单可不填组件。" />

    <DataTable :columns="columns" :data="tree" :loading="loading" :show-pager="false"
               row-key="id" default-expand-all :tree-props="{ children: 'children' }">
      <template #visible="{ row }">
        <el-tag :type="row.visible === 0 ? 'info' : 'success'" size="small" effect="plain">
          {{ row.visible === 0 ? '隐藏' : '显示' }}
        </el-tag>
      </template>
      <template #status="{ row }">
        <el-tag :type="row.status === 1 ? 'success' : 'info'" size="small" effect="plain">
          {{ row.status === 1 ? '启用' : '停用' }}
        </el-tag>
      </template>
      <template #ops="{ row }">
        <TableAction name="新增子菜单" :icon="Plus" @click="openCreate(row)" />
        <TableAction name="编辑" :icon="EditPen" @click="openEdit(row)" />
        <TableAction name="删除" :icon="Delete" type="danger" @click="remove(row)" />
      </template>
    </DataTable>

    <BaseDialog v-model="dialogVisible" :title="form.id ? '编辑菜单' : '新增菜单'" width="620px"
                :confirm-loading="saving" confirm-text="保存" @confirm="save">
      <el-form label-width="96px">
        <el-form-item label="父菜单">
          <el-tree-select v-model="form.parentId" :data="parentOptions" check-strictly
                          :props="{ label: 'title', children: 'children' }"
                          node-key="id" style="width: 100%" />
        </el-form-item>
        <el-form-item label="菜单名称" required>
          <el-input v-model="form.title" maxlength="32" />
        </el-form-item>
        <el-form-item label="组件地址">
          <el-input v-model="form.component" maxlength="255" placeholder="如 system/adminAccount/index" />
        </el-form-item>
        <el-form-item label="路由地址">
          <el-input v-model="form.path" maxlength="128" placeholder="默认按组件地址生成，如 /system/adminAccount"
                    @input="pathEdited = true" />
        </el-form-item>
        <el-form-item label="图标">
          <IconSelect v-model="form.icon" style="width: 100%" />
        </el-form-item>
        <el-form-item label="权限码">
          <el-input v-model="form.perm" maxlength="64" placeholder="如 system:account；留空表示无需权限" />
        </el-form-item>
        <el-form-item label="侧栏显示">
          <el-switch v-model="form.visible" :active-value="1" :inactive-value="0"
                     active-text="显示" inactive-text="隐藏（只注册路由，不进侧栏）" />
        </el-form-item>
        <el-form-item label="排序">
          <el-input-number v-model="form.sort" :min="0" />
        </el-form-item>
        <el-form-item label="状态">
          <el-switch v-model="form.status" :active-value="1" :inactive-value="0"
                     active-text="启用" inactive-text="停用" />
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
/* 操作列三个图标按钮等距排列 */
:deep(.el-table .cell .table-action + .table-action) { margin-left: 0; }
</style>
