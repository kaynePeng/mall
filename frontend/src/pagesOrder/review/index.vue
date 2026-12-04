<script setup lang="ts">
import { computed, ref } from 'vue'
import { onLoad } from '@dcloudio/uni-app'
import { getOrderDetail } from '@/api/order'
import { submitReview } from '@/api/review'
import type { Order } from '@/api/types'

interface ReviewDraft {
  rating: number
  content: string
}

const order = ref<Order | null>(null)
const drafts = ref<Record<string, ReviewDraft>>({})
const submitting = ref(false)

onLoad(async (query) => {
  const orderId = (query?.orderId as string) || ''
  if (!orderId) return
  try {
    order.value = await getOrderDetail(orderId)
    const map: Record<string, ReviewDraft> = {}
    for (const item of order.value.items || []) {
      if (!item.reviewed) map[item.id] = { rating: 5, content: '' }
    }
    drafts.value = map
  } catch {
    uni.showToast({ title: '订单加载失败', icon: 'none' })
  }
})

const pendingItems = computed(() => (order.value?.items || []).filter((item) => !item.reviewed))
const canSubmit = computed(() =>
  pendingItems.value.length > 0 && pendingItems.value.every((item) => (drafts.value[item.id]?.content || '').trim())
)

function setRating(itemId: string, rating: number) {
  drafts.value[itemId].rating = rating
}

function setContent(itemId: string, content: string) {
  drafts.value[itemId].content = content
}

async function submitAll() {
  if (!order.value || !canSubmit.value || submitting.value) return
  submitting.value = true
  try {
    for (const item of pendingItems.value) {
      const draft = drafts.value[item.id]
      await submitReview({
        orderId: order.value.id,
        orderItemId: item.id,
        rating: draft.rating,
        content: draft.content.trim()
      })
    }
    uni.showToast({ title: '评价已提交', icon: 'success' })
    setTimeout(() => uni.navigateBack(), 800)
  } catch (err) {
    uni.showToast({ title: err instanceof Error ? err.message : '提交失败', icon: 'none' })
  } finally {
    submitting.value = false
  }
}
</script>

<template>
  <view class="page" v-if="order">
    <view v-if="!pendingItems.length" class="empty">这笔订单的商品都已评价，感谢你的反馈。</view>

    <view v-for="item in pendingItems" :key="item.id" class="card review-item">
      <view class="goods">
        <image class="goods__cover" :src="item.cover" mode="aspectFill" />
        <text class="goods__name ellipsis-2">{{ item.name }}</text>
      </view>
      <view class="stars">
        <text v-for="star in 5" :key="star" class="stars__item"
              :class="{ 'stars__item--active': star <= drafts[item.id].rating }"
              @tap="setRating(item.id, star)">★</text>
        <text class="stars__label">{{ drafts[item.id].rating }} 星</text>
      </view>
      <textarea class="content" :value="drafts[item.id].content" maxlength="500"
                placeholder="说说商品的使用感受，帮助其他买家做选择"
                @input="(e: any) => setContent(item.id, e.detail.value)" />
    </view>

    <view v-if="pendingItems.length" class="footer">
      <button class="submit" :disabled="!canSubmit || submitting" :loading="submitting" @tap="submitAll">
        提交评价
      </button>
    </view>
  </view>
</template>

<style scoped lang="scss">
.page {
  padding: 16rpx $page-padding calc(32rpx + env(safe-area-inset-bottom));
}

.card {
  background: $bg-card;
  border-radius: $radius-md;
  padding: 24rpx;
  margin-bottom: 16rpx;
}

.goods {
  display: flex;
  align-items: center;
  gap: 16rpx;
}

.goods__cover {
  width: 96rpx;
  height: 96rpx;
  border-radius: $radius-sm;
  background: $bg-image;
}

.goods__name {
  flex: 1;
  font-size: 26rpx;
  line-height: 36rpx;
}

.stars {
  display: flex;
  align-items: center;
  gap: 8rpx;
  margin: 24rpx 0 16rpx;
}

.stars__item {
  font-size: 40rpx;
  color: #f7d2df;
}

.stars__item--active {
  color: $brand-color-deep;
}

.stars__label {
  font-size: 24rpx;
  color: $text-secondary;
  margin-left: 8rpx;
}

.content {
  width: 100%;
  height: 160rpx;
  background: $bg-page;
  border-radius: $radius-sm;
  padding: 16rpx;
  font-size: 26rpx;
  box-sizing: border-box;
}

.footer {
  margin-top: 24rpx;
}

.submit {
  background: $brand-color-deep;
  color: #fff;
  border-radius: 44rpx;
  font-size: 30rpx;
}

.empty {
  padding: 80rpx 0;
  text-align: center;
  color: $text-secondary;
  font-size: 28rpx;
}
</style>
