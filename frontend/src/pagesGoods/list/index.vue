<script setup lang="ts">
import { ref } from 'vue'
import { onLoad, onReachBottom } from '@dcloudio/uni-app'
import GoodsCard from '@/components/GoodsCard.vue'
import EmptyState from '@/components/EmptyState.vue'
import { getGoodsList } from '@/api/goods'
import type { Goods } from '@/api/types'

const goods = ref<Goods[]>([])
const page = ref(1)
const hasMore = ref(true)
const loading = ref(false)
const categoryId = ref('')
const keyword = ref('')

async function loadMore() {
  if (loading.value || !hasMore.value) return
  loading.value = true
  try {
    const res = await getGoodsList({
      page: page.value,
      pageSize: 10,
      categoryId: categoryId.value || undefined,
      keyword: keyword.value || undefined
    })
    goods.value.push(...res.list)
    hasMore.value = goods.value.length < res.total
    page.value += 1
  } catch {
    hasMore.value = false
  } finally {
    loading.value = false
  }
}

onLoad((query) => {
  categoryId.value = (query?.categoryId as string) || ''
  keyword.value = (query?.keyword as string) || ''
  loadMore()
})

onReachBottom(() => {
  loadMore()
})
</script>

<template>
  <view class="page">
    <view class="goods-grid">
      <view v-for="item in goods" :key="item.id" class="goods-col">
        <GoodsCard :goods="item" />
      </view>
    </view>
    <EmptyState v-if="!loading && !goods.length" text="没有找到相关商品" />
    <view v-if="goods.length" class="load-more">
      <text>{{ hasMore ? '上拉加载更多' : '没有更多了' }}</text>
    </view>
  </view>
</template>

<style scoped lang="scss">
.goods-grid {
  padding: 16rpx;
  display: flex;
  flex-wrap: wrap;
}

.goods-col {
  width: 50%;
  min-width: 0;
  box-sizing: border-box;
  padding-right: 12rpx;
  align-self: flex-start;
}

.goods-col:nth-child(2n) {
  padding-right: 0;
}

.load-more {
  padding: 24rpx;
  text-align: center;
  font-size: 24rpx;
  color: $text-placeholder;
}
</style>
