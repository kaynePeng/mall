<script setup lang="ts">
import { computed, ref } from 'vue'
import { onLoad, onReachBottom } from '@dcloudio/uni-app'
import GoodsCard from '@/components/GoodsCard.vue'
import EmptyState from '@/components/EmptyState.vue'
import { getGoodsList } from '@/api/goods'
import type { Goods } from '@/api/types'

type SortKey = 'default' | 'sales_desc' | 'price_asc' | 'price_desc'

const keyword = ref('')
const goods = ref<Goods[]>([])
const searched = ref(false)
const layout = ref<'grid' | 'list'>('grid')
const sort = ref<SortKey>('default')
const page = ref(1)
const total = ref(0)
const loading = ref(false)
const HISTORY_KEY = 'mall_search_history'
const history = ref<string[]>([])

const filterVisible = ref(false)
const onlyStock = ref(false)
const minPriceInput = ref('')
const maxPriceInput = ref('')
const appliedMin = ref<number | undefined>(undefined)
const appliedMax = ref<number | undefined>(undefined)

const hotWords = ['蓝牙耳机', '机械键盘', '保温杯', '空气加湿器', '零食饼干', '移动电源', '毛巾', '男生T恤']

const priceActive = computed(() => sort.value === 'price_asc' || sort.value === 'price_desc')
const priceArrow = computed(() => (sort.value === 'price_desc' ? '↓' : '↑'))
const finished = computed(() => goods.value.length >= total.value)

function loadHistory() {
  try {
    history.value = (uni.getStorageSync(HISTORY_KEY) || []) as string[]
  } catch {
    history.value = []
  }
}

function saveHistory(kw: string) {
  history.value = [kw, ...history.value.filter((x) => x !== kw)].slice(0, 10)
  uni.setStorageSync(HISTORY_KEY, history.value)
}

function clearHistory() {
  uni.showModal({
    title: '清空历史搜索',
    content: '确定清空全部搜索历史吗？',
    success: (r) => {
      if (!r.confirm) return
      history.value = []
      uni.removeStorageSync(HISTORY_KEY)
    }
  })
}

async function fetchPage(reset: boolean) {
  if (loading.value) return
  if (!reset && finished.value) return
  loading.value = true
  try {
    const data = await getGoodsList({
      keyword: keyword.value,
      page: page.value,
      pageSize: 20,
      sort: sort.value,
      minPrice: appliedMin.value,
      maxPrice: appliedMax.value,
      onlyStock: onlyStock.value || undefined
    })
    goods.value = reset ? data.list : [...goods.value, ...data.list]
    total.value = data.total
    page.value += 1
  } catch {
    if (reset) {
      goods.value = []
      total.value = 0
    }
  } finally {
    loading.value = false
  }
}

async function doSearch(word?: string, keepInput = false) {
  const kw = (word ?? keyword.value).trim()
  if (!kw) {
    uni.showToast({ title: '请输入关键词', icon: 'none' })
    return
  }
  if (!keepInput) keyword.value = kw
  saveHistory(kw)
  searched.value = true
  page.value = 1
  goods.value = []
  total.value = 0
  await fetchPage(true)
}

function applySort(key: 'default' | 'sales' | 'price') {
  if (key === 'default') sort.value = 'default'
  if (key === 'sales') sort.value = 'sales_desc'
  if (key === 'price') sort.value = sort.value === 'price_asc' ? 'price_desc' : 'price_asc'
  page.value = 1
  goods.value = []
  total.value = 0
  fetchPage(true)
}

function openFilter() {
  minPriceInput.value = appliedMin.value == null ? '' : String(appliedMin.value / 100)
  maxPriceInput.value = appliedMax.value == null ? '' : String(appliedMax.value / 100)
  filterVisible.value = true
}

function parseYuan(value: string): number | undefined | null {
  if (!value.trim()) return undefined
  const num = Number(value)
  if (!Number.isFinite(num) || num < 0) return null
  return Math.round(num * 100)
}

function applyFilter() {
  const min = parseYuan(minPriceInput.value)
  const max = parseYuan(maxPriceInput.value)
  if (min === null || max === null) {
    uni.showToast({ title: '价格格式不正确', icon: 'none' })
    return
  }
  if (min != null && max != null && min > max) {
    uni.showToast({ title: '最低价不能高于最高价', icon: 'none' })
    return
  }
  appliedMin.value = min
  appliedMax.value = max
  filterVisible.value = false
  page.value = 1
  goods.value = []
  total.value = 0
  fetchPage(true)
}

function resetFilter() {
  minPriceInput.value = ''
  maxPriceInput.value = ''
  onlyStock.value = false
  appliedMin.value = undefined
  appliedMax.value = undefined
}

function onStockChange(e: any) {
  onlyStock.value = Boolean(e?.detail?.value)
}

function clearKeyword() {
  keyword.value = ''
  searched.value = false
  goods.value = []
  total.value = 0
}

onLoad((query) => {
  loadHistory()
  const kw = (query?.keyword as string) || ''
  if (kw) {
    keyword.value = kw
    doSearch(kw, true)
  }
})

onReachBottom(() => {
  if (searched.value) fetchPage(false)
})
</script>

<template>
  <view class="page">
    <view class="search-bar">
      <view class="search-bar__field">
        <text class="search-bar__icon">⌕</text>
        <input v-model="keyword" class="search-bar__input" placeholder="搜索商品关键词" confirm-type="search"
          @confirm="doSearch()" />
        <text v-if="keyword" class="search-bar__clear" @tap="clearKeyword">×</text>
      </view>
      <text class="search-bar__btn" @tap="doSearch()">搜索</text>
    </view>

    <template v-if="!searched">
      <view class="panel" v-if="history.length">
        <view class="panel__head">
          <text class="panel__title">历史搜索</text>
          <text class="panel__clear" @tap="clearHistory">清空</text>
        </view>
        <view class="chips">
          <text v-for="word in history" :key="word" class="chip" @tap="doSearch(word)">{{ word }}</text>
        </view>
      </view>

      <view class="panel">
        <view class="panel__head">
          <text class="panel__title">热门搜索</text>
          <text class="panel__fire">🔥</text>
        </view>
        <view class="chips">
          <text v-for="(word, index) in hotWords" :key="word" class="chip"
            :class="{ 'chip--hot': index < 3 }" @tap="doSearch(word)">{{ word }}</text>
        </view>
      </view>
    </template>

    <template v-else>
      <view class="filter">
        <view class="filter__sorts">
          <text class="filter__sort" :class="{ 'filter__sort--active': sort === 'default' }"
            @tap="applySort('default')">综合</text>
          <text class="filter__sort" :class="{ 'filter__sort--active': sort === 'sales_desc' }"
            @tap="applySort('sales')">销量</text>
          <text class="filter__sort" :class="{ 'filter__sort--active': priceActive }" @tap="applySort('price')">
            价格<span v-if="priceActive" class="filter__arrow">{{ priceArrow }}</span>
          </text>
        </view>
        <view class="filter__right">
          <text class="filter__btn" :class="{ 'filter__btn--on': appliedMin != undefined || appliedMax != undefined || onlyStock }"
            @tap="openFilter">筛选</text>
          <text class="filter__layout" @tap="layout = layout === 'grid' ? 'list' : 'grid'">
            {{ layout === 'grid' ? '列表' : '网格' }}
          </text>
        </view>
      </view>

      <view v-if="goods.length" class="results" :class="`results--${layout}`">
        <view v-for="item in goods" :key="item.id" class="results-col">
          <GoodsCard :goods="item" :layout="layout" />
        </view>
      </view>

      <view v-if="!goods.length && !loading" class="empty-wrap">
        <EmptyState text="没有找到相关商品，换个关键词试试" />
        <view class="empty-hot">
          <text v-for="word in hotWords.slice(0, 5)" :key="word" class="chip" @tap="doSearch(word)">{{ word }}</text>
        </view>
      </view>

      <view v-if="goods.length" class="load-more">
        {{ loading ? '加载中…' : finished ? '没有更多了' : '上拉加载更多' }}
      </view>
    </template>

    <view v-if="filterVisible" class="mask" @tap="filterVisible = false">
      <view class="sheet" @tap.stop>
        <view class="sheet__head">
          <text class="sheet__title">筛选</text>
          <text class="sheet__close" @tap="filterVisible = false">×</text>
        </view>
        <view class="sheet__section">
          <text class="sheet__label">价格区间（元）</text>
          <view class="price-range">
            <input v-model="minPriceInput" class="price-range__input" type="digit" placeholder="最低价" />
            <text class="price-range__split">—</text>
            <input v-model="maxPriceInput" class="price-range__input" type="digit" placeholder="最高价" />
          </view>
        </view>
        <view class="sheet__row">
          <text class="sheet__label">仅看有货</text>
          <switch :checked="onlyStock" color="#FF327E" @change="onStockChange" />
        </view>
        <view class="sheet__actions">
          <view class="sheet__reset" @tap="resetFilter">重置</view>
          <view class="sheet__apply" @tap="applyFilter">确定</view>
        </view>
      </view>
    </view>
  </view>
</template>

<style scoped lang="scss">
.search-bar {
  display: flex;
  align-items: center;
  gap: 16rpx;
  padding: 16rpx $page-padding;
  background: $bg-card;
  box-sizing: border-box;
  position: sticky;
  top: 0;
  z-index: 3;
}

.search-bar__field {
  flex: 1;
  min-width: 0;
  height: 64rpx;
  background: $bg-subtle;
  border-radius: $radius-pill;
  display: flex;
  align-items: center;
  gap: 8rpx;
  padding: 0 24rpx;
  box-sizing: border-box;
}

.search-bar__icon {
  font-size: 30rpx;
  color: $text-placeholder;
  flex-shrink: 0;
}

.search-bar__input {
  flex: 1;
  min-width: 0;
  width: 100%;
  height: 100%;
  padding: 0;
  font-size: 26rpx;
  background: transparent;
  border: 0;
  outline: none;
}

.search-bar__clear {
  font-size: 30rpx;
  color: $text-placeholder;
  padding: 0 4rpx;
  flex-shrink: 0;
}

.search-bar__btn {
  flex-shrink: 0;
  padding: 0 4rpx;
  font-size: 26rpx;
  color: $brand-color-deep;
  font-weight: 600;
}

.panel {
  margin: 20rpx $page-padding 0;
  background: $bg-card;
  border-radius: $radius-md;
  padding: 24rpx;
}

.panel__head {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.panel__title {
  font-size: 28rpx;
  font-weight: 600;
}

.panel__clear,
.panel__fire {
  font-size: 24rpx;
  color: $text-placeholder;
}

.chips {
  margin-top: 20rpx;
  display: flex;
  flex-wrap: wrap;
  gap: 14rpx;
}

.chip {
  padding: 10rpx 24rpx;
  background: $bg-subtle;
  border-radius: $radius-pill;
  font-size: 24rpx;
  color: $text-secondary;
}

.chip--hot {
  color: $brand-color-deep;
  background: $brand-color-weak;
}

.filter {
  position: sticky;
  top: 96rpx;
  z-index: 2;
  display: flex;
  align-items: center;
  padding: 16rpx $page-padding;
  background: $bg-card;
  border-bottom: 1rpx solid $border-color;
}

.filter__sorts {
  flex: 1;
  display: flex;
  gap: 40rpx;
}

.filter__sort {
  font-size: 26rpx;
  color: $text-secondary;
}

.filter__sort--active {
  color: $brand-color-deep;
  font-weight: 700;
}

.filter__arrow {
  font-size: 20rpx;
  margin-left: 2rpx;
}

.filter__right {
  display: flex;
  align-items: center;
  gap: 20rpx;
}

.filter__btn {
  font-size: 24rpx;
  color: $text-secondary;
}

.filter__btn--on {
  color: $brand-color-deep;
  font-weight: 600;
}

.filter__layout {
  font-size: 30rpx;
  color: $text-secondary;
}

.results {
  padding: 16rpx;
  display: flex;
  flex-wrap: wrap;
}

.results-col {
  width: 50%;
  min-width: 0;
  box-sizing: border-box;
  padding-right: 16rpx;
  align-self: flex-start;
}

.results-col:nth-child(2n) {
  padding-right: 0;
}

.results--list .results-col {
  width: 100%;
  padding-right: 0;
}

.empty-wrap {
  padding-bottom: 24rpx;
}

.empty-hot {
  display: flex;
  flex-wrap: wrap;
  justify-content: center;
  gap: 14rpx;
  padding: 0 $page-padding;
}

.load-more {
  padding: 20rpx 0 40rpx;
  text-align: center;
  font-size: 22rpx;
  color: $text-placeholder;
}

.mask {
  position: fixed;
  inset: 0;
  background: rgba(0, 0, 0, 0.45);
  z-index: 20;
  display: flex;
  align-items: flex-end;
}

.sheet {
  width: 100%;
  background: $bg-card;
  border-radius: $radius-md $radius-md 0 0;
  padding: 28rpx $page-padding calc(28rpx + env(safe-area-inset-bottom));
}

.sheet__head {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.sheet__title {
  font-size: 30rpx;
  font-weight: 700;
}

.sheet__close {
  font-size: 38rpx;
  color: $text-placeholder;
}

.sheet__section {
  margin-top: 24rpx;
}

.sheet__label {
  font-size: 26rpx;
  color: $text-secondary;
}

.price-range {
  display: flex;
  align-items: center;
  gap: 16rpx;
  margin-top: 16rpx;
}

.price-range__input {
  flex: 1;
  height: 72rpx;
  background: $bg-subtle;
  border-radius: $radius-sm;
  padding: 0 20rpx;
  font-size: 26rpx;
  text-align: center;
}

.price-range__split {
  color: $text-placeholder;
}

.sheet__row {
  margin-top: 24rpx;
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.sheet__actions {
  margin-top: 32rpx;
  display: flex;
  gap: 16rpx;
}

.sheet__reset,
.sheet__apply {
  flex: 1;
  height: 80rpx;
  line-height: 80rpx;
  text-align: center;
  border-radius: $radius-pill;
  font-size: 28rpx;
}

.sheet__reset {
  background: $bg-subtle;
  color: $text-secondary;
}

.sheet__apply {
  background: $brand-color-deep;
  color: $text-inverse;
  font-weight: 600;
}
</style>
