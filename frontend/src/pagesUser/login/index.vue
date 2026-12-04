<script setup lang="ts">
import { onUnmounted, ref } from 'vue'
import NavBar from '@/components/NavBar.vue'
import { useUserStore } from '@/stores/user'
import { isH5 } from '@/platform'
import { loginByPhone, sendSmsCode } from '@/api/auth'
import { APP_NAME } from '@/config'

const user = useUserStore()
const loading = ref(false)
const tip = ref('')
const phone = ref('')
const code = ref('')
const sending = ref(false)
const countdown = ref(0)
// 默认收起，点「使用手机号登录」或微信登录失败时才展开
const showPhone = ref(false)
let timer: ReturnType<typeof setInterval> | null = null

onUnmounted(() => {
  if (timer) clearInterval(timer)
})

async function handleLogin() {
  if (loading.value) return
  loading.value = true
  tip.value = ''
  try {
    await user.login()
    uni.showToast({ title: '登录成功', icon: 'success' })
    setTimeout(() => uni.navigateBack({ delta: 1 }), 600)
  } catch (err) {
    const message = err instanceof Error ? err.message : '登录失败'
    if (message === 'WECHAT_AUTH_REDIRECT') return
    if (message === 'H5_NOT_IN_WECHAT') {
      showPhone.value = true
      tip.value = '当前不在微信内，请使用手机号验证码登录'
      return
    }
    tip.value = message === '网络异常，请稍后重试' ? '登录失败，请检查后端服务' : message
  } finally {
    loading.value = false
  }
}

async function handleSendCode() {
  if (sending.value || countdown.value > 0) return
  if (!/^1[3-9]\d{9}$/.test(phone.value)) {
    tip.value = '请输入正确的手机号'
    return
  }
  sending.value = true
  tip.value = ''
  try {
    const res = await sendSmsCode(phone.value)
    if (res.devCode) {
      code.value = res.devCode
      tip.value = '本地联调验证码已自动填入'
    } else {
      tip.value = '验证码已发送，5 分钟内有效'
    }
    countdown.value = 60
    timer = setInterval(() => {
      countdown.value--
      if (countdown.value <= 0 && timer) {
        clearInterval(timer)
        timer = null
      }
    }, 1000)
  } catch {
    // 错误 toast 已由 request 统一弹出
  } finally {
    sending.value = false
  }
}

async function handlePhoneLogin() {
  if (loading.value) return
  if (!/^1[3-9]\d{9}$/.test(phone.value)) {
    tip.value = '请输入正确的手机号'
    return
  }
  if (!/^\d{6}$/.test(code.value)) {
    tip.value = '请输入 6 位验证码'
    return
  }
  loading.value = true
  tip.value = ''
  try {
    const res = await loginByPhone(phone.value, code.value)
    await user.loginWithToken(res.token)
    uni.showToast({ title: '登录成功', icon: 'success' })
    setTimeout(() => uni.navigateBack({ delta: 1 }), 600)
  } catch {
    // 错误 toast 已由 request 统一弹出
  } finally {
    loading.value = false
  }
}
</script>

<template>
  <view class="page">
    <NavBar title="登录" />

    <view class="brand">
      <text class="brand__logo">{{ APP_NAME }}</text>
      <text class="brand__slogan">登录后可同步购物车、订单与优惠</text>
    </view>

    <view class="actions">
      <view class="btn" @tap="handleLogin">
        {{ loading ? '登录中...' : '微信一键登录' }}
      </view>

      <text v-if="isH5 && !showPhone" class="phone__toggle" @tap="showPhone = true">
        使用手机号登录
      </text>

      <view v-if="showPhone" class="phone">
        <view class="phone__divider">或使用手机号登录</view>
        <input v-model="phone" class="phone__input" type="number" maxlength="11" placeholder="请输入手机号" />
        <view class="phone__code">
          <input v-model="code" class="phone__input phone__input--code" type="number" maxlength="6" placeholder="短信验证码" />
          <text class="phone__send" @tap="handleSendCode">
            {{ countdown > 0 ? `${countdown}s` : sending ? '发送中' : '获取验证码' }}
          </text>
        </view>
        <view class="btn btn--brand" @tap="handlePhoneLogin">
          {{ loading ? '登录中...' : '登录' }}
        </view>
      </view>

      <text v-if="tip" class="tip">{{ tip }}</text>
      <text class="agreement">登录即表示同意《用户协议》和《隐私政策》</text>
    </view>
  </view>
</template>

<style scoped lang="scss">
.brand {
  padding: 100rpx 0 60rpx;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 16rpx;
}

.brand__logo {
  font-size: 56rpx;
  font-weight: 600;
  color: $brand-color-deep;
}

.brand__slogan {
  font-size: 24rpx;
  color: $text-placeholder;
}

.actions {
  padding: 0 80rpx;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 24rpx;
}

.btn {
  width: 100%;
  height: 88rpx;
  line-height: 88rpx;
  text-align: center;
  background: $wechat-green;
  color: $text-inverse;
  border-radius: 44rpx;
  font-size: 30rpx;
}

.btn--brand {
  background: $brand-color;
}

.phone__toggle {
  font-size: 26rpx;
  color: $brand-color-deep;
  padding: 8rpx 0;
}

.phone {
  width: 100%;
  display: flex;
  flex-direction: column;
  gap: 20rpx;
}

.phone__divider {
  text-align: center;
  font-size: 24rpx;
  color: $text-placeholder;
  margin: 12rpx 0;
}

.phone__input {
  width: 100%;
  height: 88rpx;
  padding: 0 28rpx;
  background: $bg-card;
  border-radius: 44rpx;
  font-size: 28rpx;
  box-sizing: border-box;
}

.phone__code {
  display: flex;
  align-items: center;
  gap: 16rpx;
}

.phone__input--code {
  flex: 1;
}

.phone__send {
  flex-shrink: 0;
  font-size: 26rpx;
  color: $brand-color-deep;
  padding: 0 8rpx;
}

.tip {
  font-size: 24rpx;
  color: $brand-color-deep;
  text-align: center;
  line-height: 36rpx;
}

.agreement {
  margin-top: 24rpx;
  font-size: 22rpx;
  color: $text-placeholder;
}
</style>
