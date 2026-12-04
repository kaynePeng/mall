<script setup lang="ts">
import { computed, ref } from 'vue'
import { onLoad } from '@dcloudio/uni-app'
import { getOrderDetail } from '@/api/order'
import { submitReview } from '@/api/review'
import { uploadImage } from '@/api/upload'
import type { Order } from '@/api/types'

const MAX_IMAGES = 6

interface ReviewDraft {
  rating: number
  content: string
  images: string[]
  anonymous: boolean
}

const order = ref<Order | null>(null)
const drafts = ref<Record<string, ReviewDraft>>({})
const submitting = ref(false)
const uploading = ref<Record<string, boolean>>({})

onLoad(async (query) => {
  const orderId = (query?.orderId as string) || ''
  if (!orderId) return
  try {
    order.value = await getOrderDetail(orderId)
    const map: Record<string, ReviewDraft> = {}
    for (const item of order.value.items || []) {
      if (!item.reviewed) map[item.id] = { rating: 5, content: '', images: [], anonymous: false }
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

function setAnonymous(itemId: string, anonymous: boolean) {
  drafts.value[itemId].anonymous = anonymous
}

function preview(images: string[], index: number) {
  uni.previewImage({ urls: images, current: images[index] })
}

function pickImages(count: number): Promise<string[]> {
  return new Promise((resolve) => {
    uni.chooseImage({
      count,
      sizeType: ['compressed'],
      sourceType: ['album', 'camera'],
      success: (res) => {
        const paths = Array.isArray(res.tempFilePaths) ? res.tempFilePaths : [res.tempFilePaths]
        resolve(paths)
      },
      fail: () => resolve([])
    })
  })
}

async function chooseImages(itemId: string) {
  const draft = drafts.value[itemId]
  if (!draft || uploading.value[itemId]) return
  const remain = MAX_IMAGES - draft.images.length
  if (remain <= 0) return
  const paths = await pickImages(remain)
  if (!paths.length) return
  uploading.value[itemId] = true
  try {
    for (const path of paths) {
      const uploaded = await uploadImage(path)
      draft.images.push(uploaded.url)
    }
  } catch (err) {
    uni.showToast({ title: err instanceof Error ? err.message : '图片上传失败', icon: 'none' })
  } finally {
    uploading.value[itemId] = false
  }
}

function removeImage(itemId: string, index: number) {
  drafts.value[itemId].images.splice(index, 1)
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
        content: draft.content.trim(),
        images: draft.images.length ? draft.images.join(',') : undefined,
        anonymous: draft.anonymous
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

      <view class="anonymous">
        <view class="anonymous__text">
          <text class="anonymous__title">匿名评价</text>
          <text class="anonymous__hint">开启后不展示昵称与头像</text>
        </view>
        <switch :checked="drafts[item.id].anonymous" color="#FF327E"
                @change="(e: any) => setAnonymous(item.id, !!e.detail.value)" />
      </view>

      <view class="images">
        <view v-for="(img, index) in drafts[item.id].images" :key="img" class="images__item">
          <image class="images__img" :src="img" mode="aspectFill" @tap="preview(drafts[item.id].images, index)" />
          <text class="images__del" @tap.stop="removeImage(item.id, index)">×</text>
        </view>
        <view v-if="drafts[item.id].images.length < 6" class="images__add" @tap="chooseImages(item.id)">
          <text class="images__plus">{{ uploading[item.id] ? '…' : '+' }}</text>
          <text class="images__hint">凭证图</text>
        </view>
      </view>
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

.anonymous {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-top: 20rpx;
  padding: 16rpx 20rpx;
  background: $bg-page;
  border-radius: $radius-sm;
}

.anonymous__text {
  display: flex;
  flex-direction: column;
  gap: 4rpx;
}

.anonymous__title {
  font-size: 26rpx;
}

.anonymous__hint {
  font-size: 22rpx;
  color: $text-secondary;
}

.images {
  display: flex;
  flex-wrap: wrap;
  gap: 12rpx;
  margin-top: 16rpx;
}

.images__item {
  position: relative;
  width: 140rpx;
  height: 140rpx;
}

.images__img {
  width: 100%;
  height: 100%;
  border-radius: $radius-sm;
  background: $bg-image;
}

.images__del {
  position: absolute;
  right: -10rpx;
  top: -10rpx;
  width: 36rpx;
  height: 36rpx;
  line-height: 32rpx;
  text-align: center;
  border-radius: 50%;
  background: rgba(0, 0, 0, 0.55);
  color: #fff;
  font-size: 26rpx;
}

.images__add {
  width: 140rpx;
  height: 140rpx;
  border-radius: $radius-sm;
  border: 1rpx dashed $border-color;
  background: $bg-page;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 4rpx;
}

.images__plus {
  font-size: 40rpx;
  line-height: 1;
  color: $text-placeholder;
}

.images__hint {
  font-size: 20rpx;
  color: $text-placeholder;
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