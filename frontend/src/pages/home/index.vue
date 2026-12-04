<script setup lang="ts">
import { computed, ref } from 'vue'
import { onLoad, onPullDownRefresh, onReachBottom, onShareAppMessage, onShareTimeline } from '@dcloudio/uni-app'
import GoodsCard from '@/components/GoodsCard.vue'
import EmptyState from '@/components/EmptyState.vue'
import PriceTag from '@/components/PriceTag.vue'
import { getBannerList, getCategoryList, getGoodsList } from '@/api/goods'
import { APP_NAME } from '@/config'
import type { Banner, Category, Goods, PageResult } from '@/api/types'

const banners = ref<Banner[]>([])
const channels = ref<{ id: string; name: string }[]>([{ id: '', name: '为你推荐' }])
const activeChannel = ref('')
const goods = ref<Goods[]>([])
const page = ref(1)
const finished = ref(false)
const loading = ref(false)

const newGoods = computed(() => goods.value.slice(4, 7))
const feedGoods = computed(() => goods.value.slice(3))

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

onLoad(loadData)
onPullDownRefresh(loadData)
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

function switchChannel(id: string) {
  if (id === activeChannel.value) return
  activeChannel.value = id
  loadGoods()
}

function goSearch() {
  uni.navigateTo({ url: '/pagesGoods/search/index' })
}

function goCart() {
  uni.switchTab({ url: '/pages/cart/index' })
}

function goDetail(id: string) {
  uni.navigateTo({ url: `/pagesGoods/detail/index?id=${id}` })
}
</script>

<template>
  <view class="page">
    <view class="hero">
      <view class="hero__bar">
        <text class="hero__logo">{{ APP_NAME }}</text>
        <view class="hero__search" @tap="goSearch">
          <text class="hero__search-icon">⌕</text>
          <text class="hero__placeholder">搜索商品</text>
        </view>
        <text class="hero__cart" @tap="goCart">🛒</text>
      </view>
      <scroll-view class="channels" scroll-x :show-scrollbar="false">
        <view v-for="item in channels" :key="item.id || 'all'" class="channels__item"
          :class="{ 'channels__item--active': item.id === activeChannel }" @tap="switchChannel(item.id)">
          {{ item.name }}
        </view>
      </scroll-view>
    </view>

    <swiper v-if="banners.length" class="banner" circular autoplay :interval="4000" indicator-dots
      indicator-active-color="#ffffff">
      <swiper-item v-for="item in banners" :key="item.id" @tap="item.link && goDetail(item.link)">
        <image class="banner__image" :src="item.image" mode="aspectFill" />
      </swiper-item>
    </swiper>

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
        <GoodsCard v-for="item in feedGoods" :key="item.id" :goods="item" />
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
  background: linear-gradient(180deg, $brand-color-solid 0%, $brand-color-deep 100%);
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
  font-size: 32rpx;
}

.channels {
  margin-top: 18rpx;
  white-space: nowrap;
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
  color: $brand-color-solid;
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
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 16rpx;
}

.feed__end {
  padding: 28rpx 0 0;
  text-align: center;
  font-size: 22rpx;
  color: $text-placeholder;
}
</style>
