<script setup lang="ts">
import { computed, nextTick, ref, watch } from 'vue'
import { onLoad, onUnload } from '@dcloudio/uni-app'
import GoodsCard from '@/components/GoodsCard.vue'
import EmptyState from '@/components/EmptyState.vue'
import { getBannerList, getCategoryList, getGoodsList } from '@/api/goods'
import type { Banner, Category, Goods } from '@/api/types'

const categories = ref<Category[]>([])
const activeId = ref('')
const active = computed(() => {
  for (const c of categories.value) {
    if (c.id === activeId.value) return c
    const child = c.children?.find((x) => x.id === activeId.value)
    if (child) return child
  }
  return undefined
})
// 已加载的商品按一级分类分段，便于滚动时定位高亮（上滑可回退）
const segments = ref<{ topId: string; items: Goods[] }[]>([])
const goods = computed(() => segments.value.flatMap((s) => s.items))
const banner = ref<Banner | null>(null)
const scrollTop = ref(0)
const loadingMore = ref(false)
const activeParent = computed(() => categories.value.find((c) => c.children?.some((x) => x.id === activeId.value)))

/** 自定义导航：小程序让出状态栏，并给右上角胶囊留位置 */
const statusBarHeight = ref(0)
const capsuleGap = ref(0)
// #ifdef MP-WEIXIN
const sysInfo = uni.getSystemInfoSync()
statusBarHeight.value = sysInfo.statusBarHeight || 0
try {
  const menu = uni.getMenuButtonBoundingClientRect()
  capsuleGap.value = Math.max(0, sysInfo.windowWidth - menu.left + 8)
} catch {
  capsuleGap.value = 0
}
// #endif

// 当前已展开到的一级分类下标；到底后从它后面一类继续追加
const topIndex = ref(0)

async function fetchGoods(categoryId: string) {
  // shortcut: 分类页不滚动分页，一次取 100 条；某个分类真超过 100 个商品再改续拉
  const res = await getGoodsList({ categoryId, page: 1, pageSize: 100 }).catch(() => null)
  return res?.list ?? []
}

function topCategoryId(id: string) {
  const top = categories.value.find((c) => c.id === id || c.children?.some((x) => x.id === id))
  return top?.id ?? id
}

async function loadCategories() {
  const [list, banners] = await Promise.all([
    getCategoryList().catch(() => [] as Category[]),
    getBannerList().catch(() => [] as Banner[])
  ])
  categories.value = list
  banner.value = banners[0] ?? null
  if (list.length) {
    topIndex.value = 0
    activeId.value = list[0].id
    const items = await fetchGoods(list[0].id)
    segments.value = [{ topId: list[0].id, items }]
  }
}

function topIndexOf(id: string) {
  const idx = categories.value.findIndex((c) => c.id === id || c.children?.some((x) => x.id === id))
  return idx >= 0 ? idx : 0
}

async function switchCategory(id: string) {
  if (id === activeId.value) return
  topIndex.value = topIndexOf(id)
  activeId.value = id
  const items = await fetchGoods(id)
  segments.value = [{ topId: topCategoryId(id), items }]
  scrollTop.value = 0
  nextTick(() => {
    scrollTop.value = 1
  })
}

// 滚到底：自动加载下一个一级分类的商品并追加，左侧高亮跟随
async function onReachBottom() {
  if (loadingMore.value || topIndex.value >= categories.value.length - 1) return
  loadingMore.value = true
  try {
    const next = categories.value[topIndex.value + 1]
    topIndex.value += 1
    const items = await fetchGoods(next.id)
    segments.value.push({ topId: next.id, items })
    activeId.value = next.id
  } finally {
    loadingMore.value = false
  }
}

// 分段高亮：优先用 IntersectionObserver（小程序与 H5 均为原生能力，不用逐帧查节点），
// 老 WebView 没有原生 IntersectionObserver 时退回节流的滚动查询
const HIGH_LIGHT_OFFSET = 80
let observerSupported = true
let observers: { topId: string; ob: UniApp.IntersectionObserver }[] = []
const visibleTops = new Map<string, number>()

function clearObservers() {
  observers.forEach((o) => o.ob.disconnect())
  observers = []
  visibleTops.clear()
}

// 视口顶部所属分段：取「进入视口且顶端在阈值以上」的最后一类，都没有则取最靠上的一类
function refreshActive() {
  let chosen = ''
  for (const seg of segments.value) {
    const top = visibleTops.get(seg.topId)
    if (top === undefined) continue
    if (top <= HIGH_LIGHT_OFFSET) {
      chosen = seg.topId
    } else if (!chosen) {
      chosen = seg.topId
      break
    } else {
      break
    }
  }
  if (chosen && chosen !== activeId.value) activeId.value = chosen
}

function setupObservers() {
  clearObservers()
  if (!observerSupported || !segments.value.length) return
  try {
    for (const seg of segments.value) {
      const ob = uni.createIntersectionObserver({ thresholds: [0, 1] })
      ob.relativeTo('.content').observe(`#seg-${seg.topId}`, (res) => {
        if (res.intersectionRatio > 0) {
          // 目标顶端相对参照区域（.content）顶端的偏移
          visibleTops.set(seg.topId, res.boundingClientRect.top - (res.relativeRect?.top ?? 0))
        } else {
          visibleTops.delete(seg.topId)
        }
        refreshActive()
      })
      observers.push({ topId: seg.topId, ob })
    }
  } catch (e) {
    observerSupported = false
    clearObservers()
  }
}

watch(
  () => segments.value.map((s) => s.topId).join('|'),
  () => nextTick(setupObservers)
)
onUnload(clearObservers)

// 兜底：老 WebView 无 IntersectionObserver 时，滚动按 150ms 节流查一次位置
let lastScrollAt = 0
function onContentScroll() {
  if (observerSupported) return
  const now = Date.now()
  if (now - lastScrollAt < 150) return
  lastScrollAt = now
  const query = uni.createSelectorQuery()
  query.select('.content').boundingClientRect()
  segments.value.forEach((s) => query.select(`#seg-${s.topId}`).boundingClientRect())
  query.exec((res) => {
    const box = res[0]
    if (!box) return
    const threshold = box.top + HIGH_LIGHT_OFFSET
    let hitId = segments.value[0]?.topId
    for (let i = 1; i < segments.value.length; i += 1) {
      const r = res[i]
      if (r && r.top <= threshold) hitId = segments.value[i].topId
      else break
    }
    if (hitId && hitId !== activeId.value) activeId.value = hitId
  })
}

function categoryName(id: string) {
  const c = categories.value.find((x) => x.id === id)
  return c?.name ?? ''
}

// 瀑布流：按奇偶拆到左右两列，列内各自堆叠，避免同行等高留白
function colItems<T>(arr: T[], odd: boolean) {
  return arr.filter((_, i) => (odd ? i % 2 === 1 : i % 2 === 0))
}

function isImageIcon(icon?: string) {
  return !!icon && /^(https?:)?\//.test(icon)
}

function goSearch() {
  uni.navigateTo({ url: '/pagesGoods/search/index' })
}

function goDetail(id: string) {
  uni.navigateTo({ url: `/pagesGoods/detail/index?id=${id}` })
}

onLoad(loadCategories)
</script>

<template>
  <view class="page">
    <view class="top" :style="{ paddingTop: statusBarHeight + 'px' }">
      <view class="top__bar" :style="capsuleGap ? { paddingRight: capsuleGap + 'px' } : {}">
        <view class="top__search" @tap="goSearch">
          <text class="top__icon">⌕</text>
          <text class="top__placeholder">搜索商品</text>
        </view>
      </view>
    </view>

    <view class="body">
      <scroll-view class="side" scroll-y>
        <view v-for="item in categories" :key="item.id" class="side__item"
          :class="{ 'side__item--active': item.id === activeId || item.id === activeParent?.id }" @tap="switchCategory(item.id)">
          <image v-if="isImageIcon(item.icon)" class="side__icon-img" :src="item.icon" mode="aspectFit" />
          <text v-else class="side__icon">{{ item.icon || '📦' }}</text>
          <text class="side__name">{{ item.name }}</text>
        </view>
      </scroll-view>

      <scroll-view class="content" scroll-y :scroll-top="scrollTop" lower-threshold="120" @scrolltolower="onReachBottom" @scroll="onContentScroll">
        <view v-if="banner" class="topic" @tap="banner.link && goDetail(banner.link)">
          <image class="topic__image" :src="banner.image" mode="aspectFill" />
          <view class="topic__mask">
            <text class="topic__title">{{ active?.name }} · 好物专题</text>
            <text class="topic__sub">精选好物 限时特惠</text>
          </view>
        </view>

        <view v-if="active?.children?.length" class="sub-grid">
          <view v-for="child in active.children" :key="child.id" class="sub-grid__item"
            @tap="switchCategory(child.id)">
            <image v-if="isImageIcon(child.icon)" class="sub-grid__icon" :src="child.icon" mode="aspectFill" />
            <text v-else class="sub-grid__icon sub-grid__icon--emoji">{{ child.icon || '📦' }}</text>
            <text class="sub-grid__name">{{ child.name }}</text>
          </view>
        </view>

        <view class="list-head">
          <text class="list-head__title">{{ active?.name || '全部商品' }}</text>
          <text class="list-head__count">共 {{ goods.length }} 件</text>
        </view>

        <view v-for="(seg, segIndex) in segments" :key="seg.topId" :id="`seg-${seg.topId}`" class="seg">
          <view v-if="segments.length > 1 && segIndex > 0" class="seg-title">{{ categoryName(seg.topId) }}</view>
          <view class="goods-grid">
            <view class="goods-col">
              <GoodsCard v-for="item in colItems(seg.items, false)" :key="item.id" :goods="item" />
            </view>
            <view class="goods-col">
              <GoodsCard v-for="item in colItems(seg.items, true)" :key="item.id" :goods="item" />
            </view>
          </view>
        </view>
        <view v-if="goods.length && topIndex >= categories.length - 1" class="end-hint">已经到底啦</view>
        <EmptyState v-if="!goods.length" text="该分类下暂无商品" />
      </scroll-view>
    </view>
  </view>
</template>

<style scoped lang="scss">
.page {
  display: flex;
  flex-direction: column;
  height: 100vh;
  overflow: hidden;
}

.top {
  padding: 12rpx $page-padding 16rpx;
  background: $bg-card;
  flex-shrink: 0;
}

.top__bar {
  display: flex;
  align-items: center;
}

.top__search {
  flex: 1;
  height: 64rpx;
  border-radius: $radius-pill;
  background: $bg-subtle;
  display: flex;
  align-items: center;
  gap: 10rpx;
  padding: 0 24rpx;
}

.top__icon {
  font-size: 30rpx;
  color: $text-placeholder;
}

.top__placeholder {
  font-size: 24rpx;
  color: $text-placeholder;
}

.body {
  display: flex;
  flex: 1;
  min-height: 0;
  min-width: 0;
}

.side {
  width: 150rpx;
  background: #fcfbf9;
  height: 100%;
  border-right: 1rpx solid $border-color;
}

.side__item {
  display: flex;
  align-items: center;
  gap: 12rpx;
  padding: 28rpx 16rpx;
  font-size: 26rpx;
  color: $text-secondary;
  position: relative;
}

.side__item:active {
  background: $bg-subtle;
}

.side__icon {
  font-size: 32rpx;
  width: 36rpx;
  text-align: center;
  flex-shrink: 0;
}

.side__icon-img {
  width: 36rpx;
  height: 36rpx;
  flex-shrink: 0;
  border-radius: 50%;
}

.side__name {
  flex: 1;
  white-space: nowrap;
  line-height: 1.4;
  overflow: hidden;
}

.side__item--active {
  background: $brand-color-weak;
  color: $brand-color-deep;
  font-weight: 600;
}

.side__item--active::before {
  content: '';
  position: absolute;
  left: 0;
  top: 50%;
  transform: translateY(-50%);
  width: 6rpx;
  height: 36rpx;
  border-radius: 0 3rpx 3rpx 0;
  background: $brand-color;
}

.content {
  flex: 1;
  width: 0;
  min-width: 0;
  height: 100%;
  background: $bg-card;
}

.topic {
  position: relative;
  margin: 16rpx;
  height: 200rpx;
  border-radius: $radius-md;
  overflow: hidden;
}

.topic__image {
  width: 100%;
  height: 100%;
  background: $bg-image;
}

.topic__mask {
  position: absolute;
  inset: 0;
  padding: 28rpx;
  display: flex;
  flex-direction: column;
  justify-content: flex-end;
  background: linear-gradient(180deg, rgba(0, 0, 0, 0) 30%, rgba(0, 0, 0, 0.45));
}

.topic__title {
  font-size: 30rpx;
  font-weight: 700;
  color: $text-inverse;
}

.topic__sub {
  margin-top: 6rpx;
  font-size: 22rpx;
  color: rgba(255, 255, 255, 0.85);
}

.sub-grid {
  margin: 0 16rpx 8rpx;
  padding: 16rpx 0;
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 20rpx 8rpx;
  border-bottom: 1rpx solid $border-color;
}

.sub-grid__item {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 8rpx;
}

.sub-grid__icon {
  width: 88rpx;
  height: 88rpx;
  border-radius: 50%;
  background: $bg-subtle;
}

.sub-grid__icon--empty {
  background: $brand-color-weak;
}

.sub-grid__icon--emoji {
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 44rpx;
}

.sub-grid__name {
  font-size: 22rpx;
  color: $text-secondary;
}

.list-head {
  padding: 20rpx 16rpx 8rpx;
  display: flex;
  align-items: baseline;
  gap: 12rpx;
}

.list-head__title {
  font-size: 28rpx;
  font-weight: 700;
}

.list-head__count {
  font-size: 22rpx;
  color: $text-placeholder;
}

.seg-title {
  padding: 12rpx 16rpx 4rpx;
  font-size: 24rpx;
  font-weight: 600;
  color: $text-secondary;
}

.goods-grid {
  padding: 0 16rpx 40rpx;
  display: flex;
  gap: 16rpx;
}

.goods-col {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 16rpx;
}

.end-hint {
  padding: 0 16rpx 40rpx;
  text-align: center;
  font-size: 22rpx;
  color: $text-placeholder;
}
</style>
