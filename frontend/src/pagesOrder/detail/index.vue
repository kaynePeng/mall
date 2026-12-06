<script setup lang="ts">
import { computed, ref } from 'vue'
import { onLoad } from '@dcloudio/uni-app'
import PriceTag from '@/components/PriceTag.vue'
import { cancelOrder, confirmReceipt, getOrderDetail, getOrderTraces } from '@/api/order'
import { payOrder, queryPayResult } from '@/api/pay'
import { platform } from '@/platform'
import { useCartStore } from '@/stores/cart'
import type { Order, OrderTrace } from '@/api/types'

const order = ref<Order | null>(null)
const cart = useCartStore()

// 轨迹是增强信息：查不到只影响这一块，不影响订单本身
const traces = ref<OrderTrace[]>([])
const traceMessage = ref('')
const showAllTraces = ref(false)
// 物流描述常带电话和地址，一屏放不下：默认露出 3 条，单条文案折两行、点一下展开
const previewNodes = 3
const expandedTraces = ref<Record<number, boolean>>({})
const visibleTraces = computed(() =>
  showAllTraces.value ? traces.value : traces.value.slice(0, previewNodes)
)

function toggleTrace(index: number) {
  expandedTraces.value = { ...expandedTraces.value, [index]: !expandedTraces.value[index] }
}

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
  await loadTraces()
})

async function loadTraces() {
  if (!order.value?.trackingNo) return
  try {
    const data = await getOrderTraces(order.value.id)
    traces.value = data.list || []
    traceMessage.value = data.message || ''
  } catch {
    traceMessage.value = '物流信息暂时查不到，可复制单号自行查询'
  }
}

function openExpress() {
  if (!order.value?.trackingNo) return
  platform.openExpress(order.value.company || '', order.value.trackingNo)
}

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
      <view class="logistics__head">
        <text class="logistics__title">物流信息</text>
        <text class="logistics__link" @tap="openExpress">去查询 ›</text>
      </view>

      <!-- 承运信息：公司 + 单号一行，单号可复制 -->
      <view class="carrier">
        <text class="carrier__name">{{ order.company }}</text>
        <text class="carrier__no" selectable>{{ order.trackingNo }}</text>
        <text class="carrier__copy" @tap="copyTracking">复制</text>
      </view>

      <view class="timeline" v-if="traces.length">
        <view class="node" v-for="(item, index) in visibleTraces" :key="`${item.traceTime}-${index}`">
          <view class="node__rail">
            <view
              class="node__dot"
              :class="[`node__dot--${item.state}`, { 'node__dot--lead': index === 0 }]"
            ></view>
            <view class="node__line" v-if="index < visibleTraces.length - 1"></view>
          </view>
          <view class="node__body">
            <view class="node__meta">
              <text
                class="node__state"
                :class="[`node__state--${item.state}`, { 'node__state--lead': index === 0 }]"
              >{{ item.stateText }}</text>
              <text class="node__time">{{ item.traceTime }}</text>
            </view>
            <text
              class="node__text"
              :class="{ 'node__text--clamp': !expandedTraces[index] }"
              @tap="toggleTrace(index)"
            >{{ item.context }}</text>
          </view>
        </view>
        <view class="timeline__more" v-if="traces.length > previewNodes" @tap="showAllTraces = !showAllTraces">
          {{ showAllTraces ? '收起物流信息' : `展开全部 ${traces.length} 条` }}
          <text class="timeline__caret">{{ showAllTraces ? '⌃' : '⌄' }}</text>
        </view>
      </view>
      <view class="logistics__empty" v-else>
        <text class="logistics__empty-text">{{ traceMessage || '物流信息更新中' }}</text>
      </view>

      <view class="logistics__foot">
        <text v-if="order.shipTime">发货时间 {{ order.shipTime }}</text>
        <text v-if="order.shipRemark" class="logistics__remark">发货备注 {{ order.shipRemark }}</text>
      </view>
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
      <view class="meta__row" v-if="order.payChannelText"><text>支付方式</text><text>{{ order.payChannelText }}</text></view>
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

/* ---- 物流信息 ---- */
/* 卡片左右外边距：.card 只给了 padding，不补 margin 会贴到屏幕边缘 */
.logistics {
  margin: 0 $page-padding 16rpx;
  padding: 28rpx;
}

.logistics__head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 20rpx;
}

.logistics__title {
  font-size: 30rpx;
  font-weight: 700;
  color: $text-primary;
}

.logistics__link {
  font-size: 24rpx;
  color: $brand-color-deep;
  padding: 8rpx 0 8rpx 24rpx;
}

/* 空态：浅底提示块，别让它看起来像报错 */
.logistics__empty {
  margin-bottom: 24rpx;
  padding: 20rpx 24rpx;
  border-left: 6rpx solid $brand-color-border;
  border-radius: $radius-sm;
  background: $bg-subtle;
}

.logistics__empty-text {
  font-size: 25rpx;
  line-height: 38rpx;
  color: $text-secondary;
}

/* 承运信息：公司 + 单号 + 复制，一行放下；单号长时省略中间不换行 */
.carrier {
  display: flex;
  align-items: center;
  gap: 12rpx;
  padding-bottom: 20rpx;
  margin-bottom: 24rpx;
  border-bottom: 1rpx solid $border-color;
}

.carrier__name {
  flex-shrink: 0;
  font-size: 26rpx;
  font-weight: 600;
  color: $text-primary;
}

.carrier__no {
  flex: 1;
  min-width: 0;
  overflow: hidden;
  white-space: nowrap;
  text-overflow: ellipsis;
  font-size: 26rpx;
  letter-spacing: 1rpx;
  color: $text-secondary;
}

.carrier__copy {
  flex-shrink: 0;
  padding: 2rpx 16rpx;
  border: 1rpx solid $brand-color-border;
  border-radius: $radius-pill;
  font-size: 22rpx;
  line-height: 34rpx;
  color: $brand-color-deep;
}

/* 时间线：左侧圆点 + 竖线，最新一条加粗着色 */
.timeline {
  display: flex;
  flex-direction: column;
}

.node {
  display: flex;
  gap: 20rpx;
}

.node__rail {
  flex-shrink: 0;
  width: 24rpx;
  display: flex;
  flex-direction: column;
  align-items: center;
}

.node__dot {
  width: 14rpx;
  height: 14rpx;
  margin-top: 12rpx;
  border-radius: 50%;
  background: $border-strong;
}

/* 最新节点：外圈 + 实心，视觉上"当前进度" */
.node__dot--lead {
  width: 20rpx;
  height: 20rpx;
  margin-top: 9rpx;
  background: $brand-color-deep;
  box-shadow: 0 0 0 6rpx $brand-color-weak;
}

.node__dot--signed {
  background: $wechat-green;
}

.node__dot--problem {
  background: $accent-hot;
}

.node__line {
  flex: 1;
  width: 2rpx;
  margin: 6rpx 0;
  background: $border-color;
}

.node__body {
  flex: 1;
  min-width: 0;
  padding-bottom: 28rpx;
}

.node__meta {
  display: flex;
  align-items: baseline;
  gap: 16rpx;
}

.node__state {
  font-size: 27rpx;
  font-weight: 600;
  color: $text-secondary;
}

.node__state--lead {
  font-size: 30rpx;
  font-weight: 700;
  color: $text-primary;
}

/* 当前节点的颜色跟状态走：签收绿、问题件红，其余用品牌色 */
.node__state--lead.node__state--signed {
  color: $wechat-green;
}

.node__state--lead.node__state--problem {
  color: $accent-hot;
}

.node__time {
  font-size: 22rpx;
  color: $text-placeholder;
}

.node__text {
  display: block;
  margin-top: 8rpx;
  font-size: 25rpx;
  line-height: 38rpx;
  color: $text-secondary;
  word-break: break-all;
}

/* 折两行，点一下展开全文 */
.node__text--clamp {
  overflow: hidden;
  display: -webkit-box;
  -webkit-box-orient: vertical;
  -webkit-line-clamp: 2;
}

.timeline__more {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8rpx;
  padding-top: 4rpx;
  font-size: 24rpx;
  color: $brand-color-deep;
}

.timeline__caret {
  font-size: 22rpx;
}

/* 发货时间/备注：弱化的脚注，不抢时间线 */
.logistics__foot {
  display: flex;
  flex-direction: column;
  gap: 6rpx;
  margin-top: 24rpx;
  padding-top: 20rpx;
  border-top: 1rpx solid $border-color;
  font-size: 23rpx;
  line-height: 34rpx;
  color: $text-placeholder;
}

.logistics__remark {
  word-break: break-all;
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
