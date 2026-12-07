<script setup lang="ts">
import { computed, onUnmounted, ref } from 'vue'
import { onLoad, onPullDownRefresh, onReachBottom, onShareAppMessage, onShareTimeline, onShow } from '@dcloudio/uni-app'
import GoodsCard from '@/components/GoodsCard.vue'
import EmptyState from '@/components/EmptyState.vue'
import PriceTag from '@/components/PriceTag.vue'
import { getBannerList, getCategoryList, getGoodsList } from '@/api/goods'
import { getSeckillList } from '@/api/seckill'
import { getCouponList } from '@/api/user'
import { useUserStore } from '@/stores/user'
import { APP_NAME } from '@/config'
import { parseServerTime, splitCountdown } from '@/utils/time'
import { fenToYuan } from '@/utils/format'
import type { Banner, Category, Coupon, Goods, PageResult, SeckillItem } from '@/api/types'

const user = useUserStore()
const couponCount = ref(0)

/** 自定义导航：小程序要把状态栏让出来，并给右上角胶囊留位置 */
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

/** 金刚区只放有真实落地页的入口，没页面的（品牌好物/签到有礼）按文档不摆 */
const entries = [
  { key: 'seckill', icon: '⚡', text: '限时秒杀' },
  { key: 'coupon', icon: '🎟', text: '领券中心' },
  { key: 'favorite', icon: '♡', text: '我的收藏' },
  { key: 'order', icon: '📦', text: '我的订单' }
]

const banners = ref<Banner[]>([])
const channels = ref<{ id: string; name: string }[]>([{ id: '', name: '为你推荐' }])
const activeChannel = ref('')
const scrollLeft = ref(0)
const currentScrollLeft = ref(0)
const goods = ref<Goods[]>([])
const page = ref(1)
const finished = ref(false)
const loading = ref(false)

const newGoods = computed(() => goods.value.slice(4, 7))
const feedGoods = computed(() => goods.value.slice(3))

const seckillItems = ref<SeckillItem[]>([])
const seckillServerBase = ref(0)
const seckillLocalBase = ref(0)
const tick = ref(0)
let seckillTimer: ReturnType<typeof setInterval> | undefined

const seckillNow = computed(() => {
  tick.value
  return seckillServerBase.value + (Date.now() - seckillLocalBase.value)
})

const seckillHeadline = computed(() => {
  const live = seckillItems.value.find((i) => i.status === 'live')
  if (live) return { label: '距结束', target: parseServerTime(live.endTime) }
  const upcoming = seckillItems.value.find((i) => i.status === 'upcoming')
  if (upcoming) return { label: '即将开始', target: parseServerTime(upcoming.startTime) }
  return { label: '', target: 0 }
})

const seckillCountdown = computed(() =>
  splitCountdown(seckillHeadline.value.target - seckillNow.value)
)

async function loadSeckill() {
  const data = await getSeckillList().catch(() => null)
  if (!data) return
  seckillItems.value = data.list.slice(0, 4)
  seckillServerBase.value = parseServerTime(data.serverTime)
  seckillLocalBase.value = Date.now()
  tick.value += 1
}

async function loadGoods(reset = true) {
  if (loading.value) return
  loading.value = true
  try {
    const res = await getGoodsList({
      page: reset ? 1 : page.value + 1,
      pageSize: 10,
      categoryId: activeChannel.value || undefined
    }).catch(() => ({ list: [], total: 0, page: 1, pageSize: 10 }) as PageResult<Goods>)
    page.value = res.page
    goods.value = reset ? res.list : goods.value.concat(res.list)
    finished.value = res.list.length < res.pageSize
  } finally {
    loading.value = false
    uni.stopPullDownRefresh()
  }
}

async function loadData() {
  const [bannerRes, categoryRes] = await Promise.all([
    getBannerList().catch(() => [] as Banner[]),
    getCategoryList().catch(() => [] as Category[])
  ])
  banners.value = bannerRes
  channels.value = [
    { id: '', name: '为你推荐' },
    ...categoryRes.map((c) => ({ id: c.id, name: c.name }))
  ]
  await loadGoods()
}

async function loadCoupons() {
  user.restore()
  if (!user.isLogin) {
    couponCount.value = 0
    return
  }
  couponCount.value = (await getCouponList('valid').catch(() => [] as Coupon[])).length
}

onLoad(() => {
  loadData()
  loadSeckill()
  seckillTimer = setInterval(() => {
    tick.value += 1
  }, 1000)
})
// 首页是 tabBar 页，从券页/下单页切回来不会走 onLoad，券条要靠 onShow 刷新
onShow(() => loadCoupons())
onPullDownRefresh(() => {
  loadData()
  loadSeckill()
  loadCoupons()
})
onUnmounted(() => {
  if (seckillTimer) clearInterval(seckillTimer)
})
onReachBottom(() => {
  if (!finished.value) loadGoods(false)
})

onShareAppMessage(() => ({
  title: `${APP_NAME} · 好物集市`,
  path: '/pages/home/index',
  imageUrl: banners.value[0]?.image || ''
}))

onShareTimeline(() => ({
  title: `${APP_NAME} · 好物集市`,
  imageUrl: banners.value[0]?.image || ''
}))

function onChannelScroll(e: { detail: { scrollLeft: number } }) {
  currentScrollLeft.value = e.detail.scrollLeft
}

function switchChannel(id: string) {
  if (id === activeChannel.value) return
  activeChannel.value = id
  loadGoods()
  if (!id) {
    scrollLeft.value = 0
    currentScrollLeft.value = 0
    return
  }
  centerActiveChannel(id)
}

function centerActiveChannel(id: string) {
  const query = uni.createSelectorQuery()
  query.select('.channels__scroll').boundingClientRect()
  query.select(`#channel-${id}`).boundingClientRect()
  query.exec((res) => {
    const svRect = res[0] as { left: number; width: number } | null
    const itemRect = res[1] as { left: number; width: number } | null
    if (!svRect || !itemRect) return
    const svCenter = svRect.left + svRect.width / 2
    const itemCenter = itemRect.left + itemRect.width / 2
    scrollLeft.value = Math.max(0, currentScrollLeft.value + itemCenter - svCenter)
  })
}

// 瀑布流：按奇偶拆到左右两列，列内各自堆叠
function colItems<T>(arr: T[], odd: boolean) {
  return arr.filter((_, i) => (odd ? i % 2 === 1 : i % 2 === 0))
}

function goSearch() {
  uni.navigateTo({ url: '/pagesGoods/search/index' })
}

function goCart() {
  uni.switchTab({ url: '/pages/cart/index' })
}

function goCoupons() {
  uni.navigateTo({ url: '/pagesUser/coupon/index' })
}

function goDetail(id: string) {
  uni.navigateTo({ url: `/pagesGoods/detail/index?id=${id}` })
}

function goSeckillPage() {
  uni.navigateTo({ url: '/pagesGoods/seckill/index' })
}

function goEntry(key: string) {
  if (key === 'seckill') {
    goSeckillPage()
  } else if (key === 'coupon') {
    uni.navigateTo({ url: '/pagesUser/coupon-center/index' })
  } else if (key === 'favorite') {
    uni.navigateTo({ url: '/pagesUser/favorite/index' })
  } else {
    uni.navigateTo({ url: '/pagesOrder/list/index' })
  }
}

function buySeckill(item: SeckillItem) {
  if (item.status !== 'live' || item.stock <= 0) {
    uni.showToast({ title: item.status === 'upcoming' ? '秒杀即将开始' : '本场已结束', icon: 'none' })
    return
  }
  const query = [
    `seckillId=${item.id}`,
    `goodsId=${item.goodsId}`,
    `price=${item.seckillPrice}`,
    item.skuId ? `skuId=${item.skuId}` : ''
  ].filter(Boolean).join('&')
  uni.navigateTo({ url: `/pagesOrder/confirm/index?${query}` })
}
</script>

<template>
  <view class="page">
    <view class="hero" :style="{ paddingTop: statusBarHeight + 'px' }">
      <view class="hero__bar" :style="capsuleGap ? { paddingRight: capsuleGap + 'px' } : {}">
        <text class="hero__logo">{{ APP_NAME }}</text>
        <view class="hero__search" @tap="goSearch">
          <text class="hero__search-icon">⌕</text>
          <text class="hero__placeholder">搜索商品</text>
        </view>
        <text class="hero__cart" @tap="goCart">🛒</text>
      </view>
      <view class="channels">
        <view class="channels__item channels__item--fixed"
          :class="{ 'channels__item--active': activeChannel === '' }" @tap="switchChannel('')">
          为你推荐
        </view>
        <scroll-view class="channels__scroll" scroll-x :show-scrollbar="false"
          :scroll-left="scrollLeft" scroll-with-animation @scroll="onChannelScroll">
          <view v-for="item in channels.slice(1)" :key="item.id"
            :id="`channel-${item.id}`" class="channels__item"
            :class="{ 'channels__item--active': item.id === activeChannel }" @tap="switchChannel(item.id)">
            {{ item.name }}
          </view>
        </scroll-view>
        <view class="channels__fade channels__fade--right" />
      </view>
    </view>

    <swiper v-if="banners.length" class="banner" circular autoplay :interval="4000" indicator-dots
      indicator-active-color="#ffffff">
      <swiper-item v-for="item in banners" :key="item.id" @tap="item.link && goDetail(item.link)">
        <image class="banner__image" :src="item.image" mode="aspectFill" />
      </swiper-item>
    </swiper>

    <view class="quick">
      <view v-for="item in entries" :key="item.key" class="quick__item" @tap="goEntry(item.key)">
        <view class="quick__dot">{{ item.icon }}</view>
        <text class="quick__text">{{ item.text }}</text>
      </view>
    </view>

    <view v-if="couponCount" class="coupon-bar" @tap="goCoupons">
      <text class="coupon-bar__tag">券</text>
      <text class="coupon-bar__text">你有 {{ couponCount }} 张优惠券待使用</text>
      <text class="coupon-bar__more">去使用 ›</text>
    </view>

    <view v-if="seckillItems.length" class="section">
      <view class="section__head" @tap="goSeckillPage">
        <view class="section__left">
          <text class="section__title">限时秒杀</text>
          <view v-if="seckillHeadline.target" class="countdown">
            <text class="section__sub">{{ seckillHeadline.label }}</text>
            <text class="countdown__num">{{ seckillCountdown.h }}</text>
            <text class="countdown__sep">:</text>
            <text class="countdown__num">{{ seckillCountdown.m }}</text>
            <text class="countdown__sep">:</text>
            <text class="countdown__num">{{ seckillCountdown.s }}</text>
          </view>
        </view>
        <text class="section__more">全部 ›</text>
      </view>
      <scroll-view class="flash" scroll-x :show-scrollbar="false">
        <view v-for="item in seckillItems" :key="item.id" class="flash__item" @tap="buySeckill(item)">
          <image class="flash__cover" :src="item.cover" mode="aspectFill" />
          <text class="flash__name ellipsis-2">{{ item.name }}</text>
          <view class="flash__price">
            <PriceTag :value="item.seckillPrice" :size="28" />
            <text class="flash__origin">¥{{ fenToYuan(item.originalPrice) }}</text>
          </view>
          <text class="flash__sales">已抢 {{ item.sold }} 件</text>
        </view>
      </scroll-view>
    </view>

    <view v-if="newGoods.length" class="section">
      <view class="section__head">
        <text class="section__title">新人专享</text>
        <text class="section__sub">首单立减 · 好物低价</text>
      </view>
      <view class="newcomer">
        <view v-for="item in newGoods" :key="item.id" class="newcomer__item" @tap="goDetail(item.id)">
          <image class="newcomer__cover" :src="item.cover" mode="aspectFill" />
          <text class="newcomer__name ellipsis">{{ item.name }}</text>
          <PriceTag :value="item.price" :size="30" />
        </view>
      </view>
    </view>

    <view class="feed">
      <view class="feed__head">
        <text class="feed__title">为你推荐</text>
        <text class="feed__desc">猜你喜欢</text>
      </view>
      <view class="goods-grid">
        <view class="goods-col">
          <GoodsCard v-for="item in colItems(feedGoods, false)" :key="item.id" :goods="item" />
        </view>
        <view class="goods-col">
          <GoodsCard v-for="item in colItems(feedGoods, true)" :key="item.id" :goods="item" />
        </view>
      </view>
      <EmptyState v-if="!loading && !feedGoods.length" text="暂无商品" />
      <view v-if="feedGoods.length" class="feed__end">
        {{ finished ? '没有更多了' : loading ? '加载中…' : '上滑加载更多' }}
      </view>
    </view>
  </view>
</template>

<style scoped lang="scss">
.hero {
  background: linear-gradient(180deg, $brand-color-deep 0%, $brand-color-deep 100%);
  padding: 16rpx $page-padding 20rpx;
  position: sticky;
  top: 0;
  z-index: 5;
}

.hero__bar {
  display: flex;
  align-items: center;
  gap: 16rpx;
  padding-top: 8rpx;
}

.hero__logo {
  font-size: 30rpx;
  font-weight: 700;
  color: $text-inverse;
  flex-shrink: 0;
}

.hero__search {
  flex: 1;
  height: 64rpx;
  background: $bg-card;
  border-radius: $radius-pill;
  display: flex;
  align-items: center;
  gap: 10rpx;
  padding: 0 24rpx;
}

.hero__search-icon {
  font-size: 30rpx;
  color: $text-placeholder;
}

.hero__placeholder {
  font-size: 24rpx;
  color: $text-placeholder;
}

.hero__cart {
  font-size: 38rpx;
}

.channels {
  margin-top: 18rpx;
  display: flex;
  align-items: center;
  white-space: nowrap;
  position: relative;
}

.channels__scroll {
  flex: 1 1 0;
  width: 0;
  min-width: 0;
  white-space: nowrap;
}

.channels__item--fixed {
  flex-shrink: 0;
  position: relative;
  z-index: 1;
  background: $brand-color-deep;
  margin-right: 16rpx;
}

.channels__fade {
  flex-shrink: 0;
  width: 56rpx;
  align-self: stretch;
  pointer-events: none;
}

.channels__fade--right {
  background: linear-gradient(90deg, rgba(224, 31, 107, 0) 0%, $brand-color-deep 100%);
}

.channels__item {
  display: inline-block;
  padding: 0 8rpx 12rpx;
  margin-right: 28rpx;
  font-size: 28rpx;
  color: rgba(255, 255, 255, 0.85);
  position: relative;
}

.channels__item--active {
  color: $text-inverse;
  font-weight: 700;
  font-size: 32rpx;
}

.channels__item--active::after {
  content: '';
  position: absolute;
  left: 50%;
  bottom: 0;
  transform: translateX(-50%);
  width: 32rpx;
  height: 6rpx;
  border-radius: 3rpx;
  background: $text-inverse;
}

.banner {
  margin: 16rpx $page-padding 0;
  height: 280rpx;
  border-radius: $radius-md;
  overflow: hidden;
}

.banner__image {
  width: 100%;
  height: 100%;
  background: $bg-image;
}

.coupon-bar {
  margin: 16rpx $page-padding 0;
  padding: 14rpx 20rpx;
  display: flex;
  align-items: center;
  gap: 12rpx;
  background: $brand-color-weak;
  border: 1rpx solid $brand-color-border;
  border-radius: $radius-pill;
}

.coupon-bar__tag {
  flex-shrink: 0;
  width: 34rpx;
  height: 34rpx;
  line-height: 34rpx;
  text-align: center;
  border-radius: 8rpx;
  background: $brand-color-deep;
  color: $text-inverse;
  font-size: 20rpx;
  font-weight: 700;
}

.coupon-bar__text {
  flex: 1;
  min-width: 0;
  font-size: 24rpx;
  color: $brand-color-deep;
}

.coupon-bar__more {
  flex-shrink: 0;
  font-size: 22rpx;
  color: $brand-color-deep;
}

.quick {
  margin: 20rpx $page-padding 0;
  background: $bg-card;
  border-radius: $radius-md;
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  padding: 24rpx 8rpx;
}

.quick__item {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 10rpx;
}

.quick__dot {
  width: 76rpx;
  height: 76rpx;
  border-radius: 50%;
  background: $brand-color-weak;
  border: 1rpx solid $brand-color-border;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 34rpx;
}

.quick__text {
  font-size: 23rpx;
  color: $text-secondary;
}

.section {
  margin: 20rpx $page-padding 0;
  background: $bg-card;
  border-radius: $radius-md;
  padding: 24rpx;
}

.section__head {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.section__left {
  display: flex;
  align-items: center;
  gap: 16rpx;
}

.section__title {
  font-size: 32rpx;
  font-weight: 700;
}

.section__sub {
  font-size: 22rpx;
  color: $brand-color-deep;
}

.section__more {
  font-size: 24rpx;
  color: $text-placeholder;
}

.countdown {
  display: flex;
  align-items: center;
  gap: 4rpx;
}

.countdown__num {
  min-width: 40rpx;
  height: 36rpx;
  line-height: 36rpx;
  text-align: center;
  font-size: 22rpx;
  color: $text-inverse;
  background: $text-primary;
  border-radius: 6rpx;
}

.countdown__sep {
  font-size: 22rpx;
  color: $text-primary;
}

.newcomer {
  margin-top: 20rpx;
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 16rpx;
}

.newcomer__item {
  display: flex;
  flex-direction: column;
  gap: 8rpx;
}

.newcomer__cover {
  width: 100%;
  height: 180rpx;
  border-radius: $radius-sm;
  background: $bg-image;
}

.newcomer__name {
  font-size: 22rpx;
  color: $text-secondary;
}

.flash {
  margin-top: 20rpx;
  white-space: nowrap;
}

.flash__item {
  display: inline-flex;
  flex-direction: column;
  width: 200rpx;
  margin-right: 16rpx;
  padding: 12rpx;
  background: $bg-subtle;
  border-radius: $radius-sm;
}

.flash__cover {
  width: 176rpx;
  height: 176rpx;
  border-radius: $radius-sm;
  background: $bg-image;
}

.flash__name {
  margin-top: 8rpx;
  font-size: 22rpx;
  color: $text-primary;
}

.flash__price {
  display: flex;
  align-items: baseline;
  gap: 6rpx;
}

.flash__origin {
  font-size: 18rpx;
  color: $text-placeholder;
  text-decoration: line-through;
}

.flash__sales {
  font-size: 18rpx;
  color: $text-placeholder;
}

.feed {
  padding: 24rpx $page-padding 40rpx;
}

.feed__head {
  display: flex;
  align-items: baseline;
  gap: 12rpx;
  margin-bottom: 16rpx;
}

.feed__title {
  font-size: 34rpx;
  font-weight: 700;
}

.feed__desc {
  font-size: 22rpx;
  color: $text-placeholder;
}

.goods-grid {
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

.feed__end {
  padding: 28rpx 0 0;
  text-align: center;
  font-size: 22rpx;
  color: $text-placeholder;
}
</style>
