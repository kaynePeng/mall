<script setup lang="ts">
import { ref } from 'vue'
import { onLoad, onShow } from '@dcloudio/uni-app'
import EmptyState from '@/components/EmptyState.vue'
import { getAddressList, deleteAddress } from '@/api/user'
import type { Address } from '@/api/types'

const list = ref<Address[]>([])
const selectMode = ref(false)

onLoad((query) => {
  selectMode.value = query?.select === '1'
})

// 从编辑页返回时要重新拉一次，否则新增/修改后列表还是旧的
onShow(async () => {
  list.value = await getAddressList().catch(() => [] as Address[])
})

function select(address: Address) {
  if (!selectMode.value) return
  // 通过全局事件回传给确认订单页
  uni.$emit('address:selected', address)
  uni.navigateBack({ delta: 1 })
}

function edit(address?: Address) {
  const query = address ? `?id=${address.id}` : ''
  uni.navigateTo({ url: `/pagesUser/address-edit/index${query}` })
}

async function remove(address: Address) {
  const ok = await new Promise<boolean>((resolve) => {
    uni.showModal({
      title: '删除地址',
      content: `确定删除「${address.name}」的收货地址吗？`,
      success: (r) => resolve(r.confirm),
      fail: () => resolve(false)
    })
  })
  if (!ok) return
  try {
    await deleteAddress(address.id)
    list.value = list.value.filter((a) => a.id !== address.id)
    uni.showToast({ title: '已删除', icon: 'none' })
  } catch (err) {
    uni.showToast({ title: err instanceof Error ? err.message : '删除失败', icon: 'none' })
  }
}
</script>

<template>
  <view class="page">
    <view class="list" v-if="list.length">
      <view v-for="item in list" :key="item.id" class="card address" @tap="select(item)">
        <view class="address__main">
          <view class="address__row">
            <text class="address__name">{{ item.name }}</text>
            <text class="address__phone">{{ item.phone }}</text>
            <text v-if="item.isDefault" class="address__default">默认</text>
          </view>
          <text class="address__detail">{{ item.province }}{{ item.city }}{{ item.district }}{{ item.detail }}</text>
        </view>
        <view class="address__ops">
          <text class="address__edit" @tap.stop="edit(item)">编辑</text>
          <text class="address__delete" @tap.stop="remove(item)">删除</text>
        </view>
      </view>
    </view>

    <EmptyState v-else text="还没有收货地址" icon="📍" />

    <view class="add safe-bottom" @tap="edit()">+ 新增收货地址</view>
  </view>
</template>

<style scoped lang="scss">
.list {
  padding: 16rpx $page-padding 160rpx;
  display: flex;
  flex-direction: column;
  gap: 16rpx;
}

.address {
  display: flex;
  align-items: center;
  gap: 16rpx;
}

.address__main {
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: 10rpx;
}

.address__row {
  display: flex;
  align-items: center;
  gap: 16rpx;
}

.address__name {
  font-size: 30rpx;
  font-weight: 600;
}

.address__phone {
  font-size: 26rpx;
  color: $text-secondary;
}

.address__default {
  font-size: 20rpx;
  color: $brand-color-solid;
  border: 1rpx solid $brand-color-border;
  border-radius: 4rpx;
  padding: 2rpx 8rpx;
}

.address__detail {
  font-size: 24rpx;
  color: $text-secondary;
  line-height: 36rpx;
}

.address__ops {
  display: flex;
  flex-direction: column;
  gap: 12rpx;
  align-items: flex-end;
}

.address__edit {
  font-size: 24rpx;
  color: $text-secondary;
}

.address__delete {
  font-size: 24rpx;
  color: #e54d42;
}

.add {
  position: fixed;
  left: $page-padding;
  right: $page-padding;
  bottom: 24rpx;
  height: 88rpx;
  line-height: 88rpx;
  text-align: center;
  background: $brand-color-solid;
  color: $text-inverse;
  border-radius: 44rpx;
  font-size: 30rpx;
}
</style>
