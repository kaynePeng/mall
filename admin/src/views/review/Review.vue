<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { ChatLineRound, Delete, Search } from '@element-plus/icons-vue'
import PageWrap from '../../components/PageWrap.vue'
import DataTable from '../../components/DataTable.vue'
import TableAction from '../../components/TableAction.vue'
import { DEFAULT_PAGE_SIZE } from '../../utils/constants'
import type { ColumnConfig } from '../../components/table.types'
import { adminReviewDelete, adminReviewList, adminReviewReply, adminReviewStatus } from '../../api'

interface ReviewRow {
  id: number
  goodsId: number
  goodsName?: string
  nickname?: string
  rating: number
  content: string
  images?: string[]
  anonymous?: boolean
  reply?: string
  status: number
  createdAt: string
}

const columns: ColumnConfig[] = [
  { prop: 'goodsName', label: '商品', minWidth: 150 },
  { prop: 'nickname', label: '用户', width: 150, slot: 'user' },
  { prop: 'rating', label: '评分', width: 130, slot: 'rating' },
  { prop: 'content', label: '评价内容', minWidth: 240 },
  { prop: 'images', label: '图片', width: 150, slot: 'images' },
  { prop: 'reply', label: '商家回复', minWidth: 180, slot: 'reply' },
  { prop: 'createdAt', label: '评价时间', minWidth: 170 },
  { prop: 'status', label: '显示', width: 80, slot: 'status' },
  { label: '操作', align: 'center', width: 150, slot: 'ops', fixed: 'right' }
]

const rows = ref<ReviewRow[]>([])
const total = ref(0)
const page = ref(1)
const size = ref(DEFAULT_PAGE_SIZE)
const keyword = ref('')
const status = ref<number | undefined>(undefined)
const loading = ref(false)

async function load() {
  loading.value = true
  try {
    const data = await adminReviewList({
      page: page.value,
      size: size.value,
      keyword: keyword.value || undefined,
      status: status.value
    })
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
  status.value = undefined
  search()
}

async function toggle(row: ReviewRow, value: number) {
  try {
    await adminReviewStatus(row.id, value)
    row.status = value
  } catch {
    row.status = value === 1 ? 0 : 1
  }
}

async function reply(row: ReviewRow) {
  const result = await ElMessageBox.prompt('回复会展示在商品详情页评价下方', '回复评价', {
    inputValue: row.reply || '',
    inputPlaceholder: '填写回复内容',
    inputValidator: (v: string) => (v.trim() ? true : '请填写回复内容')
  }).catch(() => null)
  if (!result) return
  await adminReviewReply(row.id, result.value.trim())
  ElMessage.success('已回复')
  await load()
}

async function remove(row: ReviewRow) {
  await ElMessageBox.confirm('确定删除这条评价吗？删除后商品详情不再展示。', '删除评价', { type: 'warning' })
  await adminReviewDelete(row.id)
  ElMessage.success('已删除')
  await load()
}

onMounted(load)
</script>

<template>
  <PageWrap>
    <template #header>
      <span class="page-title">评价管理</span>
    </template>

    <div class="filters">
      <el-input v-model="keyword" placeholder="评价内容关键词" clearable style="width: 220px" @keyup.enter="search" />
      <el-select v-model="status" placeholder="全部状态" clearable style="width: 140px">
        <el-option label="显示中" :value="1" />
        <el-option label="已隐藏" :value="0" />
      </el-select>
      <el-button type="primary" :icon="Search" @click="search">查询</el-button>
      <el-button @click="reset">重置</el-button>
    </div>

    <DataTable v-model:page="page" v-model:size="size" :columns="columns" :data="rows" :loading="loading"
               :total="total" show-pager @change="load">
      <template #rating="{ row }">
        <el-rate :model-value="row.rating" disabled />
      </template>
      <template #user="{ row }">
        <span>{{ row.nickname || '—' }}</span>
        <el-tag v-if="row.anonymous" size="small" type="info" class="anonymous-tag">匿名</el-tag>
      </template>
      <template #reply="{ row }">
        <span>{{ row.reply || '—' }}</span>
      </template>
      <template #images="{ row }">
        <div v-if="row.images?.length" class="review-images">
          <el-image v-for="img in row.images.slice(0, 3)" :key="img" :src="img" :preview-src-list="row.images"
                    fit="cover" class="review-image" preview-teleported />
          <span v-if="row.images.length > 3" class="review-more">+{{ row.images.length - 3 }}</span>
        </div>
        <span v-else>—</span>
      </template>
      <template #status="{ row }">
        <el-switch :model-value="row.status" :active-value="1" :inactive-value="0"
                   @change="(v: number) => toggle(row, v)" />
      </template>
      <template #ops="{ row }">
        <TableAction name="回复" :icon="ChatLineRound" type="primary" @click="reply(row)" />
        <TableAction name="删除" :icon="Delete" type="danger" @click="remove(row)" />
      </template>
    </DataTable>
  </PageWrap>
</template>

<style scoped>
.page-title { margin-right: auto; font-size: 16px; font-weight: 600; color: var(--ui-text-1); }
.filters { display: flex; gap: 10px; margin-bottom: 14px; }
.review-images { display: flex; align-items: center; gap: 4px; }
.review-image { width: 44px; height: 44px; border-radius: 4px; }
.review-more { font-size: 12px; color: var(--ui-text-3); }
.anonymous-tag { margin-left: 6px; }
</style>
