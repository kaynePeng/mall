<script setup lang="ts">
import { ref } from 'vue'
import { onShow } from '@dcloudio/uni-app'
import NavBar from '@/components/NavBar.vue'
import PriceTag from '@/components/PriceTag.vue'
import EmptyState from '@/components/EmptyState.vue'
import { useCartStore } from '@/stores/cart'
import { useUserStore } from '@/stores/user'
import { getCouponList } from '@/api/user'

const cart = useCartStore()
const user = useUserStore()
const editing = ref(false)
const couponCount = ref(0)

onShow(async () => {
  if (!user.isLogin) {
    // 未登录时购物车存在本地，登录后由 user store 合并到服务端
    cart.loadLocal()
    couponCount.value = 0
    return
  }
  try {
    await cart.load()
  } catch {
    uni.showToast({ title: '购物车加载失败', icon: 'none' })
  }
  const coupons = await getCouponList('valid').catch(() => [])
  couponCount.value = coupons.length
})

async function toggleItem(id: string, checked: boolean) {
  try {
    await cart.toggleChecked(id, checked)
  } catch {
    uni.showToast({ title: '操作失败，请重试', icon: 'none' })
  }
}

async function changeQuantity(id: string, delta: number) {
  const item = cart.items.find((i) => i.id === id)
  if (!item) return
  const max = Math.min(99, item.stock ?? 99)
  if (delta > 0 && item.quantity >= max) {
    uni.showToast({ title: item.stock != null ? `库存仅剩 ${item.stock} 件` : '已达上限', icon: 'none' })
    return
  }
  try {
    await cart.updateQuantity(id, item.quantity + delta)
  } catch (err) {
    uni.showToast({ title: err instanceof Error ? err.message : '数量修改失败', icon: 'none' })
  }
}

function removeItem(id: string) {
  uni.showModal({
    title: '提示',
    content: '确定删除该商品吗？',
    success: async (res) => {
      if (!res.confirm) return
      try {
        await cart.remove(id)
      } catch {
        uni.showToast({ title: '删除失败，请重试', icon: 'none' })
      }
    }
  })
}

function removeChecked() {
  if (!cart.checkedItems.length) {
    uni.showToast({ title: '请选择商品', icon: 'none' })
    return
  }
  const ids = cart.checkedItems.map((item) => item.id)
  uni.showModal({
    title: '提示',
    content: `确定删除选中的 ${ids.length} 件商品吗？`,
    success: async (res) => {
      if (!res.confirm) return
      try {
        await cart.removeMany(ids)
      } catch {
        uni.showToast({ title: '删除失败，请重试', icon: 'none' })
      }
    }
  })
}

async function toggleAll() {
  try {
    await cart.toggleAll(!cart.allChecked)
  } catch {
    uni.showToast({ title: '操作失败，请重试', icon: 'none' })
  }
}

function goHome() {
  uni.switchTab({ url: '/pages/home/index' })
}

function goCoupon() {
  uni.navigateTo({ url: '/pagesUser/coupon/index' })
}

function goCheckout() {
  if (!user.isLogin) {
    uni.navigateTo({ url: '/pagesUser/login/index' })
    return
  }
  if (!cart.checkedItems.length) {
    uni.showToast({ title: '请选择商品', icon: 'none' })
    return
  }
  uni.navigateTo({ url: '/pagesOrder/confirm/index' })
}
</script>

<template>
  <view class="page">
    <NavBar title="购物车" :show-back="false">
      <template #right>
        <view
          v-if="cart.items.length"
          class="edit"
          :class="{ 'edit--active': editing }"
          @tap="editing = !editing"
        >
          {{ editing ? '完成' : '管理' }}
        </view>
      </template>
    </NavBar>

    <view v-if="cart.items.length" class="summary">
      <text class="summary__text">共 {{ cart.items.length }} 件商品</text>
    </view>

    <view v-if="cart.items.length" class="list">
      <view v-for="item in cart.items" :key="item.id" class="item">
        <view class="item__check" @tap="toggleItem(item.id, !item.checked)">
          <view class="checkbox" :class="{ 'checkbox--on': item.checked }">
            <text v-if="item.checked" class="checkbox__tick">✓</text>
          </view>
        </view>
        <image class="item__cover" :src="item.cover" mode="aspectFill" />
        <view class="item__info">
          <text class="item__name ellipsis-2">{{ item.name }}</text>
          <view v-if="item.spec" class="item__spec">
            <text class="item__spec-text">{{ item.spec }}</text>
          </view>
          <view class="item__bottom">
            <PriceTag :value="item.price" :size="32" />
            <view class="stepper">
              <text class="stepper__btn" @tap="changeQuantity(item.id, -1)">-</text>
              <text class="stepper__value">{{ item.quantity }}</text>
              <text class="stepper__btn" @tap="changeQuantity(item.id, 1)">+</text>
            </view>
          </view>
        </view>
        <text v-if="editing" class="item__remove" @tap="removeItem(item.id)">✕</text>
      </view>
    </view>

    <EmptyState v-else text="购物车还是空的哦" icon="🛒">
      <view class="empty-btn" @tap="goHome">去逛逛吧</view>
    </EmptyState>

    <view v-if="cart.items.length && couponCount" class="coupon-bar" @tap="goCoupon">
      <text class="coupon-bar__tag">券</text>
      <text class="coupon-bar__text">你有 {{ couponCount }} 张优惠券可用</text>
      <text class="coupon-bar__more">去使用 ›</text>
    </view>

    <view v-if="cart.items.length" class="footer safe-bottom">
      <view class="footer__check" @tap="toggleAll">
        <view class="checkbox" :class="{ 'checkbox--on': cart.allChecked }">
          <text v-if="cart.allChecked" class="checkbox__tick">✓</text>
        </view>
        <text class="footer__check-text">全选</text>
      </view>
      <view class="footer__total">
        <text class="footer__label">合计</text>
        <PriceTag :value="cart.totalAmount" :size="38" />
      </view>
      <view v-if="editing" class="footer__btn footer__btn--ghost" @tap="removeChecked">
        删除({{ cart.checkedCount }})
      </view>
      <view v-else class="footer__btn" @tap="goCheckout">结算({{ cart.checkedCount }})</view>
    </view>
  </view>
</template>

<style scoped lang="scss">
.edit {
  height: 56rpx;
  padding: 0 24rpx;
  display: flex;
  align-items: center;
  font-size: 24rpx;
  line-height: 1;
  color: $brand-color-deep;
  background: $brand-color-weak;
  border: 1rpx solid $brand-color-border;
  border-radius: $radius-pill;

  &:active {
    opacity: 0.7;
  }

  &--active {
    background: $brand-color-deep;
    border-color: $brand-color-deep;
    color: $text-inverse;
  }
}

.summary {
  padding: 16rpx $page-padding 0;
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.summary__text,
.summary__link {
  font-size: 24rpx;
  color: $text-secondary;
}

.list {
  padding: 16rpx $page-padding 240rpx;
  display: flex;
  flex-direction: column;
  gap: 16rpx;
}

.item {
  position: relative;
  display: flex;
  gap: 16rpx;
  background: $bg-card;
  border-radius: $radius-md;
  padding: 24rpx 20rpx;
  align-items: center;
}

.item__check {
  display: flex;
  align-items: center;
}

.checkbox {
  width: 38rpx;
  height: 38rpx;
  border-radius: 50%;
  border: 2rpx solid $border-strong;
  display: flex;
  align-items: center;
  justify-content: center;
}

.checkbox--on {
  background: $brand-color;
  border-color: $brand-color;
}

.checkbox__tick {
  font-size: 22rpx;
  color: $text-inverse;
}

.item__cover {
  width: 168rpx;
  height: 168rpx;
  border-radius: $radius-sm;
  background: $bg-image;
}

.item__info {
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: 8rpx;
}

.item__name {
  font-size: 28rpx;
  line-height: 40rpx;
  color: $text-primary;
}

.item__spec {
  display: flex;
}

.item__spec-text {
  font-size: 20rpx;
  color: $text-placeholder;
  background: $bg-subtle;
  border-radius: 6rpx;
  padding: 4rpx 12rpx;
}

.item__bottom {
  margin-top: auto;
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.stepper {
  display: flex;
  align-items: center;
  border: 1rpx solid $border-color;
  border-radius: 8rpx;
}

.stepper__btn {
  width: 52rpx;
  text-align: center;
  font-size: 28rpx;
  color: $text-secondary;
}

.stepper__value {
  min-width: 52rpx;
  text-align: center;
  font-size: 24rpx;
}

.item__remove {
  position: absolute;
  top: 12rpx;
  right: 20rpx;
  font-size: 26rpx;
  color: $text-placeholder;
}

.empty-btn {
  margin-top: 24rpx;
  padding: 16rpx 48rpx;
  background: $brand-color-deep;
  color: $text-inverse;
  font-size: 26rpx;
  border-radius: $radius-pill;
}

.coupon-bar {
  position: fixed;
  left: 0;
  right: 0;
  bottom: 100rpx;
  height: 72rpx;
  background: $brand-color-weak;
  display: flex;
  align-items: center;
  gap: 12rpx;
  padding: 0 $page-padding;
}

.coupon-bar__tag {
  font-size: 20rpx;
  color: $text-inverse;
  background: $brand-color;
  border-radius: 4rpx;
  padding: 0 8rpx;
}

.coupon-bar__text {
  flex: 1;
  font-size: 24rpx;
  color: $brand-color-deep;
}

.coupon-bar__more {
  font-size: 22rpx;
  color: $brand-color-deep;
}

.footer {
  position: fixed;
  left: 0;
  right: 0;
  bottom: 0;
  height: 100rpx;
  background: $bg-card;
  display: flex;
  align-items: center;
  padding: 0 $page-padding;
  gap: 16rpx;
  border-top: 1rpx solid $border-color;
}

.footer__check {
  display: flex;
  align-items: center;
  gap: 10rpx;
}

.footer__check-text {
  font-size: 24rpx;
  color: $text-secondary;
}

.footer__total {
  flex: 1;
  display: flex;
  align-items: baseline;
  justify-content: flex-end;
  gap: 8rpx;
}

.footer__label {
  font-size: 24rpx;
  color: $text-secondary;
}

.footer__btn {
  padding: 0 40rpx;
  height: 72rpx;
  line-height: 72rpx;
  background: $brand-color-deep;
  color: $text-inverse;
  font-size: 27rpx;
  border-radius: $radius-pill;
}

.footer__btn--ghost {
  background: $bg-card;
  color: $brand-color-deep;
  border: 1rpx solid $brand-color;
}

/* #ifdef H5 */
.footer {
  bottom: 50px;
}

.coupon-bar {
  bottom: 122px;
}
/* #endif */
</style>
