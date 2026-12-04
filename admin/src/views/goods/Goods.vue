<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus, Search, EditPen, Delete } from '@element-plus/icons-vue'
import PageWrap from '../../components/PageWrap.vue'
import DataTable from '../../components/DataTable.vue'
import BaseDialog from '../../components/BaseDialog.vue'
import TableAction from '../../components/TableAction.vue'
import type { ColumnConfig } from '../../components/table.types'
import { DEFAULT_PAGE_SIZE } from '../../utils/constants'
import {
  adminGoodsList, adminGoodsDetail, adminGoodsSave, adminGoodsStatus, adminGoodsDelete,
  adminCategoryList, adminUpload
} from '../../api'

interface GoodsRow {
  id: number; categoryId: number; categoryName?: string; name: string; cover: string
  price: number; stock: number; sales: number; status: number; sort: number
}
interface SkuLine { id?: number; spec: string; price: number; stock: number; status?: number }
interface GoodsForm {
  id?: number; categoryId: number; name: string; subtitle?: string; cover: string; videoUrl?: string
  price: number; originPrice?: number; tags?: string; detail?: string; sort?: number; status?: number
  images: string[]; skus: SkuLine[]
}

const columns: ColumnConfig[] = [
  { prop: 'cover',        label: '封面', width: 96, slot: 'cover', showOverflowTooltip: false },
  { prop: 'name',         label: '商品', minWidth: 220 },
  { prop: 'categoryName', label: '分类', width: 110 },
  { prop: 'price',        label: '售价', width: 110, slot: 'price' },
  { prop: 'stock',        label: '库存', width: 90 },
  { prop: 'sales',        label: '已售', width: 90 },
  { prop: 'status',       label: '上架', width: 86, slot: 'status' },
  { label: '操作',        align: 'center', width: 110, slot: 'ops', fixed: 'right' }
]

/** 规格行（弹框内的可编辑小表格，同样走 DataTable，保持输入控件风格一致） */
const skuColumns: ColumnConfig[] = [
  { prop: 'spec',  label: '规格名', minWidth: 140, slot: 'spec' },
  { prop: 'price', label: '单价（元）', width: 150, slot: 'price' },
  { prop: 'stock', label: '库存', width: 130, slot: 'stock' },
  { label: '',     width: 70, slot: 'skuOps' }
]

const loading = ref(false)
const rows = ref<GoodsRow[]>([])
const total = ref(0)
const page = ref(1)
const size = ref(DEFAULT_PAGE_SIZE)
const keyword = ref('')
const categoryId = ref<number | undefined>(undefined)
const status = ref<number | undefined>(undefined)
const categories = ref<{ id?: number; name: string }[]>([])

const dialogVisible = ref(false)
const saving = ref(false)
const form = ref<GoodsForm>(emptyForm())
const priceYuan = ref<number | undefined>(0)
const originYuan = ref<number | undefined>(undefined)

// 库里存分，界面按元编辑，换算只在这两个函数里
const centToYuan = (cent?: number) => (cent == null ? undefined : cent / 100)
const yuanToCent = (yuan?: number) => (yuan == null ? undefined : Math.round(yuan * 100))

function emptyForm(): GoodsForm {
  return {
    categoryId: 0, name: '', subtitle: '', cover: '', videoUrl: '', price: 0,
    originPrice: undefined, tags: '', detail: '', sort: 0, status: 1,
    images: [], skus: [{ spec: '', price: 0, stock: 0, status: 1 }]
  }
}

async function load() {
  loading.value = true
  try {
    const data = await adminGoodsList({
      page: page.value, pageSize: size.value,
      keyword: keyword.value || undefined,
      categoryId: categoryId.value,
      status: status.value
    })
    rows.value = data.list
    total.value = data.total
  } finally {
    loading.value = false
  }
}

async function loadCategories() {
  categories.value = (await adminCategoryList().catch(() => [])) || []
}

function search() {
  page.value = 1
  load()
}

function reset() {
  keyword.value = ''
  categoryId.value = undefined
  status.value = undefined
  search()
}

async function openCreate() {
  form.value = emptyForm()
  priceYuan.value = 0
  originYuan.value = undefined
  await loadCategories()
  form.value.categoryId = (categories.value[0]?.id as number) || 0
  dialogVisible.value = true
}

async function openEdit(row: GoodsRow) {
  const detail = await adminGoodsDetail(row.id)
  form.value = {
    ...detail,
    images: detail.images || [],
    skus: detail.skus?.length ? detail.skus : [{ spec: '', price: 0, stock: 0, status: 1 }]
  }
  priceYuan.value = centToYuan(detail.price)
  originYuan.value = centToYuan(detail.originPrice ?? undefined)
  await loadCategories()
  dialogVisible.value = true
}

async function save() {
  if (!form.value.name || !form.value.categoryId || !form.value.cover) {
    ElMessage.warning('商品名称、分类、封面图为必填')
    return
  }
  saving.value = true
  try {
    await adminGoodsSave({ ...form.value, price: yuanToCent(priceYuan.value) ?? 0, originPrice: yuanToCent(originYuan.value) })
    ElMessage.success('已保存')
    dialogVisible.value = false
    await load()
  } finally {
    saving.value = false
  }
}

async function toggleStatus(row: GoodsRow, value: number) {
  try {
    await adminGoodsStatus(row.id, value)
    row.status = value
    ElMessage.success(value === 1 ? '已上架' : '已下架')
  } catch {
    row.status = value === 1 ? 0 : 1
  }
}

async function remove(row: GoodsRow) {
  await ElMessageBox.confirm(`确定删除「${row.name}」吗？`, '删除商品', { type: 'warning' })
  await adminGoodsDelete(row.id)
  ElMessage.success('已删除')
  await load()
}

async function pickCover(file: { raw?: File }) {
  if (!file.raw) return
  form.value.cover = (await adminUpload(file.raw)).url
  ElMessage.success('封面已上传')
}

async function pickVideo(file: { raw?: File }) {
  if (!file.raw) return
  form.value.videoUrl = (await adminUpload(file.raw)).url
  ElMessage.success('视频已上传')
}

async function addGallery(file: { raw?: File }) {
  if (!file.raw) return
  form.value.images.push((await adminUpload(file.raw)).url)
}

const skuPriceYuan = (sku: SkuLine) => centToYuan(sku.price)
function onSkuPrice(sku: SkuLine, yuan?: number) {
  sku.price = yuanToCent(yuan) ?? 0
}

onMounted(async () => {
  await Promise.all([load(), loadCategories()])
})
</script>

<template>
  <PageWrap>
    <template #header>
      <span class="page-title">商品管理</span>
      <el-button type="primary" :icon="Plus" @click="openCreate">新增商品</el-button>
    </template>

    <div class="filter-bar">
      <el-form inline @submit.prevent>
        <el-form-item label="关键词">
          <el-input v-model="keyword" placeholder="商品名称" clearable style="width: 200px" @keyup.enter="search" />
        </el-form-item>
        <el-form-item label="分类">
          <el-select v-model="categoryId" clearable placeholder="全部" style="width: 150px">
            <el-option v-for="c in categories" :key="c.id" :label="c.name" :value="c.id as number" />
          </el-select>
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="status" clearable placeholder="全部" style="width: 130px">
            <el-option label="已上架" :value="1" />
            <el-option label="已下架" :value="0" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" :icon="Search" @click="search">查询</el-button>
          <el-button @click="reset">重置</el-button>
        </el-form-item>
      </el-form>
    </div>

    <DataTable v-model:page="page" v-model:size="size" :columns="columns" :data="rows"
               :loading="loading" :total="total" @change="load">
      <template #cover="{ row }">
        <el-image :src="row.cover" fit="cover" class="thumb" />
      </template>
      <template #price="{ row }">¥ {{ (row.price / 100).toFixed(2) }}</template>
      <template #status="{ row }">
        <el-switch :model-value="row.status" :active-value="1" :inactive-value="0"
                   @change="(v: number) => toggleStatus(row, v)" />
      </template>
      <template #ops="{ row }">
        <TableAction name="编辑" :icon="EditPen" @click="openEdit(row)" />
        <TableAction name="删除" :icon="Delete" type="danger" @click="remove(row)" />
      </template>
    </DataTable>

    <BaseDialog v-model="dialogVisible" :title="form.id ? '编辑商品' : '新增商品'" width="780px"
                :confirm-loading="saving" confirm-text="保存" @confirm="save">
      <el-form label-width="96px">
        <el-form-item label="商品名称" required>
          <el-input v-model="form.name" maxlength="128" />
        </el-form-item>
        <el-form-item label="卖点副标题">
          <el-input v-model="form.subtitle" maxlength="255" />
        </el-form-item>
        <el-form-item label="分类" required>
          <el-select v-model="form.categoryId" style="width: 220px">
            <el-option v-for="c in categories" :key="c.id" :label="c.name" :value="c.id as number" />
          </el-select>
        </el-form-item>
        <el-form-item label="封面图" required>
          <div class="upload-row">
            <el-image v-if="form.cover" :src="form.cover" fit="cover" class="thumb" />
            <el-upload :show-file-list="false" :auto-upload="false" accept="image/*" :on-change="pickCover">
              <el-button>上传图片</el-button>
            </el-upload>
          </div>
        </el-form-item>
        <el-form-item label="主视频">
          <div class="upload-row">
            <video v-if="form.videoUrl" :src="form.videoUrl" controls class="video-thumb" />
            <el-upload :show-file-list="false" :auto-upload="false" accept="video/*" :on-change="pickVideo">
              <el-button>上传视频</el-button>
            </el-upload>
            <el-button v-if="form.videoUrl" link type="danger" @click="form.videoUrl = ''">移除</el-button>
          </div>
        </el-form-item>
        <el-form-item label="售价（元）" required>
          <el-input-number v-model="priceYuan" :min="0" :precision="2" :step="1" />
        </el-form-item>
        <el-form-item label="划线价（元）">
          <el-input-number v-model="originYuan" :min="0" :precision="2" :step="1" />
        </el-form-item>
        <el-form-item label="标签">
          <el-input v-model="form.tags" placeholder="多个标签用英文逗号分隔" />
        </el-form-item>
        <el-form-item label="排序号">
          <el-input-number v-model="form.sort" :min="0" />
        </el-form-item>
        <el-form-item label="详情">
          <el-input v-model="form.detail" type="textarea" :rows="4" />
        </el-form-item>
        <el-form-item label="图集">
          <div class="gallery">
            <div v-for="(img, i) in form.images" :key="img + i" class="gallery__item">
              <el-image :src="img" fit="cover" class="thumb" />
              <el-button link type="danger" @click="form.images.splice(i, 1)">移除</el-button>
            </div>
            <el-upload :show-file-list="false" :auto-upload="false" accept="image/*" :on-change="addGallery">
              <el-button>添加图片</el-button>
            </el-upload>
          </div>
        </el-form-item>
        <el-form-item label="规格">
          <div class="sku-box">
            <DataTable :columns="skuColumns" :data="form.skus" :show-pager="false">
              <template #spec="{ row }">
                <el-input v-model="row.spec" placeholder="如 标准版 / 升级版" />
              </template>
              <template #price="{ row }">
                <el-input-number :model-value="skuPriceYuan(row)" :min="0" :precision="2" size="small"
                                 @update:model-value="(v?: number) => onSkuPrice(row, v)" />
              </template>
              <template #stock="{ row }">
                <el-input-number v-model="row.stock" :min="0" size="small" />
              </template>
              <template #skuOps="{ row }">
                <TableAction name="删除规格" :icon="Delete" type="danger" @click="form.skus.splice(form.skus.indexOf(row), 1)" />
              </template>
            </DataTable>
            <el-button link type="primary" style="margin-top: 8px"
                       @click="form.skus.push({ spec: '', price: 0, stock: 0, status: 1 })">+ 添加规格</el-button>
          </div>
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
.upload-row {
  display: flex;
  align-items: center;
  gap: 12px;
}
.thumb {
  /* 块级 + 定宽：行内元素会让 cell 的 nowrap/ellipsis 生效，图片右侧多出一串「...」 */
  display: block;
  width: 64px;
  height: 64px;
  border-radius: 6px;
  overflow: hidden;
}
.video-thumb {
  width: 120px;
  height: 68px;
  border-radius: 6px;
  background: #000;
}
.gallery {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
  align-items: center;
}
.gallery__item {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 4px;
}
.sku-box { width: 100%; }
</style>
