<script setup lang="ts">
import { computed, ref } from 'vue'
import { onLoad } from '@dcloudio/uni-app'
import PriceTag from '@/components/PriceTag.vue'
import { cancelOrder, confirmReceipt, getOrderDetail } from '@/api/order'
import { payOrder, queryPayResult } from '@/api/pay'
import { useCartStore } from '@/stores/cart'
import type { Order } from '@/api/types'

const order = ref<Order | null>(null)
const cart = useCartStore()

// 状态文案与订单列表页保持一致，closed/completed 不能都显示成“进行中”
const statusText: Record<string, string> = {
  unpaid: '等待付款',
  paid: '待发货',
  shipped: '待收货',
  completed: '已完成',
  closed: '已关闭'
}

onLoad(async (query) => {
  const id = (query?.id as string) || ''
  if (!id) return
  order.value = await getOrderDetail(id).catch(() => null)
})

async function payAgain() {
  if (!order.value) return
  try {
    await payOrder({ orderId: order.value.id, amount: order.value.payAmount })
    uni.showLoading({ title: '确认支付结果', mask: true })
    const paidStatus = await queryPayResult(order.value.id)
    uni.hideLoading()
    if (paidStatus === 'paid') {
      uni.showToast({ title: '支付成功', icon: 'success' })
    } else if (paidStatus === 'closed') {
      uni.showToast({ title: '订单已关闭', icon: 'none' })
    } else {
      uni.showToast({ title: '支付结果确认中', icon: 'none' })
    }
    order.value = await getOrderDetail(order.value.id)
  } catch (err) {
    const message = err instanceof Error ? err.message : '支付失败'
    if (message !== 'WECHAT_AUTH_REDIRECT') uni.showToast({ title: message, icon: 'none' })
  }
}

async function cancel() {
  if (!order.value) return
  const ok = await new Promise<boolean>((resolve) => {
    uni.showModal({
      title: '取消订单',
      content: '确定取消这笔订单吗？',
      success: (r) => resolve(r.confirm),
      fail: () => resolve(false)
    })
  })
  if (!ok) return
  try {
    await cancelOrder(order.value.id)
    order.value = await getOrderDetail(order.value.id)
  } catch (err) {
    uni.showToast({ title: err instanceof Error ? err.message : '取消失败', icon: 'none' })
  }
}

function goReview() {
  if (!order.value) return
  uni.navigateTo({ url: `/pagesOrder/review/index?orderId=${order.value.id}` })
}

function goAfterSale() {  if (!order.value) return
  uni.navigateTo({ url: `/pagesOrder/after-sale/index?orderId=${order.value.id}` })
}

async function onConfirmReceipt() {
  if (!order.value) return
  const ok = await new Promise<boolean>((resolve) => {
    uni.showModal({
      title: '确认收货',
      content: '确认已收到商品吗？确认后订单完成。',
      success: (r) => resolve(r.confirm),
      fail: () => resolve(false)
    })
  })
  if (!ok) return
  try {
    await confirmReceipt(order.value.id)
    uni.showToast({ title: '已确认收货', icon: 'success' })
    order.value = await getOrderDetail(order.value.id)
  } catch (err) {
    uni.showToast({ title: err instanceof Error ? err.message : '操作失败', icon: 'none' })
  }
}

const canAfterSale = computed(() => ['paid', 'shipped', 'completed'].includes(order.value?.status || ''))

async function buyAgain() {
  if (!order.value) return
  try {
    for (const item of order.value.items) {
      await cart.add({ goodsId: item.goodsId, skuId: item.skuId, quantity: item.quantity })
    }
    uni.switchTab({ url: '/pages/cart/index' })
  } catch (err) {
    uni.showToast({ title: err instanceof Error ? err.message : '加入购物车失败', icon: 'none' })
  }
}

function copyTracking() {
  if (!order.value?.trackingNo) return
  uni.setClipboardData({ data: order.value.trackingNo })
}
</script>

<template>
  <view class="page" v-if="order">
    <view class="card status">
      <text class="status__text">{{ statusText[order.status] || order.status }}</text>
    </view>

    <view class="card address" v-if="order.address">
      <text class="address__line">{{ order.address.name }}　{{ order.address.phone }}</text>
      <text class="address__line address__line--sub">
        {{ order.address.province }}{{ order.address.city }}{{ order.address.district }}{{ order.address.detail }}
      </text>
    </view>

    <view class="card logistics" v-if="order.trackingNo">
      <view class="meta__row"><text>物流公司</text><text>{{ order.company }}</text></view>
      <view class="meta__row">
        <text>物流单号</text>
        <view class="meta__value">
          <text class="meta__no" selectable @tap="copyTracking">{{ order.trackingNo }}</text>
          <text class="meta__copy" @tap="copyTracking">复制</text>
        </view>
      </view>
      <view class="meta__row" v-if="order.shipTime"><text>发货时间</text><text>{{ order.shipTime }}</text></view>
      <view class="meta__row" v-if="order.shipRemark"><text>发货备注</text><text>{{ order.shipRemark }}</text></view>
    </view>

    <view class="card goods">
      <view v-for="item in order.items" :key="item.goodsId" class="goods__item">
        <image class="goods__cover" :src="item.cover" mode="aspectFill" />
        <view class="goods__info">
          <text class="goods__name ellipsis-2">{{ item.name }}</text>
          <view class="goods__bottom">
            <PriceTag :value="item.price" :size="28" />
            <text class="goods__qty">x{{ item.quantity }}</text>
          </view>
        </view>
      </view>
    </view>

    <view class="card meta">
      <view class="meta__row"><text>订单号</text><text>{{ order.orderNo }}</text></view>
      <view class="meta__row"><text>下单时间</text><text>{{ order.createdAt }}</text></view>
      <view class="meta__row" v-if="order.payTime"><text>支付时间</text><text>{{ order.payTime }}</text></view>
      <view class="meta__row"><text>商品总额</text><PriceTag :value="order.totalAmount" :size="28" /></view>
      <view class="meta__row" v-if="order.discountAmount"><text>优惠金额</text><text>-¥{{ (order.discountAmount / 100).toFixed(2) }}</text></view>
      <view class="meta__row"><text>运费</text><text>{{ order.freightAmount ? `¥${(order.freightAmount / 100).toFixed(2)}` : '免运费' }}</text></view>
      <view class="meta__row" v-if="order.pointsUsed"><text>其中积分抵扣</text><text>{{ order.pointsUsed }} 积分 · -¥{{ ((order.pointsDiscount ?? 0) / 100).toFixed(2) }}</text></view>
      <view class="meta__row"><text>实付金额</text><PriceTag :value="order.payAmount" :size="28" /></view>
    </view>

    <view class="actions safe-bottom">
      <template v-if="order.status === 'unpaid'">
        <view class="actions__btn" @tap="cancel">取消订单</view>
        <view class="actions__btn actions__btn--primary" @tap="payAgain">立即付款</view>
      </template>
      <template v-else>
        <view v-if="canAfterSale" class="actions__btn" @tap="goAfterSale">申请售后</view>
        <view v-if="order.status === 'completed'" class="actions__btn" @tap="goReview">评价商品</view>
        <view v-if="order.status === 'shipped'" class="actions__btn actions__btn--primary" @tap="onConfirmReceipt">确认收货</view>
        <view v-if="order.status === 'completed' || order.status === 'closed'" class="actions__btn" @tap="buyAgain">再次购买</view>
      </template>
    </view>
  </view>
</template>

<style scoped lang="scss">
.status {
  margin: 16rpx $page-padding;
  background: $brand-color-weak;
  padding: 32rpx 28rpx;
}

.status__text {
  font-size: 34rpx;
  font-weight: 700;
  color: $brand-color-deep;
}

.address {
  margin: 0 $page-padding 16rpx;
  display: flex;
  flex-direction: column;
  gap: 8rpx;
}

.address__line {
  font-size: 28rpx;
}

.address__line--sub {
  font-size: 24rpx;
  color: $text-secondary;
}

.goods {
  margin: 0 $page-padding 16rpx;
  display: flex;
  flex-direction: column;
  gap: 20rpx;
}

.goods__item {
  display: flex;
  gap: 16rpx;
}

.goods__cover {
  width: 140rpx;
  height: 140rpx;
  border-radius: $radius-sm;
  background: $bg-image;
}

.goods__info {
  flex: 1;
  display: flex;
  flex-direction: column;
  justify-content: space-between;
}

.goods__name {
  font-size: 26rpx;
  line-height: 38rpx;
}

.goods__bottom {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
}

.goods__qty {
  font-size: 24rpx;
  color: $text-secondary;
}

.meta {
  margin: 0 $page-padding 160rpx;
  display: flex;
  flex-direction: column;
  gap: 14rpx;
}

.meta__row {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 24rpx;
  font-size: 26rpx;
  color: $text-secondary;
}

/* 标签不换行、值占满剩余宽度并右对齐；值过长（备注、物流名）时整体换行，不把标签顶出屏幕 */
.meta__row > text:first-child { flex-shrink: 0; }
.meta__row > text:last-child {
  flex: 1;
  min-width: 0;
  text-align: right;
  word-break: break-all;
}

.meta__value {
  flex: 1;
  min-width: 0;
  display: flex;
  align-items: center;
  justify-content: flex-end;
  gap: 16rpx;
}

.meta__no {
  color: $text-primary;
  word-break: break-all;
}

/* 复制：独立点按区，不再和单号拼成一段文字（长单号会把它挤到看不见） */
.meta__copy {
  flex-shrink: 0;
  padding: 4rpx 16rpx;
  border: 1rpx solid $brand-color-border;
  border-radius: $radius-pill;
  font-size: 24rpx;
  color: $brand-color-deep;
}

.actions {
  position: fixed;
  left: 0;
  right: 0;
  bottom: 0;
  height: 110rpx;
  background: $bg-card;
  border-top: 1rpx solid $border-color;
  display: flex;
  align-items: center;
  justify-content: flex-end;
  gap: 16rpx;
  padding: 0 $page-padding;
}

.actions__btn {
  padding: 0 36rpx;
  height: 72rpx;
  line-height: 72rpx;
  border-radius: 36rpx;
  font-size: 26rpx;
  border: 1rpx solid $border-color;
}

.actions__btn--primary {
  background: $brand-color-deep;
  color: $text-inverse;
  border-color: $brand-color;
}
</style>
