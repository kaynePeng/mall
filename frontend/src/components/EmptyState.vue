<script setup lang="ts">
withDefaults(
  defineProps<{
    text?: string
    icon?: string
  }>(),
  {
    text: '暂无数据',
    icon: '📦'
  }
)
</script>

<template>
  <view class="empty">
    <view class="empty__ring">
      <text class="empty__icon">{{ icon }}</text>
    </view>
    <text class="empty__text">{{ text }}</text>
    <slot />
  </view>
</template>

<style scoped lang="scss">
.empty {
  padding: 100rpx 0;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 24rpx;
}

.empty__ring {
  width: 200rpx;
  height: 200rpx;
  border-radius: 50%;
  background: $brand-color-weak;
  display: flex;
  align-items: center;
  justify-content: center;
}

.empty__icon {
  font-size: 80rpx;
  opacity: 0.75;
}

.empty__text {
  font-size: 26rpx;
  color: $text-placeholder;
}
</style>
