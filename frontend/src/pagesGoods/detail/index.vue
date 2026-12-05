<script setup lang="ts">
import { computed, ref } from 'vue'
import { onLoad, onShareAppMessage, onShareTimeline } from '@dcloudio/uni-app'
import PriceTag from '@/components/PriceTag.vue'
import { getGoodsDetail, getGoodsReviews } from '@/api/goods'
import { getGoodsSeckill } from '@/api/seckill'
import { addFavorite, checkFavorite, removeFavorite } from '@/api/user'
import { useCartStore } from '@/stores/cart'
import { getToken } from '@/utils/auth'
import { formatSales } from '@/utils/format'
import type { GoodsDetail, GoodsReviews, GoodsSku, SeckillItem } from '@/api/types'

const id = ref('')
const detail = ref<GoodsDetail | null>(null)
const currentSku = ref<GoodsSku | null>(null)
const quantity = ref(1)
const cart = useCartStore()
const sheetVisible = ref(false)
const sheetMode = ref<'cart' | 'buy'>('cart')
const activeTab = ref<'desc' | 'params' | 'service'>('desc')
const favorite = ref(false)
const reviews = ref<GoodsReviews | null>(null)
const seckill = ref<SeckillItem | null>(null)

/** 详情文案兼容两种存量数据：纯文本与 HTML 富文本
 *  shortcut: 文案来自后台运营录入，未做服务端 XSS 清洗；开放商家自助编辑前需补
 */
const isRichDesc = computed(() => /<[a-z][\s\S]*>/i.test(detail.value?.desc || ''))

onLoad(async (query) => {
  id.value = (query?.id as string) || ''
  cart.load().catch(() => void 0)
  if (!id.value) return
  try {
    const data = await getGoodsDetail(id.value)
    detail.value = data
    currentSku.value = data.skus?.[0] ?? null
    seckill.value = await getGoodsSeckill(id.value).catch(() => null)
    if (seckill.value?.skuId) {
      currentSku.value = data.skus.find((s) => s.id === seckill.value?.skuId) ?? currentSku.value
    }
    if (getToken()) {
      favorite.value = await checkFavorite(id.value).catch(() => false)
    }
    reviews.value = await getGoodsReviews(id.value).catch(() => null)
  } catch {
    uni.showToast({ title: '商品加载失败', icon: 'none' })
  }
})

const seckillActive = computed(() =>
  !!seckill.value &&
  seckill.value.status === 'live' &&
  seckill.value.stock > 0 &&
  (!seckill.value.skuId || seckill.value.skuId === currentSku.value?.id)
)
const currentPrice = computed(() =>
  seckillActive.value ? seckill.value!.seckillPrice : currentSku.value?.price ?? detail.value?.price ?? 0
)
const couponCut = computed(() => {
  const origin = detail.value?.originPrice || 0
  return origin > currentPrice.value ? origin - currentPrice.value : 0
})
const stock = computed(() => currentSku.value?.stock ?? 0)

onShareAppMessage(() => ({
  title: detail.value?.name || '康康集市好物',
  path: `/pagesGoods/detail/index?id=${id.value}`,
  imageUrl: detail.value?.images?.[0] || detail.value?.cover || ''
}))

onShareTimeline(() => ({
  title: detail.value?.name || '康康集市好物',
  query: `id=${id.value}`,
  imageUrl: detail.value?.images?.[0] || detail.value?.cover || ''
}))

function buildCartItem() {
  if (!detail.value) return null
  const sku = currentSku.value
  // 未登录时这行要直接落本地车，所以把展示字段一并带上
  return {
    goodsId: detail.value.id,
    skuId: sku?.id,
    quantity: quantity.value,
    name: detail.value.name,
    cover: detail.value.cover,
    spec: sku?.spec,
    price: sku?.price ?? detail.value.price,
    stock: sku?.stock
  }
}

function openSheet(mode: 'cart' | 'buy') {
  sheetMode.value = mode
  sheetVisible.value = true
}

function selectSku(sku: GoodsSku) {
  currentSku.value = sku
}

function changeQuantity(delta: number) {
  quantity.value = Math.max(1, quantity.value + delta)
}

async function confirmSheet() {
  const item = buildCartItem()
  if (!item) return
  // 加购允许未登录（存本地，登录后合并）；立即购买必须登录
  if (!getToken() && sheetMode.value !== 'cart') {
    uni.navigateTo({ url: '/pagesUser/login/index' })
    return
  }
  if (seckillActive.value && sheetMode.value === 'buy' && seckill.value) {
    if (quantity.value > seckill.value.perUserLimit || quantity.value > seckill.value.stock) {
      uni.showToast({ title: '超过秒杀限购或剩余库存', icon: 'none' })
      return
    }
    const query = [
      `seckillId=${seckill.value.id}`,
      `goodsId=${detail.value!.id}`,
      `price=${seckill.value.seckillPrice}`,
      `quantity=${quantity.value}`,
      currentSku.value?.id ? `skuId=${currentSku.value.id}` : ''
    ].filter(Boolean).join('&')
    sheetVisible.value = false
    uni.navigateTo({ url: `/pagesOrder/confirm/index?${query}` })
    return
  }
  try {
    await cart.add(item)
  } catch (err) {
    uni.showToast({ title: err instanceof Error ? err.message : '加入购物车失败', icon: 'none' })
    return
  }
  sheetVisible.value = false
  if (sheetMode.value === 'cart') {
    uni.showToast({ title: '已加入购物车', icon: 'success' })
  } else {
    // shortcut: 立即购买沿用已勾选商品结算，仅当前商品加购；独立“只买此件”待结算页改造时补
    uni.navigateTo({ url: '/pagesOrder/confirm/index' })
  }
}

function goCart() {
  uni.switchTab({ url: '/pages/cart/index' })
}

function previewReview(images: string[], index: number) {
  uni.previewImage({ urls: images, current: images[index] })
}

async function toggleFavorite() {
  if (!getToken()) {
    uni.navigateTo({ url: '/pagesUser/login/index' })
    return
  }
  const next = !favorite.value
  try {
    if (next) await addFavorite(id.value)
    else await removeFavorite(id.value)
    favorite.value = next
    uni.showToast({ title: next ? '已收藏' : '已取消收藏', icon: 'none' })
  } catch (err) {
    uni.showToast({ title: err instanceof Error ? err.message : '操作失败', icon: 'none' })
  }
}
</script>

<template>
  <view class="page" v-if="detail">
    <view class="gallery-wrap">
      <swiper class="gallery" circular indicator-dots indicator-active-color="#ffffff">
        <swiper-item v-for="(img, index) in detail.images" :key="index">
          <image class="gallery__image" :src="img" mode="aspectFill" />
        </swiper-item>
      </swiper>
      <view class="gallery__badge">1/{{ detail.images.length || 1 }}</view>
    </view>

    <view class="price-block">
      <view class="price-block__top">
        <view class="price-block__left">
          <PriceTag :value="currentPrice" :size="52" />
          <text v-if="seckillActive" class="price-block__origin">
            ¥{{ ((currentSku?.price ?? detail.price) / 100).toFixed(2) }}
          </text>
          <text v-else-if="detail.originPrice" class="price-block__origin">¥{{ (detail.originPrice / 100).toFixed(2) }}</text>
        </view>
        <text class="price-block__sales">已售 {{ formatSales(detail.sales) }}</text>
      </view>
      <view v-if="seckillActive" class="seckill-strip">
        <text class="seckill-strip__tag">秒杀</text>
        <text class="seckill-strip__text">
          限时秒杀价，剩余 {{ seckill?.stock }} 件，每人限购 {{ seckill?.perUserLimit }} 件
        </text>
      </view>
      <view v-if="couponCut > 0" class="coupon-strip" @tap="openSheet('buy')">
        <text class="coupon-strip__tag">惠</text>
        <text class="coupon-strip__text">限时价，比原价省 {{ (couponCut / 100).toFixed(0) }} 元</text>
        <text class="coupon-strip__more">立即购买 ›</text>
      </view>
    </view>

    <view class="head">
      <text class="head__name">{{ detail.name }}</text>
      <view class="head__tags" v-if="detail.tags?.length">
        <text v-for="tag in detail.tags" :key="tag" class="head__tag">{{ tag }}</text>
      </view>
    </view>

    <view class="card rows">
      <view class="row" @tap="openSheet(sheetMode)">
        <text class="row__label">已选</text>
        <text class="row__value">{{ currentSku?.spec || '默认规格' }} · {{ quantity }}件</text>
        <text class="row__arrow">›</text>
      </view>
      <view class="row" @tap="goCart">
        <text class="row__label">送至</text>
        <text class="row__value">默认收货地址</text>
        <text class="row__arrow">›</text>
      </view>
      <view class="row">
        <text class="row__label">发货</text>
        <text class="row__value">48 小时内发货 · 包邮</text>
      </view>
      <view class="row">
        <text class="row__label">服务</text>
        <text class="row__value">7 天无理由 · 正品保障</text>
      </view>
    </view>

    <view class="card reviews-card" v-if="reviews && reviews.total">
      <view class="reviews__head">
        <text class="reviews__title">商品评价（{{ reviews.total }}）</text>
        <text class="reviews__score">{{ reviews.average.toFixed(1) }} 分</text>
      </view>
      <view v-for="item in reviews.list.slice(0, 3)" :key="item.id" class="review">
        <view class="review__user">
          <image v-if="item.avatar" class="review__avatar" :src="item.avatar" mode="aspectFill" />
          <text class="review__name">{{ item.nickname || '匿名用户' }}</text>
          <text class="review__stars">{{ '★'.repeat(item.rating) }}</text>
        </view>
        <text class="review__content">{{ item.content }}</text>
        <view v-if="item.images?.length" class="review__images">
          <image v-for="(img, index) in item.images" :key="img" class="review__image" :src="img"
                 mode="aspectFill" @tap="previewReview(item.images, index)" />
        </view>
        <text v-if="item.reply" class="review__reply">商家回复：{{ item.reply }}</text>
      </view>
    </view>

    <view class="card tabs-card">
      <view class="tabs">
        <text class="tabs__item" :class="{ 'tabs__item--active': activeTab === 'desc' }"
          @tap="activeTab = 'desc'">图文详情</text>
        <text class="tabs__item" :class="{ 'tabs__item--active': activeTab === 'params' }"
          @tap="activeTab = 'params'">规格参数</text>
        <text class="tabs__item" :class="{ 'tabs__item--active': activeTab === 'service' }"
          @tap="activeTab = 'service'">售后保障</text>
      </view>
      <view v-if="activeTab === 'desc'" class="tab-body">
        <rich-text v-if="isRichDesc" class="desc-rich" :nodes="detail.desc" />
        <text v-else class="desc">{{ detail.desc }}</text>
        <image v-for="(img, index) in detail.images.slice(1)" :key="index" class="desc-image" :src="img"
          mode="widthFix" />
      </view>
      <view v-else-if="activeTab === 'params'" class="tab-body">
        <view class="param"><text class="param__label">商品名称</text><text class="param__value">{{ detail.name }}</text></view>
        <view class="param"><text class="param__label">规格</text><text class="param__value">{{ detail.skus?.map(s => s.spec).join(' / ') || '默认' }}</text></view>
        <view class="param"><text class="param__label">库存</text><text class="param__value">{{ stock }} 件</text></view>
      </view>
      <view v-else class="tab-body">
        <text class="desc">支持 7 天无理由退换，商品需保持完好不影响二次销售；质量问题商家承担运费。</text>
      </view>
    </view>

    <view class="actions safe-bottom">
      <view class="actions__icon" :class="{ 'actions__icon--active': favorite }" @tap="toggleFavorite">
        <text class="actions__glyph">{{ favorite ? '♥' : '♡' }}</text>
        <text class="actions__text">收藏</text>
      </view>
      <view class="actions__add" @tap="openSheet('cart')">加入购物车</view>
      <view class="actions__buy" @tap="openSheet('buy')">立即购买</view>
    </view>

    <view v-if="sheetVisible" class="mask" @tap="sheetVisible = false">
      <view class="sheet" @tap.stop>
        <view class="sheet__head">
          <image class="sheet__cover" :src="detail.cover" mode="aspectFill" />
          <view class="sheet__info">
            <PriceTag :value="currentPrice" :size="40" />
            <text class="sheet__stock">库存 {{ stock }} 件</text>
          </view>
          <text class="sheet__close" @tap="sheetVisible = false">✕</text>
        </view>
        <view class="sheet__group">
          <text class="sheet__label">规格</text>
          <view class="sheet__skus">
            <text v-for="sku in detail.skus" :key="sku.id" class="sheet__sku"
              :class="{ 'sheet__sku--active': sku.id === currentSku?.id }" @tap="selectSku(sku)">{{ sku.spec }}</text>
          </view>
        </view>
        <view class="sheet__group sheet__qty">
          <text class="sheet__label">数量</text>
          <view class="stepper">
            <text class="stepper__btn" @tap="changeQuantity(-1)">-</text>
            <text class="stepper__value">{{ quantity }}</text>
            <text class="stepper__btn" @tap="changeQuantity(1)">+</text>
          </view>
        </view>
        <view class="sheet__submit" @tap="confirmSheet">{{ sheetMode === 'cart' ? '加入购物车' : '立即购买' }}</view>
      </view>
    </view>
  </view>
</template>

<style scoped lang="scss">
.gallery-wrap {
  position: relative;
}

.gallery {
  height: 750rpx;
  background: $bg-image;
}

.gallery__image {
  width: 100%;
  height: 100%;
}

.gallery__badge {
  position: absolute;
  right: 24rpx;
  bottom: 24rpx;
  padding: 4rpx 18rpx;
  font-size: 22rpx;
  color: $text-inverse;
  background: rgba(0, 0, 0, 0.35);
  border-radius: $radius-pill;
}

.price-block {
  background: $bg-card;
  padding: 24rpx $page-padding 0;
}

.price-block__top {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
}

.price-block__left {
  display: flex;
  align-items: baseline;
  gap: 12rpx;
}

.price-block__origin {
  font-size: 24rpx;
  color: $text-placeholder;
  text-decoration: line-through;
}

.price-block__sales {
  font-size: 22rpx;
  color: $text-placeholder;
}

.seckill-strip {
  margin-top: 14rpx;
  padding: 14rpx 18rpx;
  border-radius: $radius-sm;
  background: linear-gradient(90deg, #fff0f5, #ffe0eb);
  display: flex;
  align-items: center;
  gap: 12rpx;
}

.seckill-strip__tag {
  padding: 2rpx 12rpx;
  border-radius: 6rpx;
  background: $brand-color;
  color: #fff;
  font-size: 20rpx;
}

.seckill-strip__text {
  flex: 1;
  font-size: 22rpx;
  color: $brand-color-deep;
}

.coupon-strip {
  margin-top: 18rpx;
  display: flex;
  align-items: center;
  gap: 12rpx;
  padding: 14rpx 20rpx;
  background: $brand-color-weak;
  border-radius: $radius-sm;
}

.coupon-strip__tag {
  font-size: 22rpx;
  color: $text-inverse;
  background: $brand-color;
  border-radius: 4rpx;
  padding: 0 8rpx;
}

.coupon-strip__text {
  flex: 1;
  font-size: 24rpx;
  color: $brand-color-deep;
}

.coupon-strip__more {
  font-size: 22rpx;
  color: $brand-color-deep;
}

.head {
  background: $bg-card;
  padding: 16rpx $page-padding 24rpx;
}

.head__name {
  font-size: 32rpx;
  font-weight: 700;
  line-height: 46rpx;
}

.head__tags {
  margin-top: 12rpx;
  display: flex;
  gap: 8rpx;
}

.head__tag {
  font-size: 20rpx;
  color: $brand-color-deep;
  border: 1rpx solid $brand-color-border;
  border-radius: 4rpx;
  padding: 2rpx 8rpx;
}

.card {
  margin: 16rpx $page-padding;
}

.rows {
  padding: 0 24rpx;
}

.row {
  display: flex;
  align-items: center;
  gap: 20rpx;
  min-height: 88rpx;
}

.row__label {
  width: 68rpx;
  font-size: 24rpx;
  color: $text-placeholder;
}

.row__value {
  flex: 1;
  font-size: 26rpx;
  color: $text-primary;
}

.row__arrow {
  color: $text-placeholder;
}

.page {
  padding-bottom: calc(130rpx + env(safe-area-inset-bottom));
  box-sizing: border-box;
}

.reviews-card {
  margin: 0 $page-padding 16rpx;
  display: flex;
  flex-direction: column;
  gap: 20rpx;
}

.reviews__head {
  display: flex;
  justify-content: space-between;
  align-items: baseline;
}

.reviews__title {
  font-size: 28rpx;
  font-weight: 600;
}

.reviews__score {
  font-size: 26rpx;
  color: $brand-color-deep;
}

.review {
  display: flex;
  flex-direction: column;
  gap: 8rpx;
  padding-bottom: 18rpx;
  border-bottom: 1rpx solid $border-color;
}

.review:last-child {
  border-bottom: 0;
  padding-bottom: 0;
}

.review__user {
  display: flex;
  align-items: center;
  gap: 10rpx;
}

.review__avatar {
  width: 40rpx;
  height: 40rpx;
  border-radius: 50%;
}

.review__name {
  font-size: 24rpx;
  color: $text-secondary;
}

.review__stars {
  font-size: 24rpx;
  color: $brand-color-deep;
}

.review__content {
  font-size: 26rpx;
  line-height: 38rpx;
}

.review__reply {
  font-size: 24rpx;
  color: $text-secondary;
  background: $bg-page;
  border-radius: $radius-sm;
  padding: 10rpx 14rpx;
}

.review__images {
  display: flex;
  flex-wrap: wrap;
  gap: 10rpx;
  margin-top: 8rpx;
}

.review__image {
  width: 150rpx;
  height: 150rpx;
  border-radius: $radius-sm;
  background: $bg-image;
}

.tabs-card {
  padding: 0 24rpx 24rpx;
  margin-bottom: 24rpx;
}

.tabs {
  display: flex;
  gap: 40rpx;
  padding: 24rpx 0;
  border-bottom: 1rpx solid $border-color;
}

.tabs__item {
  font-size: 26rpx;
  color: $text-secondary;
}

.tabs__item--active {
  color: $brand-color-deep;
  font-weight: 700;
  position: relative;
}

.tabs__item--active::after {
  content: '';
  position: absolute;
  left: 50%;
  bottom: -24rpx;
  transform: translateX(-50%);
  width: 40rpx;
  height: 6rpx;
  border-radius: 3rpx;
  background: $brand-color;
}

.tab-body {
  padding-top: 24rpx;
}

.desc {
  font-size: 26rpx;
  color: $text-secondary;
  line-height: 44rpx;
}

.desc-rich {
  font-size: 26rpx;
  color: $text-secondary;
  line-height: 44rpx;
}

.desc-image {
  width: 100%;
  margin-top: 16rpx;
  border-radius: $radius-sm;
  background: $bg-image;
}

.param {
  display: flex;
  padding: 16rpx 0;
  border-bottom: 1rpx solid $border-color;
}

.param__label {
  width: 160rpx;
  font-size: 24rpx;
  color: $text-placeholder;
}

.param__value {
  flex: 1;
  font-size: 24rpx;
  color: $text-primary;
}

.actions {
  position: fixed;
  left: 0;
  right: 0;
  bottom: 0;
  min-height: 110rpx;
  background: $bg-card;
  display: flex;
  align-items: center;
  padding: 0 20rpx constant(safe-area-inset-bottom);
  padding: 0 20rpx env(safe-area-inset-bottom);
  gap: 12rpx;
  border-top: 1rpx solid $border-color;
  box-sizing: content-box;
  z-index: 10;
}

.actions__icon {
  width: 76rpx;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 2rpx;
}

.actions__glyph {
  font-size: 34rpx;
  color: $text-placeholder;
  transition: color 0.2s ease;
}

.actions__text {
  font-size: 20rpx;
  color: $text-placeholder;
  transition: color 0.2s ease;
}

.actions__icon--active .actions__glyph {
  color: $brand-color;
}

.actions__icon--active .actions__text {
  color: $brand-color-deep;
}

.actions__add,
.actions__buy {
  flex: 1;
  height: 76rpx;
  line-height: 76rpx;
  text-align: center;
  border-radius: $radius-pill;
  font-size: 27rpx;
}

.actions__add {
  color: $brand-color-deep;
  border: 1rpx solid $brand-color;
}

.actions__buy {
  background: $brand-color-deep;
  color: $text-inverse;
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
  border-radius: $radius-lg $radius-lg 0 0;
  padding: 28rpx $page-padding calc(28rpx + env(safe-area-inset-bottom));
}

.sheet__head {
  display: flex;
  gap: 20rpx;
  align-items: flex-start;
}

.sheet__cover {
  width: 160rpx;
  height: 160rpx;
  border-radius: $radius-sm;
  background: $bg-image;
}

.sheet__info {
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: 12rpx;
}

.sheet__stock {
  font-size: 22rpx;
  color: $text-placeholder;
}

.sheet__close {
  font-size: 30rpx;
  color: $text-placeholder;
  padding: 0 8rpx;
}

.sheet__group {
  margin-top: 28rpx;
}

.sheet__label {
  font-size: 24rpx;
  color: $text-secondary;
}

.sheet__skus {
  margin-top: 14rpx;
  display: flex;
  flex-wrap: wrap;
  gap: 14rpx;
}

.sheet__sku {
  padding: 10rpx 28rpx;
  font-size: 24rpx;
  border-radius: $radius-sm;
  background: $bg-subtle;
  border: 1rpx solid transparent;
}

.sheet__sku--active {
  color: $brand-color-deep;
  border-color: $brand-color;
  background: $brand-color-weak;
}

.sheet__qty {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.stepper {
  display: flex;
  align-items: center;
  border: 1rpx solid $border-color;
  border-radius: 8rpx;
}

.stepper__btn {
  width: 56rpx;
  text-align: center;
  font-size: 28rpx;
  color: $text-secondary;
}

.stepper__value {
  min-width: 56rpx;
  text-align: center;
  font-size: 26rpx;
}

.sheet__submit {
  margin-top: 32rpx;
  height: 84rpx;
  line-height: 84rpx;
  text-align: center;
  border-radius: $radius-pill;
  background: $brand-color-deep;
  color: $text-inverse;
  font-size: 30rpx;
  font-weight: 600;
}
</style>
