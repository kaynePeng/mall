<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { ArrowDown, ArrowUp, Delete, EditPen, Plus } from '@element-plus/icons-vue'
import PageWrap from '../../components/PageWrap.vue'
import DataTable from '../../components/DataTable.vue'
import BaseDialog from '../../components/BaseDialog.vue'
import TableAction from '../../components/TableAction.vue'
import RemoteSelect from '../../components/RemoteSelect.vue'
import type { ColumnConfig } from '../../components/table.types'
import { adminBannerDelete, adminBannerList, adminBannerSave, adminBannerStatus, adminUpload, adminGoodsList } from '../../api'

interface BannerRow { id?: number; image: string; link?: string | number; sort?: number; status?: number }

const columns: ColumnConfig[] = [
  { prop: 'image',  label: '图片',     width: 160, slot: 'image' },
  { prop: 'link',   label: '跳转商品', minWidth: 160, slot: 'link' },
  { prop: 'sort',   label: '排序',     width: 100 },
  { prop: 'status', label: '启用',     width: 100, slot: 'status' },
  { label: '操作',  align: 'center',   width: 190, slot: 'ops', fixed: 'right' }
]

const rows = ref<BannerRow[]>([])
const loading = ref(false)
const dialogVisible = ref(false)
const saving = ref(false)
const form = ref<BannerRow>({ image: '', link: '', sort: 0, status: 1 })
/** 商品 id → 名称，列表里把 link 翻成商品名，不用再让运营记 id */
const goodsNames = ref<Record<string, string>>({})

async function load() {
  loading.value = true
  try {
    rows.value = (await adminBannerList()) || []
  } finally {
    loading.value = false
  }
}

/** 拉一页商品做 id→名称映射（商品量大时也只用于列表展示，取 200 条足够） */
async function loadGoodsNames() {
  try {
    const res = await adminGoodsList({ page: 1, pageSize: 200 })
    const map: Record<string, string> = {}
    for (const g of res?.list || []) map[String(g.id)] = g.name
    goodsNames.value = map
  } catch {
    goodsNames.value = {}
  }
}

const goodsName = (link?: string | number) => (link ? goodsNames.value[String(link)] || `商品 #${link}` : '')

function openCreate() {
  form.value = { image: '', link: '', sort: 0, status: 1 }
  dialogVisible.value = true
}

function openEdit(row: BannerRow) {
  form.value = { ...row }
  dialogVisible.value = true
}

async function pickImage(file: { raw?: File }) {
  if (!file.raw) return
  form.value.image = (await adminUpload(file.raw)).url
  ElMessage.success('图片已上传')
}

async function save() {
  if (!form.value.image) {
    ElMessage.warning('请上传轮播图')
    return
  }
  saving.value = true
  try {
    // 下拉给的是数字 id，库里 link 是字符串，落库前统一转一次
    await adminBannerSave({ ...form.value, link: form.value.link ? String(form.value.link) : '' })
    ElMessage.success('已保存')
    dialogVisible.value = false
    await Promise.all([load(), loadGoodsNames()])
  } finally {
    saving.value = false
  }
}

async function move(row: BannerRow, dir: -1 | 1) {
  const list = [...rows.value]
  const index = list.findIndex((r) => r.id === row.id)
  const target = index + dir
  if (index < 0 || target < 0 || target >= list.length) return
  ;[list[index], list[target]] = [list[target], list[index]]
  // 相邻 sort 相同时交换值不生效，按新顺序重排成 10 的整数倍
  const changed = list.filter((r, i) => (r.sort ?? 0) !== i * 10)
  await Promise.all(changed.map((r) => adminBannerSave({ ...r, sort: list.indexOf(r) * 10 })))
  await load()
}

async function toggle(row: BannerRow, value: number) {
  try {
    await adminBannerStatus(row.id as number, value)
    row.status = value
  } catch {
    row.status = value === 1 ? 0 : 1
  }
}

async function remove(row: BannerRow) {
  await ElMessageBox.confirm('确定删除这张轮播图吗？删除后无法恢复。', '删除轮播', { type: 'warning' })
  await adminBannerDelete(row.id as number)
  ElMessage.success('已删除')
  await load()
}

onMounted(async () => {
  await Promise.all([load(), loadGoodsNames()])
})
</script>

<template>
  <PageWrap>
    <template #header>
      <span class="page-title">首页轮播</span>
      <el-button type="primary" :icon="Plus" @click="openCreate">新增轮播</el-button>
    </template>

    <DataTable :columns="columns" :data="rows" :loading="loading" :show-pager="false">
      <template #image="{ row }">
        <el-image :src="row.image" fit="cover" class="thumb" />
      </template>
      <template #link="{ row }">
        <span>{{ goodsName(row.link) || '—' }}</span>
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

    <BaseDialog v-model="dialogVisible" title="轮播图" width="520px"
                :confirm-loading="saving" confirm-text="保存" @confirm="save">
      <el-form label-width="96px">
        <el-form-item label="图片" required>
          <div class="upload-row">
            <el-image v-if="form.image" :src="form.image" fit="cover" class="thumb" />
            <el-upload :show-file-list="false" :auto-upload="false" accept="image/*" :on-change="pickImage">
              <el-button>上传图片</el-button>
            </el-upload>
          </div>
        </el-form-item>
        <el-form-item label="跳转商品">
          <RemoteSelect v-model="form.link" url="/admin/goods/list"
                        :params="{ page: 1, pageSize: 100 }"
                        label-field="name" value-field="id" search-param="keyword"
                        placeholder="输入商品名称搜索" style="width: 100%" />
        </el-form-item>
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
.thumb {
  width: 130px;
  height: 64px;
  border-radius: 6px;
}
.upload-row {
  display: flex;
  align-items: center;
  gap: 12px;
}
</style>
