<script setup lang="ts">
import { ref } from 'vue'
import { onLoad } from '@dcloudio/uni-app'
import { saveAddress, getAddressDetail } from '@/api/user'
import { BRAND_COLOR } from '@/constants/theme'

const form = ref({
  id: '',
  name: '',
  phone: '',
  province: '',
  city: '',
  district: '',
  detail: '',
  isDefault: false
})

onLoad(async (query) => {
  const id = (query?.id as string) || ''
  form.value.id = id
  if (!id) return
  try {
    const data = await getAddressDetail(id)
    form.value = {
      id: data.id,
      name: data.name,
      phone: data.phone,
      province: data.province,
      city: data.city,
      district: data.district,
      detail: data.detail,
      isDefault: Boolean(data.isDefault)
    }
  } catch (err) {
    uni.showToast({ title: err instanceof Error ? err.message : '地址加载失败', icon: 'none' })
  }
})

function onRegionChange(e: { detail: { value: string[] } }) {
  const [province, city, district] = e.detail.value
  form.value.province = province
  form.value.city = city
  form.value.district = district
}

// uni-app 的 switch 事件 detail 结构与 DOM Event 不同，这里显式放开类型
function onDefaultChange(e: any) {
  form.value.isDefault = Boolean(e?.detail?.value)
}
async function submit() {
  const { name, phone, province, city, district, detail } = form.value
  if (!name || !phone || !province || !city || !district || !detail) {
    uni.showToast({ title: '请填写完整信息', icon: 'none' })
    return
  }
  if (!/^1\d{10}$/.test(phone)) {
    uni.showToast({ title: '手机号格式不正确', icon: 'none' })
    return
  }
  await saveAddress(form.value)
  uni.showToast({ title: '保存成功', icon: 'success' })
  setTimeout(() => uni.navigateBack({ delta: 1 }), 600)
}
</script>

<template>
  <view class="page">
    <view class="card form">
      <view class="field">
        <text class="field__label">收货人</text>
        <input v-model="form.name" class="field__input" placeholder="请输入姓名" />
      </view>
      <view class="field">
        <text class="field__label">手机号</text>
        <input v-model="form.phone" class="field__input" type="number" maxlength="11" placeholder="请输入手机号" />
      </view>
      <!-- H5 的 picker 不支持 mode="region"（会弹空白面板），改用三个输入 -->
      <!-- #ifdef H5 -->
      <view class="field">
        <text class="field__label">省</text>
        <input v-model="form.province" class="field__input" placeholder="如 湖南省" />
      </view>
      <view class="field">
        <text class="field__label">市</text>
        <input v-model="form.city" class="field__input" placeholder="如 永州市" />
      </view>
      <view class="field">
        <text class="field__label">区/县</text>
        <input v-model="form.district" class="field__input" placeholder="如 零陵区" />
      </view>
      <!-- #endif -->
      <!-- #ifndef H5 -->
      <picker mode="region" @change="onRegionChange">
        <view class="field">
          <text class="field__label">所在地区</text>
          <text class="field__input field__input--text">
            {{ form.province ? form.province + form.city + form.district : '请选择省市区' }}
          </text>
        </view>
      </picker>
      <!-- #endif -->
      <view class="field">
        <text class="field__label">详细地址</text>
        <input v-model="form.detail" class="field__input" placeholder="街道、门牌号" />
      </view>
      <view class="field field--last">
        <text class="field__label">设为默认</text>
        <switch :checked="form.isDefault" :color="BRAND_COLOR" @change="onDefaultChange" />
      </view>
    </view>

    <view class="submit" @tap="submit">保存</view>
  </view>
</template>

<style scoped lang="scss">
.form {
  margin: 16rpx $page-padding;
  padding: 0 24rpx;
}

.field {
  min-height: 100rpx;
  display: flex;
  align-items: center;
  gap: 24rpx;
  border-bottom: 1rpx solid $border-color;
}

.field--last {
  border-bottom: none;
}

.field__label {
  width: 160rpx;
  font-size: 26rpx;
  color: $text-secondary;
}

.field__input {
  flex: 1;
  font-size: 28rpx;
}

.field__input--text {
  color: $text-primary;
}

.submit {
  margin: 40rpx $page-padding;
  height: 88rpx;
  line-height: 88rpx;
  text-align: center;
  background: $brand-color-solid;
  color: $text-inverse;
  border-radius: 44rpx;
  font-size: 30rpx;
}
</style>
