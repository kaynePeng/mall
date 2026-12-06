<script setup lang="ts">
import { ref } from 'vue'
import { BG_CARD, TEXT_PRIMARY } from '@/constants/theme'

const props = withDefaults(
  defineProps<{
    title?: string
    showBack?: boolean
    bg?: string
    color?: string
  }>(),
  {
    title: '',
    showBack: true,
    bg: BG_CARD,
    color: TEXT_PRIMARY
  }
)

const statusBarHeight = ref(20)
const navHeight = 44

const sys = uni.getSystemInfoSync()
statusBarHeight.value = sys.statusBarHeight ?? 20

function back() {
  if (getCurrentPages().length > 1) {
    uni.navigateBack({ delta: 1 })
  } else {
    uni.switchTab({ url: '/pages/home/index' })
  }
}
</script>

<template>
  <view class="navbar" :style="{ background: bg, color, paddingTop: statusBarHeight + 'px' }">
    <view class="navbar__bar" :style="{ height: navHeight + 'px' }">
      <view v-if="showBack" class="navbar__back" @tap="back">
        <text class="navbar__back-icon">‹</text>
      </view>
      <text class="navbar__title">{{ title }}</text>
      <view class="navbar__right">
        <slot name="right" />
      </view>
    </view>
  </view>
  <view :style="{ height: statusBarHeight + navHeight + 'px' }" />
</template>

<style scoped lang="scss">
.navbar {
  position: fixed;
  top: 0;
  left: 0;
  right: 0;
  z-index: 999;
  width: 100%;
}

.navbar__bar {
  position: relative;
  display: flex;
  align-items: center;
  padding: 0 24rpx;
}

.navbar__back {
  position: absolute;
  left: 16rpx;
  width: 64rpx;
  height: 64rpx;
  display: flex;
  align-items: center;
  justify-content: center;
}

.navbar__back-icon {
  font-size: 44rpx;
  line-height: 1;
}

.navbar__title {
  flex: 1;
  text-align: center;
  font-size: 32rpx;
  font-weight: 600;
}

.navbar__right {
  position: absolute;
  right: 24rpx;
}

/* #ifdef MP-WEIXIN */
/* 微信小程序右上角胶囊占位 */
.navbar__right {
  padding-right: 96px;
}
/* #endif */
</style>
