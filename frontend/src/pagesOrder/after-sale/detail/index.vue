<script setup lang="ts">
import { computed, ref } from 'vue'
import { onLoad } from '@dcloudio/uni-app'
import { getAfterSaleDetail, type AfterSale } from '@/api/afterSale'

const afterSale = ref<AfterSale | null>(null)

const imageList = computed(() =>
  (afterSale.value?.images || '').split(',').map((s) => s.trim()).filter(Boolean)
)

function preview(index: number) {
  uni.previewImage({ urls: imageList.value, current: imageList.value[index] })
}

const statusText: Record<string, string> = {
  pending: '待商家审核',
  approved: '商家已通过，待寄回商品',
  rejected: '商家已拒绝',
  returned: '商家已收到商品',
  refunded: '已完成退款',
  exchanged: '换货已发出'
}

const typeText: Record<string, string> = {
  refund_only: '仅退款',
  return_refund: '退货退款',
  exchange: '换货'
}

function copyTracking() {
  const no = afterSale.value?.exchangeTrackingNo
  if (no) uni.setClipboardData({ data: no })
}

const reasonText: Record<string, string> = {
  quality: '商品质量问题',
  wrong_item: '发错货 / 少件',
  not_as_described: '商品与描述不符',
  no_reason: '不想要了'
}

const steps = computed(() => {
  const current = afterSale.value?.status
  if (current === 'rejected') {
    return [
      { label: '提交申请', active: true },
      { label: '商家拒绝', active: true }
    ]
  }
  const exchange = afterSale.value?.type === 'exchange'
  const order = ['pending', 'approved']
  if (afterSale.value?.type !== 'refund_only') order.push('returned')
  order.push(exchange ? 'exchanged' : 'refunded')
  const currentIndex = order.indexOf(current || '')
  return order.map((key, index) => ({
    label: (statusText[key] || key).replace('商家已通过，待寄回商品', '商家同意'),
    active: currentIndex >= index
  }))
})

onLoad(async (query) => {
  const id = (query?.id as string) || ''
  if (!id) return
  afterSale.value = await getAfterSaleDetail(id).catch(() => null)
})
</script>

<template>
  <view class="page" v-if="afterSale">
    <view class="card status">
      <text class="status__text">{{ statusText[afterSale.status] || afterSale.status }}</text>
      <text class="status__no">售后单号 {{ afterSale.afterSaleNo }}</text>
    </view>

    <view class="card steps">
      <view v-for="(step, index) in steps" :key="index" class="step">
        <view class="step__dot" :class="{ 'step__dot--on': step.active }" />
        <text class="step__label" :class="{ 'step__label--on': step.active }">{{ step.label }}</text>
      </view>
    </view>

    <view class="card info">
      <view class="row"><text>售后类型</text><text>{{ typeText[afterSale.type] }}</text></view>
      <view class="row" v-if="afterSale.itemName">
        <text>售后商品</text>
        <text>{{ afterSale.itemName }}<text v-if="afterSale.itemSpec">（{{ afterSale.itemSpec }}）</text> × {{ afterSale.itemQuantity }}</text>
      </view>
      <view class="row" v-if="afterSale.type !== 'exchange'"><text>退款金额</text><text class="amount">¥{{ (afterSale.amount / 100).toFixed(2) }}</text></view>
      <view class="row" v-else><text>换货商品</text><text>不退款，补发同款</text></view>
      <view class="row" v-if="afterSale.exchangeTrackingNo">
        <text>换货物流</text>
        <view class="meta__value">
          <text>{{ afterSale.exchangeCompany }} {{ afterSale.exchangeTrackingNo }}</text>
          <text class="meta__copy" @tap="copyTracking">复制</text>
        </view>
      </view>
      <view class="row"><text>关联订单</text><text>{{ afterSale.orderNo }}</text></view>
      <view class="row"><text>申请原因</text><text>{{ reasonText[afterSale.reason] || afterSale.reason }}</text></view>
      <view class="row" v-if="afterSale.description"><text>问题描述</text><text>{{ afterSale.description }}</text></view>
      <view v-if="imageList.length" class="row row--block">
        <text>凭证图</text>
        <view class="images">
          <image v-for="(img, index) in imageList" :key="img" class="images__img" :src="img"
                 mode="aspectFill" @tap="preview(index)" />
        </view>
      </view>
      <view class="row"><text>申请时间</text><text>{{ afterSale.createTime }}</text></view>
      <view class="row" v-if="afterSale.auditRemark"><text>商家备注</text><text>{{ afterSale.auditRemark }}</text></view>
      <view class="row" v-if="afterSale.refundTime"><text>退款时间</text><text>{{ afterSale.refundTime }}</text></view>
    </view>

    <view class="tip">退款由商家在支付渠道操作，到账时间以微信支付通知为准。</view>
  </view>
</template>

<style scoped lang="scss">
.status {
  margin: 16rpx $page-padding;
  background: $brand-color-weak;
  padding: 32rpx 28rpx;
  display: flex;
  flex-direction: column;
  gap: 12rpx;
}

.status__text {
  font-size: 34rpx;
  font-weight: 700;
}

.status__no {
  font-size: 24rpx;
  color: $text-placeholder;
}

.steps {
  margin: 16rpx $page-padding;
  display: flex;
  flex-wrap: wrap;
  gap: 24rpx;
}

.step {
  display: flex;
  align-items: center;
  gap: 10rpx;
}

.step__dot {
  width: 16rpx;
  height: 16rpx;
  border-radius: 50%;
  background: $border-strong;
}

.step__dot--on {
  background: $brand-color;
}

.step__label {
  font-size: 24rpx;
  color: $text-placeholder;
}

.step__label--on {
  color: $text-primary;
}

.info {
  margin: 16rpx $page-padding;
}

.row {
  display: flex;
  justify-content: space-between;
  gap: 24rpx;
  padding: 16rpx 0;
  border-bottom: 1rpx solid $border-color;
  font-size: 26rpx;
}

.row:last-child {
  border-bottom: none;
}

.amount {
  color: $brand-color-deep;
  font-weight: 600;
}

.row--block {
  flex-direction: column;
  align-items: flex-start;
  gap: 12rpx;
}

.images {
  display: flex;
  flex-wrap: wrap;
  gap: 12rpx;
}

.images__img {
  width: 150rpx;
  height: 150rpx;
  border-radius: $radius-sm;
  background: $bg-image;
}

.meta__value {
  display: flex;
  align-items: center;
  gap: 12rpx;
}

.meta__copy {
  font-size: 22rpx;
  color: $brand-color-deep;
}

.tip {
  padding: 8rpx $page-padding;
  font-size: 22rpx;
  color: $text-placeholder;
}
</style>
