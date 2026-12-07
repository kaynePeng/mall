<script setup lang="ts">
import { computed } from 'vue'
import PriceTag from './PriceTag.vue'
import { formatSales, fenToYuan } from '@/utils/format'
import type { Goods } from '@/api/types'

const props = withDefaults(
  defineProps<{
    goods: Goods
    /** grid=双列上图下文，list=单列左图右文 */
    layout?: 'grid' | 'list'
    /** 是否展示券后/权益条 */
    showPromo?: boolean
    /** 是否可点进详情，列表多选时传 false */
    clickable?: boolean
  }>(),
  { layout: 'grid', showPromo: true, clickable: true }
)

const originPrice = computed(() => props.goods.originPrice || 0)
const promo = computed(() => props.goods.tags?.[0] || '')

function goDetail() {
  if (!props.clickable) return
  uni.navigateTo({ url: `/pagesGoods/detail/index?id=${props.goods.id}` })
}
</script>

<template>
  <view class="goods-card" :class="`goods-card--${layout}`" @tap="goDetail">
    <view class="goods-card__media">
      <image class="goods-card__cover" :src="goods.cover" mode="aspectFill" lazy-load />
      <text v-if="showPromo && promo" class="goods-card__badge">{{ promo }}</text>
    </view>
    <view class="goods-card__body">
      <text class="goods-card__name ellipsis-2">{{ goods.name }}</text>
      <view class="goods-card__meta" v-if="layout === 'list'">
        <text class="goods-card__sales">已售 {{ formatSales(goods.sales) }}</text>
      </view>
      <view v-if="showPromo && goods.tags && goods.tags.length > 1" class="goods-card__promo">
        <text class="goods-card__promo-tag">惠</text>
        <text class="goods-card__promo-text">{{ goods.tags[1] }}</text>
      </view>
      <view class="goods-card__bottom">
        <view class="goods-card__price">
          <PriceTag :value="goods.price" :size="layout === 'list' ? 36 : 30" />
          <text v-if="originPrice > goods.price" class="goods-card__origin">¥{{ layout === 'list' ? fenToYuan(originPrice) : Math.floor(originPrice / 100) }}</text>
        </view>
      </view>
    </view>
  </view>
</template>

<style scoped lang="scss">
.goods-card {
  width: 100%;
  min-width: 0;
  box-sizing: border-box;
  background: $bg-card;
  border-radius: $radius-md;
  overflow: hidden;
  display: flex;
  flex-direction: column;
}

.goods-card--list {
  flex-direction: row;
  padding: 20rpx;
  gap: 20rpx;
}

.goods-card__media {
  position: relative;
  flex-shrink: 0;
}

.goods-card__cover {
  width: 100%;
  height: 300rpx;
  display: block;
  background: $bg-image;
}

.goods-card--list .goods-card__cover {
  width: 220rpx;
  height: 220rpx;
  border-radius: $radius-sm;
}

.goods-card__badge {
  position: absolute;
  left: 12rpx;
  top: 12rpx;
  padding: 2rpx 12rpx;
  font-size: 20rpx;
  color: $text-inverse;
  background: $brand-color;
  border-radius: $radius-pill;
}

.goods-card__body {
  flex: 1;
  min-width: 0;
  padding: 16rpx 20rpx 20rpx;
  display: flex;
  flex-direction: column;
}

.goods-card__name {
  font-size: 28rpx;
  line-height: 40rpx;
  color: $text-primary;
}

.goods-card--list .goods-card__name {
  font-size: 28rpx;
  -webkit-line-clamp: 2;
}

.goods-card__meta {
  margin-top: 8rpx;
}

.goods-card__promo {
  margin-top: 10rpx;
  display: flex;
  align-items: center;
  gap: 8rpx;
  min-width: 0;
}

.goods-card__promo-tag {
  font-size: 20rpx;
  color: $accent-color;
  border: 1rpx solid rgba(255, 162, 0, 0.45);
  border-radius: 4rpx;
  padding: 0 6rpx;
  line-height: 28rpx;
}

.goods-card__promo-text {
  flex: 1;
  min-width: 0;
  line-height: 1.4;
  font-size: 22rpx;
  color: $accent-color;
}

.goods-card__bottom {
  padding-top: 12rpx;
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  gap: 8rpx;
}

.goods-card__price {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-wrap: wrap;
  align-items: baseline;
  gap: 8rpx;
}

.goods-card__origin {
  font-size: 20rpx;
  color: $text-placeholder;
  text-decoration: line-through;
}

.goods-card__sales {
  font-size: 20rpx;
  color: $text-placeholder;
  white-space: nowrap;
  flex-shrink: 0;
}
</style>
