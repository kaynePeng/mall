<script setup lang="ts">
import { computed, onUnmounted, ref } from 'vue'
import { onLoad } from '@dcloudio/uni-app'
import PriceTag from '@/components/PriceTag.vue'
import { getSeckillList } from '@/api/seckill'
import { fenToYuan } from '@/utils/format'
import { parseServerTime, splitCountdown } from '@/utils/time'
import type { SeckillItem } from '@/api/types'

const items = ref<SeckillItem[]>([])
const loading = ref(true)
const serverBase = ref(0)
const localBase = ref(0)
const tick = ref(0)
let timer: ReturnType<typeof setInterval> | undefined

const nowMs = computed(() => {
  tick.value
  return serverBase.value + (Date.now() - localBase.value)
})

const headline = computed(() => {
  const live = items.value.find((i) => i.status === 'live')
  if (live) {
    return { label: '距本场结束', target: parseServerTime(live.endTime) }
  }
  const upcoming = items.value.find((i) => i.status === 'upcoming')
  if (upcoming) {
    return { label: '距下一场开始', target: parseServerTime(upcoming.startTime) }
  }
  return { label: '本场已结束', target: 0 }
})

const countdown = computed(() => splitCountdown(headline.value.target - nowMs.value))

function progress(item: SeckillItem) {
  const total = item.stock + item.sold
  return total <= 0 ? 100 : Math.min(100, Math.round((item.sold / total) * 100))
}

function statusText(item: SeckillItem) {
  if (item.status === 'upcoming') return '即将开始'
  if (item.status === 'ended') return '已结束'
  if (item.stock <= 0) return '已抢光'
  return '立即抢'
}

function goBuy(item: SeckillItem) {
  if (item.status !== 'live' || item.stock <= 0) {
    uni.showToast({ title: statusText(item), icon: 'none' })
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

async function load() {
  loading.value = true
  try {
    const data = await getSeckillList()
    items.value = data.list
    serverBase.value = parseServerTime(data.serverTime)
    localBase.value = Date.now()
    tick.value += 1
  } finally {
    loading.value = false
  }
}

onLoad(() => {
  load()
  timer = setInterval(() => {
    tick.value += 1
  }, 1000)
})

onUnmounted(() => {
  if (timer) clearInterval(timer)
})
</script>

<template>
  <view class="page">
    <view class="hero">
      <view class="hero__badge">限时秒杀</view>
      <text class="hero__title">手慢无，抢完即止</text>
      <view class="hero__timer">
        <text class="hero__label">{{ headline.label }}</text>
        <text class="hero__num">{{ countdown.h }}</text>
        <text class="hero__sep">:</text>
        <text class="hero__num">{{ countdown.m }}</text>
        <text class="hero__sep">:</text>
        <text class="hero__num">{{ countdown.s }}</text>
      </view>
    </view>

    <view v-if="loading" class="state">加载中...</view>
    <view v-else-if="!items.length" class="state">暂无秒杀场次</view>

    <view v-else class="list">
      <view v-for="item in items" :key="item.id" class="card">
        <image class="card__cover" :src="item.cover" mode="aspectFill" />
        <view class="card__info">
          <text class="card__name ellipsis-2">{{ item.name }}</text>
          <text v-if="item.spec" class="card__spec">{{ item.spec }}</text>
          <view class="card__prices">
            <PriceTag :value="item.seckillPrice" :size="34" />
            <text class="card__origin">¥{{ fenToYuan(item.originalPrice) }}</text>
          </view>
          <view class="card__bar">
            <view class="card__bar-fill" :style="{ width: `${progress(item)}%` }" />
            <text class="card__bar-text">已抢 {{ item.sold }} 件，剩 {{ item.stock }} 件</text>
          </view>
          <view class="card__bottom">
            <text class="card__limit">每人限购 {{ item.perUserLimit }} 件</text>
            <view
              class="card__btn"
              :class="{ 'card__btn--disabled': item.status !== 'live' || item.stock <= 0 }"
              @tap="goBuy(item)"
            >
              {{ statusText(item) }}
            </view>
          </view>
        </view>
      </view>
    </view>
  </view>
</template>

<style scoped lang="scss">
.page {
  min-height: 100vh;
  background: $bg-page;
  padding-bottom: 40rpx;
}

.hero {
  background: linear-gradient(135deg, #ff5a8f 0%, #ff327e 55%, #d81b60 100%);
  padding: 40rpx $page-padding 52rpx;
  color: #fff;
  display: flex;
  flex-direction: column;
  gap: 16rpx;
}

.hero__badge {
  align-self: flex-start;
  font-size: 22rpx;
  padding: 6rpx 18rpx;
  border-radius: 20rpx;
  background: rgba(255, 255, 255, 0.2);
}

.hero__title {
  font-size: 38rpx;
  font-weight: 700;
}

.hero__timer {
  display: flex;
  align-items: center;
  gap: 8rpx;
  margin-top: 8rpx;
}

.hero__label {
  font-size: 24rpx;
  margin-right: 8rpx;
  opacity: 0.9;
}

.hero__num {
  min-width: 54rpx;
  height: 46rpx;
  line-height: 46rpx;
  text-align: center;
  font-size: 26rpx;
  font-weight: 700;
  color: #ff327e;
  background: #fff;
  border-radius: 8rpx;
}

.hero__sep {
  font-size: 26rpx;
  font-weight: 700;
}

.state {
  padding: 120rpx 0;
  text-align: center;
  color: $text-placeholder;
  font-size: 26rpx;
}

.list {
  padding: 24rpx $page-padding 0;
  display: flex;
  flex-direction: column;
  gap: 20rpx;
}

.card {
  display: flex;
  gap: 20rpx;
  padding: 20rpx;
  background: $bg-card;
  border-radius: $radius-md;
}

.card__cover {
  width: 220rpx;
  height: 220rpx;
  border-radius: $radius-sm;
  background: $bg-image;
  flex-shrink: 0;
}

.card__info {
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: 8rpx;
  min-width: 0;
}

.card__name {
  font-size: 28rpx;
  font-weight: 600;
  line-height: 40rpx;
}

.card__spec {
  font-size: 22rpx;
  color: $text-placeholder;
}

.card__prices {
  display: flex;
  align-items: baseline;
  gap: 12rpx;
}

.card__origin {
  font-size: 22rpx;
  color: $text-placeholder;
  text-decoration: line-through;
}

.card__bar {
  position: relative;
  display: flex;
  align-items: center;
  height: 36rpx;
  border-radius: 18rpx;
  background: #ffe9f0;
  overflow: hidden;
}

.card__bar-fill {
  position: absolute;
  left: 0;
  top: 0;
  bottom: 0;
  background: #ffd0e0;
}

.card__bar-text {
  position: relative;
  z-index: 1;
  font-size: 20rpx;
  line-height: 1;
  color: $brand-color-deep;
  padding-left: 12rpx;
}

.card__bottom {
  margin-top: auto;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10rpx;
}

.card__limit {
  font-size: 20rpx;
  color: $text-placeholder;
}

.card__btn {
  padding: 0 26rpx;
  height: 58rpx;
  line-height: 58rpx;
  border-radius: 29rpx;
  background: $brand-color;
  color: #fff;
  font-size: 24rpx;
}

.card__btn--disabled {
  background: $text-placeholder;
}
</style>
