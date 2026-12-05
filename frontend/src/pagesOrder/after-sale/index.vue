<script setup lang="ts">
import { computed, ref } from 'vue'
import { onLoad } from '@dcloudio/uni-app'
import { applyAfterSale } from '@/api/afterSale'
import { getOrderDetail } from '@/api/order'
import type { Order, OrderItem } from '@/api/types'

const orderId = ref('')
const order = ref<Order | null>(null)
const selectedItemId = ref('')
const type = ref<'refund_only' | 'return_refund'>('refund_only')
const reasonCode = ref('')
const description = ref('')
const submitting = ref(false)

const reasons = [
  { code: 'quality', label: '商品质量问题' },
  { code: 'wrong_item', label: '发错货 / 少件' },
  { code: 'not_as_described', label: '商品与描述不符' },
  { code: 'no_reason', label: '不想要了' }
]

const canReturn = computed(() => ['shipped', 'completed'].includes(order.value?.status || ''))

/** 本行可退金额（分）：分摊实付减去已退，老订单没有 pay_amount 时按单价×数量兜底 */
function refundableOf(item: OrderItem) {
  const linePay = item.payAmount ?? item.price * item.quantity
  return Math.max(linePay - (item.refundedAmount ?? 0), 0)
}

const selectedItem = computed(() => order.value?.items?.find((it) => it.id === selectedItemId.value) || null)
const refundAmount = computed(() => (selectedItem.value ? refundableOf(selectedItem.value) : 0))

onLoad(async (query) => {
  orderId.value = (query?.orderId as string) || ''
  if (!orderId.value) return
  order.value = await getOrderDetail(orderId.value).catch(() => null)
  if (!canReturn.value) type.value = 'refund_only'
  const first = order.value?.items?.find((it) => refundableOf(it) > 0)
  if (first) selectedItemId.value = first.id
})

async function submit() {
  if (submitting.value) return
  if (!selectedItemId.value) {
    uni.showToast({ title: '请选择售后商品', icon: 'none' })
    return
  }
  if (!reasonCode.value) {
    uni.showToast({ title: '请选择售后原因', icon: 'none' })
    return
  }
  submitting.value = true
  try {
    const created = await applyAfterSale({
      orderId: orderId.value,
      orderItemId: selectedItemId.value,
      type: type.value,
      reason: reasonCode.value,
      description: description.value.trim() || undefined
    })
    uni.showToast({ title: '申请已提交', icon: 'success' })
    setTimeout(() => {
      uni.redirectTo({ url: `/pagesOrder/after-sale/detail?id=${created.id}` })
    }, 600)
  } catch (err) {
    uni.showToast({ title: err instanceof Error ? err.message : '提交失败', icon: 'none' })
  } finally {
    submitting.value = false
  }
}
</script>

<template>
  <view class="page">
    <view class="card section" v-if="order">
      <text class="section__title">选择售后商品</text>
      <view
        v-for="item in order.items"
        :key="item.id"
        class="goods"
        :class="{ 'goods--disabled': refundableOf(item) <= 0 }"
        @tap="refundableOf(item) > 0 && (selectedItemId = item.id)"
      >
        <image v-if="item.cover" class="goods__cover" :src="item.cover" mode="aspectFill" />
        <view class="goods__info">
          <text class="goods__name ellipsis-1">{{ item.name }}</text>
          <text class="goods__sub">{{ item.spec || '' }} × {{ item.quantity }}</text>
          <text class="goods__refund">
            {{ refundableOf(item) > 0 ? `可退 ¥${(refundableOf(item) / 100).toFixed(2)}` : '已退款' }}
          </text>
        </view>
        <view class="radio" :class="{ 'radio--on': selectedItemId === item.id }" />
      </view>
      <text class="goods__order">订单号 {{ order.orderNo }}</text>
    </view>

    <view class="card section">
      <text class="section__title">售后类型</text>
      <view class="option" @tap="type = 'refund_only'">
        <view class="option__texts">
          <text class="option__text">仅退款</text>
          <text class="option__desc">不退货，退款原路退回</text>
        </view>
        <view class="radio" :class="{ 'radio--on': type === 'refund_only' }" />
      </view>
      <view v-if="canReturn" class="option" @tap="type = 'return_refund'">
        <view class="option__texts">
          <text class="option__text">退货退款</text>
          <text class="option__desc">需寄回商品，商家收货后退款</text>
        </view>
        <view class="radio" :class="{ 'radio--on': type === 'return_refund' }" />
      </view>
    </view>

    <view class="card section">
      <text class="section__title">售后原因</text>
      <view v-for="item in reasons" :key="item.code" class="option" @tap="reasonCode = item.code">
        <text class="option__text">{{ item.label }}</text>
        <view class="radio" :class="{ 'radio--on': reasonCode === item.code }" />
      </view>
    </view>

    <view class="card section">
      <text class="section__title">问题描述</text>
      <textarea class="textarea" v-model="description" placeholder="补充说明（选填）" maxlength="500" />
    </view>

    <view class="card section amount" v-if="selectedItem">
      <text class="section__title">退款金额</text>
      <text class="amount__value">¥{{ (refundAmount / 100).toFixed(2) }}</text>
      <text class="amount__hint">按该商品行实付金额计算，已分摊订单优惠</text>
    </view>

    <view class="submit" :class="{ 'submit--disabled': submitting }" @tap="submit">
      {{ submitting ? '提交中…' : '提交申请' }}
    </view>
  </view>
</template>

<style scoped lang="scss">
.section {
  margin: 16rpx $page-padding;
}

.section__title {
  font-size: 28rpx;
  font-weight: 600;
}

.goods {
  display: flex;
  gap: 20rpx;
  margin-top: 20rpx;
  align-items: center;
  justify-content: space-between;
}

.goods--disabled {
  opacity: 0.5;
}

.goods__refund {
  font-size: 22rpx;
  color: $brand-color-deep;
}

.goods__order {
  display: block;
  margin-top: 20rpx;
  font-size: 22rpx;
  color: $text-placeholder;
}

.goods__cover {
  width: 96rpx;
  height: 96rpx;
  border-radius: $radius-sm;
  flex: none;
}

.goods__info {
  display: flex;
  flex: 1;
  min-width: 0;
  flex-direction: column;
  gap: 8rpx;
}

.goods__name {
  font-size: 26rpx;
  color: $text-primary;
}

.goods__sub {
  font-size: 22rpx;
  color: $text-placeholder;
}

.option {
  min-height: 92rpx;
  display: flex;
  align-items: center;
  justify-content: space-between;
  border-bottom: 1rpx solid $border-color;
}

.option__texts {
  display: flex;
  flex-direction: column;
  gap: 6rpx;
  padding: 16rpx 0;
}

.option__text {
  font-size: 26rpx;
}

.option__desc {
  font-size: 22rpx;
  color: $text-placeholder;
}

.radio {
  width: 32rpx;
  height: 32rpx;
  border-radius: 50%;
  border: 2rpx solid $border-strong;
  flex: none;
}

.radio--on {
  background: $brand-color;
  border-color: $brand-color;
}

.textarea {
  margin-top: 16rpx;
  width: 100%;
  height: 200rpx;
  background: $bg-subtle;
  border-radius: $radius-sm;
  padding: 20rpx;
  font-size: 26rpx;
}

.amount {
  display: flex;
  flex-direction: column;
  gap: 10rpx;
}

.amount__value {
  font-size: 40rpx;
  font-weight: 700;
  color: $brand-color-deep;
}

.amount__hint {
  font-size: 22rpx;
  color: $text-placeholder;
}

.submit {
  margin: 40rpx $page-padding;
  height: 88rpx;
  line-height: 88rpx;
  text-align: center;
  background: $brand-color-deep;
  color: $text-inverse;
  border-radius: 44rpx;
  font-size: 30rpx;
}

.submit--disabled {
  opacity: 0.6;
}
</style>
