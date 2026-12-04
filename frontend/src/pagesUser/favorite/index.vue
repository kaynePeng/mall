<script setup lang="ts">
import { ref } from 'vue'
import { onReachBottom, onShow } from '@dcloudio/uni-app'
import EmptyState from '@/components/EmptyState.vue'
import GoodsCard from '@/components/GoodsCard.vue'
import { getFavoriteList, removeFavorite } from '@/api/user'
import type { Goods } from '@/api/types'

const goods = ref<Goods[]>([])
const page = ref(1)
const finished = ref(false)
const loading = ref(false)

async function load(reset = false) {
  if (loading.value || (finished.value && !reset)) return
  loading.value = true
  try {
    if (reset) {
      page.value = 1
      finished.value = false
    }
    const data = await getFavoriteList({ page: page.value, pageSize: 10 })
    goods.value = reset ? data.list : [...goods.value, ...data.list]
    finished.value = goods.value.length >= data.total
    page.value += 1
  } catch {
    if (reset) goods.value = []
  } finally {
    loading.value = false
  }
}

onShow(() => load(true))
onReachBottom(() => load())

async function cancel(item: Goods) {
  try {
    await removeFavorite(item.id)
    goods.value = goods.value.filter((g) => g.id !== item.id)
    uni.showToast({ title: '已取消收藏', icon: 'none' })
  } catch (err) {
    uni.showToast({ title: err instanceof Error ? err.message : '操作失败', icon: 'none' })
  }
}
</script>

<template>
  <view class="page">
    <view class="goods-grid" v-if="goods.length">
      <view v-for="item in goods" :key="item.id" class="cell">
        <GoodsCard :goods="item" />
        <text class="cell__cancel" @tap.stop="cancel(item)">取消收藏</text>
      </view>
    </view>
    <EmptyState v-else text="还没有收藏商品" icon="❤️" />
    <view v-if="finished && goods.length" class="end">没有更多了</view>
  </view>
</template>

<style scoped lang="scss">
.goods-grid {
  padding: 16rpx;
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 12rpx;
}

.cell {
  position: relative;
}

.cell__cancel {
  position: absolute;
  right: 12rpx;
  top: 12rpx;
  padding: 6rpx 14rpx;
  border-radius: $radius-pill;
  background: rgba(0, 0, 0, 0.45);
  color: $text-inverse;
  font-size: 20rpx;
}

.end {
  padding: 24rpx;
  text-align: center;
  font-size: 22rpx;
  color: $text-placeholder;
}
</style>
