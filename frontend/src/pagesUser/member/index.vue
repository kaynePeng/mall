<script setup lang="ts">
import { computed, ref } from 'vue'
import { onShow } from '@dcloudio/uni-app'
import { getMemberLevels, getUserAssets } from '@/api/user'
import {
  getMemberCard,
  getMemberOrder,
  getMemberPlans,
  payMemberCard,
  purchaseMemberCard,
  setBirthday
} from '@/api/member'
import { useUserStore } from '@/stores/user'
import { fenToYuan } from '@/utils/format'
import type { MemberCard, MemberLevelRule, MemberPlan, UserAssets } from '@/api/types'

const user = useUserStore()
const levels = ref<MemberLevelRule[]>([])
const plans = ref<MemberPlan[]>([])
const card = ref<MemberCard>({ active: 0, remainDays: 0 })
const selectedPlanId = ref('')
const buying = ref(false)

const selectedPlan = computed(() => plans.value.find((p) => p.id === selectedPlanId.value) ?? null)

const assets = ref<UserAssets>({
  points: 0, couponCount: 0, memberLevel: 1, memberLevelName: '普通会员', growthValue: 0,
  nextLevelName: '银卡会员', nextLevelGrowth: 500, growthProgress: 0, pointsRate: 1
})

const remain = computed(() => {
  if (!assets.value.nextLevelGrowth) return 0
  return Math.max(0, assets.value.nextLevelGrowth - assets.value.growthValue)
})

/** 倍率按 ÷100 展示，1.2 倍不要写成 120 */
const rateText = (rate: number) => `${Number((rate / 100).toFixed(1))} 倍`

onShow(async () => {
  const [assetsData, levelRules, cardData, planList] = await Promise.all([
    getUserAssets().catch(() => assets.value),
    getMemberLevels().catch(() => [] as MemberLevelRule[]),
    getMemberCard().catch(() => ({ active: 0, remainDays: 0 }) as MemberCard),
    getMemberPlans().catch(() => [] as MemberPlan[])
  ])
  assets.value = assetsData
  levels.value = levelRules
  card.value = cardData
  plans.value = planList
  // 默认选中最便宜的一档，续费时沿用当前套餐
  if (!selectedPlanId.value) {
    selectedPlanId.value = cardData.planId && planList.some((p) => p.id === cardData.planId)
      ? cardData.planId
      : planList[0]?.id ?? ''
  }
})

function selectPlan(plan: MemberPlan) {
  selectedPlanId.value = plan.id
}

async function buySelected() {
  if (!user.isLogin) {
    uni.navigateTo({ url: '/pagesUser/login/index' })
    return
  }
  const plan = selectedPlan.value
  if (!plan || buying.value) return
  buying.value = true
  try {
    const order = await purchaseMemberCard(plan.id)
    if (!order.pay) throw new Error('未获取到支付参数')
    await payMemberCard(order.pay)
    uni.showLoading({ title: '确认支付结果', mask: true })
    // 回调有延迟，轮询几次；H5 支付会跳出页面，回来后 onShow 重新拉卡状态
    let paid = false
    for (let i = 0; i < 5; i++) {
      const result = await getMemberOrder(order.orderNo).catch(() => null)
      if (result?.status === 'paid') {
        paid = true
        break
      }
      await new Promise((resolve) => setTimeout(resolve, 1000))
    }
    uni.hideLoading()
    uni.showToast({ title: paid ? '开通成功' : '支付结果确认中，请稍后查看', icon: paid ? 'success' : 'none' })
    card.value = await getMemberCard().catch(() => card.value)
  } catch (err) {
    const message = err instanceof Error ? err.message : '支付未完成'
    if (message !== 'WECHAT_AUTH_REDIRECT') {
      uni.showToast({ title: message, icon: 'none' })
    }
  } finally {
    buying.value = false
  }
}

async function onBirthdayChange(event: Event) {
  const value = (event as unknown as { detail?: { value?: string } }).detail?.value
  if (!value) return
  try {
    await setBirthday(value)
    card.value = { ...card.value, birthday: value }
    uni.showToast({ title: '生日已保存', icon: 'success' })
  } catch (err) {
    uni.showToast({ title: err instanceof Error ? err.message : '保存失败', icon: 'none' })
  }
}
</script>

<template>
  <view class="page">
    <view class="hero">
      <view class="hero__top">
        <text class="hero__badge">MEMBERSHIP</text>
        <text class="hero__level">{{ assets.memberLevelName }}</text>
      </view>
      <text class="hero__growth">成长值 {{ assets.growthValue }}</text>
      <text class="hero__hint">
        {{ assets.nextLevelName ? `距${assets.nextLevelName}还差 ${remain} 成长值` : '已是最高等级，权益全开' }}
      </text>
      <view class="hero__track">
        <view class="hero__bar" :style="{ width: `${assets.growthProgress}%` }" />
      </view>
      <text class="hero__rate">
        购物积分 {{ assets.pointsRate }} 倍{{ assets.freeShipping === 1 ? ' · 全场免运费' : '' }}{{
          assets.discountRate && assets.discountRate < 100 ? ` · ${(assets.discountRate / 10).toFixed(1)} 折` : ''
        }}
      </text>
    </view>

    <view class="section">
      <view class="card-head">
        <text class="section__title">康康会员卡</text>
        <text v-if="card.active === 1" class="card-head__status">
          {{ card.planName }} · 有效期至 {{ (card.endTime || '').slice(0, 10) }}（剩 {{ card.remainDays }} 天）
        </text>
        <text v-else class="card-head__status card-head__status--off">未开通</text>
      </view>

      <view class="plans">
        <view
          v-for="plan in plans"
          :key="plan.id"
          class="plan"
          :class="{ 'plan--active': selectedPlanId === plan.id }"
          @tap="selectPlan(plan)"
        >
          <text class="plan__name">{{ plan.name }}</text>
          <text class="plan__price">¥{{ fenToYuan(plan.price) }}</text>
          <text class="plan__unit">{{ plan.durationDays }} 天</text>
        </view>
      </view>

      <text v-if="selectedPlan?.description" class="plan__desc">{{ selectedPlan.description }}</text>
      <view v-if="selectedPlan" class="plan__buy" @tap="buySelected">
        {{ buying ? '处理中...' : `${card.active === 1 ? '续费' : '立即开通'} ¥${fenToYuan(selectedPlan.price)}` }}
      </view>

      <view class="birthday">
        <text class="birthday__label">生日</text>
        <picker mode="date" :value="card.birthday || ''" @change="onBirthdayChange">
          <text class="birthday__value">{{ card.birthday || '设置后生日当月送 10 元无门槛券' }}</text>
        </picker>
      </view>
      <text class="plan__tip">
        会员卡与成长等级互不替代：券包、生日礼归会员卡；折扣、积分倍率与免邮仍按等级，免邮两者任一满足即免。
      </text>
    </view>

    <view class="section">
      <text class="section__title">等级权益</text>
      <view v-for="item in levels" :key="item.level" class="level" :class="{ 'level--active': item.level === assets.memberLevel }">
        <view class="level__main">
          <view class="level__name-row">
            <text class="level__name">{{ item.name }}</text>
            <text v-if="item.level === assets.memberLevel" class="level__tag">当前</text>
          </view>
          <text class="level__desc">成长值满 {{ item.growthThreshold }} 可升级</text>
          <text v-if="item.benefitDesc" class="level__benefit-desc">{{ item.benefitDesc }}</text>
        </view>
        <view class="level__benefit">
          <text class="level__rate">{{ rateText(item.pointsRate) }}</text>
          <text class="level__rate-label">积分</text>
        </view>
      </view>
    </view>

    <view class="section">
      <text class="section__title">等级规则</text>
      <view class="rule"><text class="rule__index">1</text><text class="rule__text">支付成功后按实付金额累计成长值，1 元 = 1 成长值，退款/关单不扣减已获得的成长值。</text></view>
      <view class="rule"><text class="rule__index">2</text><text class="rule__text">成长值达到门槛自动升级，等级只升不降，无需保级。</text></view>
      <view class="rule"><text class="rule__index">3</text><text class="rule__text">等级权益含积分倍率、会员折扣与免运费：折扣只作用于商品金额，秒杀价不叠加，运费不参与折扣。</text></view>
    </view>
  </view>
</template>

<style scoped lang="scss">
.page {
  min-height: 100vh;
  background: $bg-page;
  padding-bottom: 40rpx;
}

.hero {
  margin: 24rpx $page-padding;
  padding: 32rpx 28rpx;
  border-radius: $radius-md;
  background: linear-gradient(135deg, #2b2b2b, #5a4429);
  color: #f6e0ad;
  display: flex;
  flex-direction: column;
  gap: 10rpx;
}

.hero__top {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.hero__badge {
  font-size: 18rpx;
  letter-spacing: 2rpx;
  opacity: 0.65;
}

.hero__level {
  font-size: 40rpx;
  font-weight: 700;
}

.hero__growth {
  font-size: 26rpx;
  margin-top: 8rpx;
}

.hero__hint {
  font-size: 22rpx;
  color: rgba(246, 224, 173, 0.8);
}

.hero__track {
  margin-top: 12rpx;
  height: 10rpx;
  border-radius: $radius-pill;
  background: rgba(246, 224, 173, 0.22);
  overflow: hidden;
}

.hero__bar {
  height: 100%;
  border-radius: $radius-pill;
  background: #f6e0ad;
}

.hero__rate {
  font-size: 20rpx;
  opacity: 0.75;
}

.section {
  margin: 24rpx $page-padding 0;
  padding: 24rpx;
  background: $bg-card;
  border-radius: $radius-md;
}

.section__title {
  display: block;
  font-size: 30rpx;
  font-weight: 700;
  margin-bottom: 8rpx;
}

.card-head {
  display: flex;
  flex-direction: column;
  gap: 6rpx;
  margin-bottom: 16rpx;
}

.card-head__status {
  font-size: 22rpx;
  color: $brand-color-deep;
}

.card-head__status--off {
  color: $text-placeholder;
}

.plans {
  display: flex;
  gap: 16rpx;
}

.plan {
  flex: 1;
  padding: 20rpx 12rpx;
  border-radius: $radius-md;
  border: 2rpx solid $border-color;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 6rpx;
}

.plan--active {
  border-color: $brand-color;
  background: rgba(255, 50, 126, 0.06);
}

.plan__name {
  font-size: 26rpx;
  font-weight: 600;
}

.plan__price {
  font-size: 30rpx;
  font-weight: 700;
  color: $brand-color-deep;
}

.plan__unit {
  font-size: 20rpx;
  color: $text-placeholder;
}

.plan__desc {
  display: block;
  margin-top: 16rpx;
  font-size: 22rpx;
  line-height: 1.6;
  color: $text-secondary;
}

.plan__buy {
  margin-top: 20rpx;
  height: 76rpx;
  line-height: 76rpx;
  text-align: center;
  border-radius: $radius-pill;
  background: $brand-color-deep;
  color: $text-inverse;
  font-size: 28rpx;
  font-weight: 600;
}

.birthday {
  margin-top: 20rpx;
  padding-top: 16rpx;
  border-top: 1rpx solid $border-color;
  display: flex;
  align-items: center;
  justify-content: space-between;
  font-size: 24rpx;
}

.birthday__label {
  color: $text-placeholder;
}

.birthday__value {
  font-size: 24rpx;
  color: $text-secondary;
}

.plan__tip {
  display: block;
  margin-top: 14rpx;
  font-size: 21rpx;
  line-height: 1.6;
  color: $text-placeholder;
}

.level {
  display: flex;
  align-items: center;
  gap: 16rpx;
  padding: 22rpx 0;
  border-bottom: 1rpx solid $border-color;
}

.level:last-child {
  border-bottom: none;
}

.level--active .level__name,
.level--active .level__rate {
  color: $brand-color-deep;
}

.level__main {
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: 6rpx;
}

.level__name-row {
  display: flex;
  align-items: center;
  gap: 10rpx;
}

.level__name {
  font-size: 27rpx;
  font-weight: 600;
}

.level__tag {
  font-size: 18rpx;
  color: $brand-color-deep;
  border: 1rpx solid $brand-color-deep;
  border-radius: $radius-pill;
  padding: 0 10rpx;
}

.level__desc {
  font-size: 22rpx;
  color: $text-placeholder;
}

.level__benefit-desc {
  font-size: 22rpx;
  color: $brand-color-deep;
}

.level__benefit {
  display: flex;
  flex-direction: column;
  align-items: flex-end;
  gap: 2rpx;
}

.level__rate {
  font-size: 30rpx;
  font-weight: 700;
}

.level__rate-label {
  font-size: 20rpx;
  color: $text-placeholder;
}

.rule {
  display: flex;
  gap: 12rpx;
  padding: 16rpx 0;
}

.rule__index {
  flex: none;
  width: 32rpx;
  height: 32rpx;
  border-radius: 50%;
  background: rgba(255, 50, 126, 0.1);
  color: $brand-color-deep;
  font-size: 20rpx;
  display: flex;
  align-items: center;
  justify-content: center;
}

.rule__text {
  font-size: 23rpx;
  line-height: 1.6;
  color: $text-secondary;
}
</style>
