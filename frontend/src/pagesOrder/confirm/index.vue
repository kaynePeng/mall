<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { onLoad, onUnload } from '@dcloudio/uni-app'
import PriceTag from '@/components/PriceTag.vue'
import { useCartStore } from '@/stores/cart'
import { useUserStore } from '@/stores/user'
import { createOrder, getFreightRule, previewOrder } from '@/api/order'
import type { OrderPreview } from '@/api/order'
import { payOrder, queryPayResult } from '@/api/pay'
import { getAddressList, getCouponList, getUserAssets } from '@/api/user'
import { getGoodsDetail } from '@/api/goods'
import { getSubscribeTemplates } from '@/api/subscribe'
import { platform } from '@/platform'
import { TEXT_PRIMARY } from '@/constants/theme'
import { fenToYuan } from '@/utils/format'
import type { Address, CartItem, Coupon, Order, UserAssets } from '@/api/types'

const cart = useCartStore()
const user = useUserStore()

const items = ref<CartItem[]>([])
const address = ref<Address | null>(null)
const remark = ref('')
const submitting = ref(false)
const coupons = ref<Coupon[]>([])
const selectedCouponId = ref('')
const couponVisible = ref(false)
const assets = ref<UserAssets>({
  points: 0, couponCount: 0, memberLevel: 1, memberLevelName: '普通会员', growthValue: 0,
  nextLevelName: '银卡会员', nextLevelGrowth: 500, growthProgress: 0, pointsRate: 1
})
const usePoints = ref(false)
const seckillId = ref('')
/** 运费规则来自后端配置，这里的运费只用于展示，实收由下单接口重算 */
const freightRule = ref({ fee: 0, freeThreshold: 0 })
/** 订阅消息模板 ID，提前取好，才能在点击「提交订单」时同步发起授权 */
const subscribeTmplIds = ref<string[]>([])

const totalAmount = computed(() =>
  items.value.reduce((sum, item) => sum + item.price * item.quantity, 0)
)

const usableCoupons = computed(() =>
  coupons.value.filter((c) => c.status === 'valid' && c.threshold <= totalAmount.value)
)
const unusableCoupons = computed(() =>
  coupons.value.filter((c) => c.status === 'valid' && c.threshold > totalAmount.value)
)
const selectedCoupon = computed(
  () => usableCoupons.value.find((c) => c.id === selectedCouponId.value) ?? null
)
const discountAmount = computed(() =>
  Math.min(totalAmount.value, selectedCoupon.value?.discount ?? 0)
)
const afterCoupon = computed(() => Math.max(0, totalAmount.value - discountAmount.value))
const maxPointsDiscount = computed(() =>
  Math.min(assets.value.points, Math.floor(afterCoupon.value * 0.5))
)
const pointsDiscount = computed(() => (usePoints.value ? maxPointsDiscount.value : 0))
const freight = computed(() =>
  totalAmount.value >= freightRule.value.freeThreshold ? 0 : freightRule.value.fee
)
/** 会员折扣 / 免邮 / 应付以服务端预览为准，未拿到时退回本地估算只作占位 */
const preview = ref<OrderPreview | null>(null)
let previewTimer: ReturnType<typeof setTimeout> | null = null

const memberDiscount = computed(() => preview.value?.memberDiscount ?? 0)
const couponDiscount = computed(() => preview.value?.couponDiscount ?? discountAmount.value)
const couponPointsDiscount = computed(() => preview.value?.pointsDiscount ?? pointsDiscount.value)
const freightAmount = computed(() => preview.value?.freight ?? freight.value)
const payAmount = computed(
  () => preview.value?.payAmount ?? Math.max(0, afterCoupon.value - pointsDiscount.value) + freight.value
)

const previewPayload = computed(() => ({
  items: items.value.map((i) => ({ goodsId: i.goodsId, skuId: i.skuId, quantity: i.quantity })),
  couponId: selectedCouponId.value || undefined,
  seckillId: seckillId.value || undefined,
  usePoints: usePoints.value
}))

function schedulePreview() {
  if (previewTimer) clearTimeout(previewTimer)
  // 连点券 / 积分开关时只发最后一次，避免请求互相覆盖
  previewTimer = setTimeout(loadPreview, 200)
}

async function loadPreview() {
  if (!user.isLogin || !items.value.length) return
  const payload = previewPayload.value
  try {
    const result = await previewOrder(payload)
    // 期间用户可能又改了选项，丢弃过期响应
    if (JSON.stringify(payload) === JSON.stringify(previewPayload.value)) {
      preview.value = result
    }
  } catch {
    preview.value = null
  }
}

watch([items, selectedCouponId, usePoints], schedulePreview)

function couponReason(coupon: Coupon) {
  return `满 ${fenToYuan(coupon.threshold)} 元可用`
}

function autoSelectCoupon() {
  const best = usableCoupons.value.reduce<Coupon | null>(
    (max, c) => (!max || c.discount > max.discount ? c : max),
    null
  )
  selectedCouponId.value = best?.id ?? ''
}

function chooseCoupon(coupon: Coupon) {
  if (coupon.threshold > totalAmount.value) {
    uni.showToast({ title: couponReason(coupon), icon: 'none' })
    return
  }
  selectedCouponId.value = coupon.id
  couponVisible.value = false
}

function clearCoupon() {
  selectedCouponId.value = ''
  couponVisible.value = false
}

function onPointsToggle(event: Event) {
  usePoints.value = Boolean((event as unknown as { detail?: { value?: boolean } }).detail?.value)
}

onLoad(async (options) => {
  seckillId.value = String(options?.seckillId ?? '')
  freightRule.value = await getFreightRule().catch(() => ({ fee: 0, freeThreshold: 0 }))
  // 模板 ID 提前拉，授权弹窗必须由点击直接触发，不能等网络
  if (user.isLogin) {
    subscribeTmplIds.value = await getSubscribeTemplates().catch(() => [])
  }
  if (user.isLogin) {
    await cart.load().catch(() => void 0)
  }
  if (seckillId.value) {
    const goods = await getGoodsDetail(String(options?.goodsId ?? ''))
    const skuId = String(options?.skuId ?? '')
    const sku = goods.skus.find((s) => s.id === skuId)
    const seckillPrice = Number(options?.price ?? 0)
    const seckillQty = Math.max(1, Number(options?.quantity ?? 1))
    items.value = [
      {
        id: `seckill-${seckillId.value}`,
        goodsId: goods.id,
        skuId: sku?.id,
        name: goods.name,
        cover: goods.cover,
        spec: sku?.spec,
        price: seckillPrice,
        quantity: seckillQty,
        checked: true
      }
    ]
  } else {
    items.value = cart.checkedItems
  }
  // 地址页选择后通过全局事件回传
  uni.$on('address:selected', onAddressSelected)
  if (user.isLogin) {
    const list = await getAddressList().catch(() => [] as Address[])
    address.value = list.find((a) => a.isDefault) ?? list[0] ?? null
    coupons.value = (await getCouponList('valid').catch(() => [] as Coupon[])).filter(
      (c) => c.status === 'valid'
    )
    assets.value = await getUserAssets().catch(() => ({
      points: 0, couponCount: 0, memberLevel: 1, memberLevelName: '普通会员', growthValue: 0,
      nextLevelName: '银卡会员', nextLevelGrowth: 500, growthProgress: 0, pointsRate: 1
    }))
    autoSelectCoupon()
  }
})

onUnload(() => {
  uni.$off('address:selected', onAddressSelected)
  if (previewTimer) clearTimeout(previewTimer)
})

function onAddressSelected(selected: Address) {
  address.value = selected
}

function chooseAddress() {
  uni.navigateTo({ url: '/pagesUser/address/index?select=1' })
}

function goCoupon() {
  couponVisible.value = true
}

async function submit() {
  if (!user.isLogin) {
    uni.navigateTo({ url: '/pagesUser/login/index' })
    return
  }
  if (!address.value) {
    uni.showToast({ title: '请选择收货地址', icon: 'none' })
    return
  }
  if (!items.value.length) {
    uni.showToast({ title: '没有可结算的商品', icon: 'none' })
    return
  }

  submitting.value = true
  // 订阅授权必须在点击事件内同步发起，先弹授权再下单；用户拒绝也不影响下单
  platform.requestSubscribe(subscribeTmplIds.value).catch(() => void 0)
  let order: Order
  try {
    order = await createOrder({
      items: items.value.map((i) => ({ goodsId: i.goodsId, skuId: i.skuId, quantity: i.quantity })),
      addressId: address.value.id,
      couponId: selectedCouponId.value || undefined,
      seckillId: seckillId.value || undefined,
      usePoints: usePoints.value,
      remark: remark.value || undefined
    })
  } catch (err) {
    const message = err instanceof Error ? err.message : '下单失败'
    if (message !== 'WECHAT_AUTH_REDIRECT') {
      uni.showToast({ title: message, icon: 'none' })
    }
    return
  } finally {
    submitting.value = false
  }

  // 订单落库时后端已删掉服务端购物车行，这里同步摘掉本地这份，否则结算完购物车还在
  if (!seckillId.value) {
    cart.dropSettled(items.value.map((i) => ({ goodsId: i.goodsId, skuId: i.skuId })))
  }

  // 订单已落库，支付失败也要进详情页，否则用户会重复点击再下一单
  try {
    await payOrder({ orderId: order.id, amount: order.payAmount })
    uni.showLoading({ title: '确认支付结果', mask: true })
    const paidStatus = await queryPayResult(order.id)
    uni.hideLoading()
    if (paidStatus === 'paid') {
      uni.showToast({ title: '支付成功', icon: 'success' })
    } else if (paidStatus === 'closed') {
      uni.showToast({ title: '订单已关闭', icon: 'none' })
    } else {
      uni.showToast({ title: '支付结果确认中，请稍后查看订单', icon: 'none' })
    }
  } catch (err) {
    const message = err instanceof Error ? err.message : '支付未完成'
    if (message !== 'WECHAT_AUTH_REDIRECT') {
      uni.showToast({ title: message, icon: 'none' })
    }
  }
  setTimeout(() => {
    uni.redirectTo({ url: `/pagesOrder/detail/index?id=${order.id}` })
  }, 800)
}
</script>

<template>
  <view class="page">
    <view class="card address" @tap="chooseAddress">
      <view v-if="address" class="address__info">
        <view class="address__row">
          <text class="address__name">{{ address.name }}</text>
          <text class="address__phone">{{ address.phone }}</text>
        </view>
        <text class="address__detail">
          {{ address.province }}{{ address.city }}{{ address.district }}{{ address.detail }}
        </text>
      </view>
      <text v-else class="address__empty">+ 选择收货地址</text>
      <text class="address__arrow">›</text>
    </view>

    <view class="card goods">
      <view v-for="item in items" :key="item.id" class="goods__item">
        <image class="goods__cover" :src="item.cover" mode="aspectFill" />
        <view class="goods__info">
          <text class="goods__name ellipsis-2">{{ item.name }}</text>
          <text v-if="item.spec" class="goods__spec">{{ item.spec }}</text>
          <view class="goods__bottom">
            <PriceTag :value="item.price" :size="28" />
            <text class="goods__qty">x{{ item.quantity }}</text>
          </view>
        </view>
      </view>
    </view>

    <view class="card rows">
      <view class="row">
        <text class="row__label">配送方式</text>
        <text class="row__value">普通快递</text>
      </view>
      <view class="row" @tap="goCoupon">
        <text class="row__label">优惠券</text>
        <text class="row__value" :class="{ 'row__value--brand': !!selectedCoupon }">
          {{ selectedCoupon ? `-${fenToYuan(selectedCoupon.discount)} 元` : usableCoupons.length ? `${usableCoupons.length} 张可用` : '暂无可用' }}
        </text>
        <text class="row__arrow">›</text>
      </view>
      <view class="row">
        <text class="row__label">积分抵扣</text>
        <view class="row__points">
          <text class="row__points-text">
            {{ assets.points > 0 ? `可用 ${assets.points} 积分，本单最多抵 ¥${fenToYuan(maxPointsDiscount)}` : '暂无积分' }}
          </text>
          <switch
            v-if="assets.points > 0"
            :checked="usePoints"
            color="#FF327E"
            @change="onPointsToggle"
          />
        </view>
      </view>
      <view class="row">
        <text class="row__label">支付方式</text>
        <text class="row__value">微信支付</text>
      </view>
      <view class="row">
        <text class="row__label">订单备注</text>
        <input v-model="remark" class="row__input" placeholder="选填，给商家留言（45 字以内）" maxlength="45" />
      </view>
    </view>

    <view class="card summary">
      <view class="summary__title">金额明细</view>
      <view class="summary__row">
        <text>商品金额</text>
        <PriceTag :value="totalAmount" :size="26" :color="TEXT_PRIMARY" />
      </view>
      <view v-if="couponDiscount > 0" class="summary__row">
        <text>优惠券</text>
        <text class="summary__discount">-¥{{ fenToYuan(couponDiscount) }}</text>
      </view>
      <view v-if="memberDiscount > 0" class="summary__row">
        <text>{{ assets.memberLevelName }}折扣</text>
        <text class="summary__discount">-¥{{ fenToYuan(memberDiscount) }}</text>
      </view>
      <view v-if="couponPointsDiscount > 0" class="summary__row">
        <text>积分抵扣</text>
        <text class="summary__discount">-¥{{ fenToYuan(couponPointsDiscount) }}</text>
      </view>
      <view class="summary__row">
        <text>运费{{ freightAmount > 0 && freightRule.freeThreshold > 0 ? `（满 ${fenToYuan(freightRule.freeThreshold)} 元包邮）` : '' }}</text>
        <text>{{ freightAmount > 0 ? `¥${fenToYuan(freightAmount)}` : '免运费' }}</text>
      </view>
      <view class="summary__row summary__row--total">
        <text>应付金额</text>
        <PriceTag :value="payAmount" :size="34" />
      </view>
    </view>

    <view class="footer safe-bottom">
      <view class="footer__total">
        <text class="footer__label">应付</text>
        <PriceTag :value="payAmount" :size="38" />
      </view>
      <view class="footer__btn" :class="{ 'footer__btn--disabled': submitting }" @tap="!submitting && submit()">
        {{ submitting ? '提交中...' : '提交订单' }}
      </view>
    </view>

    <view v-if="couponVisible" class="mask" @tap="couponVisible = false">
      <view class="sheet safe-bottom" @tap.stop>
        <view class="sheet__head">
          <text class="sheet__title">选择优惠券</text>
          <text class="sheet__close" @tap="couponVisible = false">✕</text>
        </view>
        <scroll-view scroll-y class="sheet__body">
          <view v-if="usableCoupons.length" class="sheet__section">可用优惠券</view>
          <view
            v-for="coupon in usableCoupons"
            :key="coupon.id"
            class="coupon"
            :class="{ 'coupon--active': selectedCouponId === coupon.id }"
            @tap="chooseCoupon(coupon)"
          >
            <view class="coupon__amount">
              <text class="coupon__unit">¥</text>
              <text class="coupon__value">{{ fenToYuan(coupon.discount) }}</text>
            </view>
            <view class="coupon__info">
              <text class="coupon__title">{{ coupon.title }}</text>
              <text class="coupon__rule">{{ couponReason(coupon) }}</text>
              <text class="coupon__date">{{ coupon.startAt.slice(0, 10) }} 至 {{ coupon.endAt.slice(0, 10) }}</text>
            </view>
            <view class="radio" :class="{ 'radio--on': selectedCouponId === coupon.id }">
              <text v-if="selectedCouponId === coupon.id" class="radio__tick">✓</text>
            </view>
          </view>

          <view v-if="unusableCoupons.length" class="sheet__section">不可用优惠券</view>
          <view v-for="coupon in unusableCoupons" :key="coupon.id" class="coupon coupon--disabled">
            <view class="coupon__amount">
              <text class="coupon__unit">¥</text>
              <text class="coupon__value">{{ fenToYuan(coupon.discount) }}</text>
            </view>
            <view class="coupon__info">
              <text class="coupon__title">{{ coupon.title }}</text>
              <text class="coupon__rule">{{ couponReason(coupon) }}</text>
            </view>
          </view>

          <view v-if="!coupons.length" class="sheet__empty">暂无优惠券</view>
        </scroll-view>
        <view class="sheet__footer" @tap="clearCoupon">不使用优惠券</view>
      </view>
    </view>
  </view>
</template>

<style scoped lang="scss">
.address {
  margin: 16rpx $page-padding;
  display: flex;
  align-items: center;
  gap: 16rpx;
}

.address__info {
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: 10rpx;
}

.address__row {
  display: flex;
  gap: 16rpx;
  align-items: center;
}

.address__name {
  font-size: 30rpx;
  font-weight: 600;
}

.address__phone {
  font-size: 26rpx;
  color: $text-secondary;
}

.address__detail {
  font-size: 24rpx;
  color: $text-secondary;
  line-height: 36rpx;
}

.address__empty {
  flex: 1;
  font-size: 28rpx;
  color: $text-secondary;
}

.address__arrow {
  color: $text-placeholder;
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
  gap: 6rpx;
}

.goods__name {
  font-size: 26rpx;
  line-height: 38rpx;
}

.goods__spec {
  font-size: 22rpx;
  color: $text-placeholder;
}

.goods__bottom {
  margin-top: auto;
  display: flex;
  align-items: baseline;
  justify-content: space-between;
}

.goods__qty {
  font-size: 24rpx;
  color: $text-secondary;
}

.rows {
  margin: 0 $page-padding 16rpx;
  padding: 0 24rpx;
}

.row {
  display: flex;
  align-items: center;
  gap: 20rpx;
  min-height: 88rpx;
  border-bottom: 1rpx solid $border-color;
}

.row:last-child {
  border-bottom: none;
}

.row__label {
  width: 130rpx;
  font-size: 24rpx;
  color: $text-placeholder;
}

.row__value {
  flex: 1;
  font-size: 26rpx;
  color: $text-primary;
  text-align: right;
}

.row__value--brand {
  color: $brand-color-deep;
}

.row__arrow {
  font-size: 24rpx;
  color: $text-placeholder;
}

.row__input {
  flex: 1;
  font-size: 24rpx;
  text-align: right;
}

.row__points {
  flex: 1;
  display: flex;
  align-items: center;
  justify-content: flex-end;
  gap: 12rpx;
}

.row__points-text {
  font-size: 24rpx;
  color: $text-secondary;
}

.summary {
  margin: 0 $page-padding 16rpx;
  display: flex;
  flex-direction: column;
  gap: 16rpx;
}

.page {
  padding-bottom: calc(140rpx + constant(safe-area-inset-bottom));
  padding-bottom: calc(140rpx + env(safe-area-inset-bottom));
}

.summary__title {
  font-size: 28rpx;
  font-weight: 700;
}

.summary__row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  font-size: 26rpx;
  color: $text-secondary;
}

.summary__row--total {
  margin-top: 6rpx;
  padding-top: 16rpx;
  border-top: 1rpx solid $border-color;
  color: $text-primary;
  font-weight: 600;
}

.footer {
  position: fixed;
  left: 0;
  right: 0;
  bottom: 0;
  height: 110rpx;
  background: $bg-card;
  display: flex;
  align-items: center;
  padding: 0 $page-padding;
  gap: 16rpx;
  border-top: 1rpx solid $border-color;
}

.footer__total {
  flex: 1;
  display: flex;
  align-items: baseline;
  gap: 8rpx;
}

.footer__label {
  font-size: 24rpx;
  color: $text-secondary;
}

.footer__btn {
  padding: 0 44rpx;
  height: 76rpx;
  line-height: 76rpx;
  background: $brand-color-deep;
  color: $text-inverse;
  border-radius: 38rpx;
  font-size: 28rpx;
}

.footer__btn--disabled {
  opacity: 0.6;
}

.summary__discount {
  color: $brand-color-deep;
}

.mask {
  position: fixed;
  top: 0;
  right: 0;
  bottom: 0;
  left: 0;
  background: rgba(0, 0, 0, 0.45);
  z-index: 1000;
  display: flex;
  align-items: flex-end;
}

.sheet {
  width: 100%;
  max-height: 70vh;
  background: $bg-page;
  border-radius: $radius-lg $radius-lg 0 0;
  display: flex;
  flex-direction: column;
}

.sheet__head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 28rpx $page-padding;
  background: $bg-card;
  border-radius: $radius-lg $radius-lg 0 0;
}

.sheet__title {
  font-size: 30rpx;
  font-weight: 700;
}

.sheet__close {
  font-size: 28rpx;
  color: $text-placeholder;
}

.sheet__body {
  flex: 1;
  padding: 20rpx $page-padding;
  max-height: 50vh;
}

.sheet__section {
  font-size: 24rpx;
  color: $text-secondary;
  margin: 8rpx 0 16rpx;
}

.coupon {
  display: flex;
  align-items: center;
  gap: 20rpx;
  padding: 24rpx;
  background: $bg-card;
  border-radius: $radius-md;
  margin-bottom: 16rpx;
}

.coupon--active {
  border: 2rpx solid $brand-color;
}

.coupon--disabled {
  opacity: 0.55;
}

.coupon__amount {
  width: 140rpx;
  text-align: center;
  color: $brand-color-deep;
}

.coupon__unit {
  font-size: 20rpx;
}

.coupon__value {
  font-size: 44rpx;
  font-weight: 700;
}

.coupon__info {
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: 6rpx;
}

.coupon__title {
  font-size: 26rpx;
  font-weight: 600;
}

.coupon__rule,
.coupon__date {
  font-size: 22rpx;
  color: $text-placeholder;
}

.radio {
  width: 36rpx;
  height: 36rpx;
  border-radius: 50%;
  border: 2rpx solid $border-strong;
  display: flex;
  align-items: center;
  justify-content: center;
}

.radio--on {
  background: $brand-color;
  border-color: $brand-color;
}

.radio__tick {
  font-size: 20rpx;
  color: $text-inverse;
}

.sheet__empty {
  text-align: center;
  padding: 60rpx 0;
  font-size: 24rpx;
  color: $text-placeholder;
}

.sheet__footer {
  height: 96rpx;
  line-height: 96rpx;
  text-align: center;
  font-size: 26rpx;
  color: $text-secondary;
  background: $bg-card;
  border-top: 1rpx solid $border-color;
}
</style>
