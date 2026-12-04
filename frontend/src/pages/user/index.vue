<script setup lang="ts">
import { computed, ref } from 'vue'
import { onShow } from '@dcloudio/uni-app'
import { useUserStore } from '@/stores/user'
import { getCouponList } from '@/api/user'
import { APP_NAME } from '@/config'

const user = useUserStore()
const couponCount = ref(0)

onShow(async () => {
  user.restore()
  if (!user.isLogin) return
  const coupons = await getCouponList('valid').catch(() => [])
  couponCount.value = coupons.length
})

const orderEntries = [
  { key: 'unpaid', label: '待付款', icon: '💳' },
  { key: 'paid', label: '待发货', icon: '📦' },
  { key: 'shipped', label: '待收货', icon: '🚚' },
  { key: 'completed', label: '已完成', icon: '⭐' }
]

const tools = [
  { key: 'coupon', label: '优惠券', icon: '🎟️', url: '/pagesUser/coupon/index' },
  { key: 'afterSale', label: '我的售后', icon: '🛠️', url: '/pagesOrder/after-sale/list/index' },
  { key: 'address', label: '收货地址', icon: '📍', url: '/pagesUser/address/index' },
  { key: 'favorite', label: '我的收藏', icon: '♡', url: '/pagesUser/favorite/index' }
]

const displayName = computed(() => user.nickname)
const avatarText = computed(() => (displayName.value || '游').slice(0, 1))

function goLogin() {
  uni.navigateTo({ url: '/pagesUser/login/index' })
}

function goOrders(status: string) {
  uni.navigateTo({ url: `/pagesOrder/list/index?status=${status}` })
}

function goTool(url: string) {
  if (url) uni.navigateTo({ url })
}
</script>

<template>
  <view class="page">
    <view class="hero">
      <view class="hero__top">
        <text class="hero__brand">{{ APP_NAME }}</text>
      </view>
      <view class="hero__user" @tap="!user.isLogin && goLogin()">
        <image v-if="user.profile?.avatar" class="avatar" :src="user.profile.avatar" mode="aspectFill" />
        <view v-else class="avatar avatar--text">{{ avatarText }}</view>
        <view class="hero__info">
          <text class="hero__name">{{ user.isLogin ? displayName : '点击登录' }}</text>
          <text class="hero__desc">{{ user.isLogin ? '欢迎回来，今天也要开心呀' : '登录后查看订单与优惠' }}</text>
        </view>
        <text v-if="!user.isLogin" class="hero__login">登录 ›</text>
      </view>
    </view>

    <view class="assets" @tap="goTool('/pagesUser/coupon/index')">
      <view class="assets__item">
        <text class="assets__num">{{ couponCount }}</text>
        <text class="assets__label">可用优惠券</text>
      </view>
    </view>

    <view class="card orders">
      <view class="orders__head">
        <text class="orders__title">我的订单</text>
        <text class="orders__all" @tap="goOrders('all')">全部订单 ›</text>
      </view>
      <view class="orders__grid">
        <view v-for="item in orderEntries" :key="item.key" class="orders__item" @tap="goOrders(item.key)">
          <text class="orders__icon">{{ item.icon }}</text>
          <text class="orders__label">{{ item.label }}</text>
        </view>
      </view>
    </view>

    <view class="card services">
      <view class="services__head">
        <text class="orders__title">我的服务</text>
      </view>
      <view class="services__grid">
        <view v-for="item in tools" :key="item.key" class="services__item" @tap="goTool(item.url)">
          <text class="services__icon">{{ item.icon }}</text>
          <text class="services__label">{{ item.label }}</text>
        </view>
      </view>
    </view>
  </view>
</template>

<style scoped lang="scss">
.hero {
  padding: 24rpx $page-padding 100rpx;
  background: linear-gradient(180deg, #ffa8c9 0%, $brand-color-light 40%, $brand-color 100%);
}

.hero__top {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.hero__brand {
  font-size: 30rpx;
  font-weight: 700;
  color: $text-inverse;
}

.hero__setting {
  font-size: 34rpx;
  color: rgba(255, 255, 255, 0.9);
}

.hero__user {
  margin-top: 32rpx;
  display: flex;
  align-items: center;
  gap: 20rpx;
}

.avatar {
  width: 120rpx;
  height: 120rpx;
  border-radius: 50%;
  background: rgba(255, 255, 255, 0.35);
  border: 4rpx solid rgba(255, 255, 255, 0.6);
}

.avatar--text {
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 44rpx;
  color: $text-inverse;
}

.hero__info {
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: 8rpx;
}

.hero__name {
  font-size: 36rpx;
  font-weight: 700;
  color: $text-inverse;
}

.hero__desc {
  font-size: 22rpx;
  color: rgba(255, 255, 255, 0.85);
}

.hero__login {
  font-size: 24rpx;
  color: $text-inverse;
  padding: 8rpx 24rpx;
  border: 1rpx solid rgba(255, 255, 255, 0.7);
  border-radius: $radius-pill;
}

.assets {
  margin: -80rpx $page-padding 0;
  background: $bg-card;
  border-radius: $radius-md;
  box-shadow: $shadow-card;
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  padding: 28rpx 0;
  position: relative;
  z-index: 1;
}

.assets__item {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 6rpx;
}

.assets__num {
  font-size: 36rpx;
  font-weight: 700;
  font-variant-numeric: tabular-nums;
}

.assets__label {
  font-size: 22rpx;
  color: $text-placeholder;
}

.vip {
  margin: 20rpx $page-padding 0;
  padding: 20rpx 24rpx;
  border-radius: $radius-md;
  background: linear-gradient(90deg, #2c2c2c, #4a3a2a);
  display: flex;
  align-items: center;
  gap: 16rpx;
}

.vip__title {
  font-size: 26rpx;
  font-weight: 700;
  color: #f6e0ad;
}

.vip__desc {
  flex: 1;
  font-size: 20rpx;
  color: rgba(246, 224, 173, 0.75);
}

.vip__btn {
  font-size: 22rpx;
  color: #f6e0ad;
  border: 1rpx solid #f6e0ad;
  border-radius: $radius-pill;
  padding: 6rpx 18rpx;
}

.card {
  margin: 20rpx $page-padding;
}

.orders__head {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.orders__title {
  font-size: 28rpx;
  font-weight: 700;
}

.orders__all {
  font-size: 22rpx;
  color: $text-placeholder;
}

.orders__grid {
  margin-top: 24rpx;
  display: grid;
  grid-template-columns: repeat(4, 1fr);
}

.orders__item {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 8rpx;
}

.orders__icon {
  font-size: 44rpx;
}

.orders__label {
  font-size: 23rpx;
  color: $text-secondary;
}

.services__head {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.services__grid {
  margin-top: 24rpx;
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  row-gap: 28rpx;
}

.services__item {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 8rpx;
}

.services__icon {
  font-size: 40rpx;
  color: $text-secondary;
}

.services__label {
  font-size: 23rpx;
  color: $text-secondary;
}
</style>
