<script setup lang="ts">
import { computed } from 'vue'
import { splitPrice } from '@/utils/format'
import { BRAND_COLOR } from '@/constants/theme'

const props = withDefaults(
  defineProps<{
    /** 金额，单位分 */
    value: number
    size?: number
    color?: string
  }>(),
  {
    size: 36,
    color: BRAND_COLOR
  }
)

const parts = computed(() => splitPrice(props.value))
</script>

<template>
  <view class="price" :style="{ color }">
    <text class="price__symbol" :style="{ fontSize: size * 0.6 + 'rpx' }">¥</text>
    <text class="price__int" :style="{ fontSize: size + 'rpx' }">{{ parts.integer }}</text>
    <text class="price__dec" :style="{ fontSize: size * 0.7 + 'rpx' }">.{{ parts.decimal }}</text>
  </view>
</template>

<style scoped lang="scss">
.price {
  display: flex;
  align-items: baseline;
  font-weight: 600;
  font-variant-numeric: tabular-nums;
}

.price__symbol {
  margin-right: 2rpx;
}

.price__dec {
  font-weight: 500;
}
</style>
