<script setup lang="ts">
import { computed, ref } from 'vue'
import { onShow } from '@dcloudio/uni-app'
import { useUserStore } from '@/stores/user'
import { getUserAssets } from '@/api/user'

const user = useUserStore()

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
const couponCount = ref(0)
const points = ref(0)
const levelName = ref('普通会员')
const growthValue = ref(0)
const growthProgress = ref(0)
const nextLevelName = ref('')
const nextLevelGrowth = ref(0)

const emptyAssets = {
  points: 0, couponCount: 0, memberLevel: 1, memberLevelName: '普通会员', growthValue: 0,
  nextLevelName: '银卡会员', nextLevelGrowth: 500, growthProgress: 0, pointsRate: 1
}

onShow(async () => {
  user.restore()
  if (!user.isLogin) {
    couponCount.value = 0
    points.value = 0
    levelName.value = '普通会员'
    growthValue.value = 0
    growthProgress.value = 0
    nextLevelName.value = ''
    return
  }
  const assets = await getUserAssets().catch(() => emptyAssets)
  couponCount.value = assets.couponCount
  points.value = assets.points
  levelName.value = assets.memberLevelName
  growthValue.value = assets.growthValue
  growthProgress.value = assets.growthProgress
  nextLevelName.value = assets.nextLevelName || ''
  nextLevelGrowth.value = assets.nextLevelGrowth || 0
})

const orderEntries = [
  { key: 'unpaid', label: '待付款', icon: '💳' },
  { key: 'paid', label: '待发货', icon: '📦' },
  { key: 'shipped', label: '待收货', icon: '🚚' },
  { key: 'completed', label: '已完成', icon: '⭐' }
]

const tools = [
  { key: 'member', label: '会员等级', icon: '👑', url: '/pagesUser/member/index' },
  { key: 'points', label: '积分明细', icon: '⭐', url: '/pagesUser/points/index' },
  { key: 'couponCenter', label: '领券中心', icon: '🎁', url: '/pagesUser/coupon-center/index' },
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
    <view class="hero" :style="statusBarHeight ? { paddingTop: statusBarHeight + 'px' } : {}">
      <view
        class="hero__user"
        :style="capsuleGap ? { paddingRight: capsuleGap + 'px' } : {}"
        @tap="!user.isLogin && goLogin()"
      >
        <image v-if="user.profile?.avatar" class="avatar" :src="user.profile.avatar" mode="aspectFill" />
        <view v-else class="avatar avatar--text">{{ avatarText }}</view>
        <view class="hero__info">
          <view class="hero__name-row">
            <text class="hero__name">{{ user.isLogin ? displayName : '点击登录' }}</text>
            <text v-if="user.isLogin" class="hero__level">{{ levelName }}</text>
          </view>
          <text class="hero__desc">{{ user.isLogin ? '欢迎回来，今天也要开心呀' : '登录后查看订单与优惠' }}</text>
        </view>
        <text v-if="!user.isLogin" class="hero__login">登录 ›</text>
      </view>
    </view>

    <view class="assets">
      <view class="assets__item">
        <text class="assets__num">{{ points }}</text>
        <text class="assets__label">可用积分</text>
      </view>
      <view class="assets__item" @tap="goTool('/pagesUser/coupon/index')">
        <view class="assets__num-wrap">
          <text class="assets__num">{{ couponCount }}</text>
          <view v-if="couponCount > 0" class="dot" />
        </view>
        <text class="assets__label">可用优惠券</text>
      </view>
      <view class="assets__item" @tap="goTool('/pagesUser/member/index')">
        <text class="assets__num assets__num--level">{{ levelName }}</text>
        <text class="assets__label">会员等级</text>
      </view>
    </view>

    <view v-if="user.isLogin" class="vip" @tap="goTool('/pagesUser/member/index')">
      <view class="vip__head">
        <text class="vip__title">{{ levelName }}</text>
        <text class="vip__btn">会员权益 ›</text>
      </view>
      <text class="vip__desc">
        成长值 {{ growthValue }}{{ nextLevelName ? ` · 距${nextLevelName}还差 ${Math.max(0, nextLevelGrowth - growthValue)}` : ' · 已是最高等级' }}
      </text>
      <view class="vip__track">
        <view class="vip__bar" :style="{ width: `${growthProgress}%` }" />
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
          <view class="services__icon-wrap">
            <text class="services__icon">{{ item.icon }}</text>
            <view v-if="item.key === 'coupon' && couponCount > 0" class="badge">{{ couponCount }}</view>
          </view>
          <text class="services__label">{{ item.label }}</text>
        </view>
      </view>
    </view>
  </view>
</template>

<style scoped lang="scss">
.hero {
  padding: 24rpx $page-padding 100rpx;
  background: linear-gradient(180deg, $brand-color-deep 0%, $brand-color-deep 100%);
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

.hero__name-row {
  display: flex;
  align-items: center;
  gap: 12rpx;
}

.hero__name {
  font-size: 36rpx;
  font-weight: 700;
  color: $text-inverse;
}

.hero__level {
  font-size: 20rpx;
  color: #f6e0ad;
  border: 1rpx solid rgba(246, 224, 173, 0.6);
  border-radius: $radius-pill;
  padding: 2rpx 12rpx;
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

.assets__num-wrap {
  position: relative;
  display: inline-block;
}

/* 有可用券时飘红点：券是后台静默发的，不给提示用户不会进来看 */
.dot {
  position: absolute;
  top: 4rpx;
  right: -14rpx;
  width: 14rpx;
  height: 14rpx;
  border-radius: 50%;
  background: $accent-hot;
}

.assets__num--level {
  font-size: 26rpx;
}

.assets__label {
  font-size: 22rpx;
  color: $text-placeholder;
}

.vip {
  margin: 20rpx $page-padding 0;
  padding: 22rpx 24rpx;
  border-radius: $radius-md;
  background: linear-gradient(90deg, #2c2c2c, #4a3a2a);
  display: flex;
  flex-direction: column;
  gap: 12rpx;
}

.vip__head {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.vip__title {
  font-size: 28rpx;
  font-weight: 700;
  color: #f6e0ad;
}

.vip__desc {
  font-size: 22rpx;
  color: rgba(246, 224, 173, 0.75);
}

.vip__track {
  height: 8rpx;
  border-radius: $radius-pill;
  background: rgba(246, 224, 173, 0.25);
  overflow: hidden;
}

.vip__bar {
  height: 100%;
  border-radius: $radius-pill;
  background: #f6e0ad;
}

.vip__btn {
  font-size: 22rpx;
  color: #f6e0ad;
  border: 1rpx solid #f6e0ad;
  border-radius: $radius-pill;
  padding: 4rpx 16rpx;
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

.services__icon-wrap {
  position: relative;
  display: inline-block;
}

.badge {
  position: absolute;
  top: -10rpx;
  right: -24rpx;
  min-width: 28rpx;
  height: 28rpx;
  padding: 0 6rpx;
  border-radius: $radius-pill;
  background: $accent-hot;
  color: $text-inverse;
  font-size: 18rpx;
  line-height: 28rpx;
  text-align: center;
}

.services__label {
  font-size: 23rpx;
  color: $text-secondary;
}
</style>
