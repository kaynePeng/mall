<script setup lang="ts">
import { computed, ref } from 'vue'
import { onReachBottom, onShow } from '@dcloudio/uni-app'
import EmptyState from '@/components/EmptyState.vue'
import GoodsCard from '@/components/GoodsCard.vue'
import { getFavoriteList, removeFavorite } from '@/api/user'
import type { Goods } from '@/api/types'

const goods = ref<Goods[]>([])
const page = ref(1)
const finished = ref(false)
const loading = ref(false)

const managing = ref(false)
const selected = ref<string[]>([])
const removing = ref(false)

const allSelected = computed(() => goods.value.length > 0 && selected.value.length === goods.value.length)

async function load(reset = false) {
  if (loading.value || (finished.value && !reset)) return
  loading.value = true
  try {
    if (reset) {
      page.value = 1
      finished.value = false
    }
    const data = await getFavoriteList({ page: page.value, pageSize: 10 })
    goods.value = reset ? data.list : [...goods.value, ...data.list]
    finished.value = goods.value.length >= data.total
    page.value += 1
  } catch {
    if (reset) goods.value = []
  } finally {
    loading.value = false
  }
}

onShow(() => load(true))
onReachBottom(() => load())

async function cancel(item: Goods) {
  try {
    await removeFavorite(item.id)
    goods.value = goods.value.filter((g) => g.id !== item.id)
    selected.value = selected.value.filter((id) => id !== item.id)
    uni.showToast({ title: '已取消收藏', icon: 'none' })
  } catch (err) {
    uni.showToast({ title: err instanceof Error ? err.message : '操作失败', icon: 'none' })
  }
}

function toggleManage() {
  managing.value = !managing.value
  selected.value = []
}

function toggle(id: string) {
  selected.value = selected.value.includes(id)
    ? selected.value.filter((x) => x !== id)
    : [...selected.value, id]
}

function toggleAll() {
  selected.value = allSelected.value ? [] : goods.value.map((g) => g.id)
}

function onCellTap(id: string) {
  if (managing.value) toggle(id)
}

async function removeSelected() {
  if (!selected.value.length || removing.value) return
  const ids = [...selected.value]
  const confirmed = await new Promise<boolean>((resolve) => {
    uni.showModal({
      title: '取消收藏',
      content: `确定取消选中的 ${ids.length} 件商品吗？`,
      confirmText: '取消收藏',
      confirmColor: '#E5405E',
      success: (r) => resolve(!!r.confirm),
      fail: () => resolve(false)
    })
  })
  if (!confirmed) return
  removing.value = true
  try {
    // 逐个删除：后端没有批量接口，顺序执行避免并发写冲突
    for (const id of ids) await removeFavorite(id)
    goods.value = goods.value.filter((g) => !ids.includes(g.id))
    selected.value = []
    managing.value = false
    uni.showToast({ title: `已取消 ${ids.length} 件`, icon: 'none' })
  } catch (err) {
    uni.showToast({ title: err instanceof Error ? err.message : '操作失败', icon: 'none' })
    await load(true)
  } finally {
    removing.value = false
  }
}
</script>

<template>
  <view class="page" :class="{ 'page--managing': managing && goods.length }">
    <view class="bar" v-if="goods.length || managing">
      <text class="bar__title">我的收藏</text>
      <text class="bar__action" @tap="toggleManage">{{ managing ? '完成' : '管理' }}</text>
    </view>

    <view class="goods-grid" v-if="goods.length">
      <view v-for="item in goods" :key="item.id" class="cell" @tap="onCellTap(item.id)">
        <GoodsCard :goods="item" :clickable="!managing" />
        <text v-if="!managing" class="cell__cancel" @tap.stop="cancel(item)">取消收藏</text>
        <view v-else class="cell__check" :class="{ 'cell__check--on': selected.includes(item.id) }">
          <text v-if="selected.includes(item.id)" class="cell__tick">✓</text>
        </view>
      </view>
    </view>
    <EmptyState v-else text="还没有收藏商品" icon="❤️" />
    <view v-if="finished && goods.length" class="end">没有更多了</view>

    <view v-if="managing && goods.length" class="manage-bar">
      <text class="manage-bar__all" @tap="toggleAll">{{ allSelected ? '取消全选' : '全选' }}</text>
      <button class="manage-bar__remove" :disabled="!selected.length || removing" :loading="removing"
              @tap="removeSelected">
        取消收藏{{ selected.length ? `(${selected.length})` : '' }}
      </button>
    </view>
  </view>
</template>

<style scoped lang="scss">
.page {
  padding-bottom: calc(24rpx + env(safe-area-inset-bottom));
}

/* 管理模式底部有固定操作栏，留出位置，否则最后一行会被盖住 */
.page--managing {
  padding-bottom: calc(140rpx + env(safe-area-inset-bottom));
}

.bar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 20rpx 24rpx 4rpx;
}

.bar__title {
  font-size: 28rpx;
  font-weight: 600;
  color: $text-primary;
}

.bar__action {
  font-size: 26rpx;
  color: $brand-color-deep;
  padding: 4rpx 8rpx;
}

.goods-grid {
  padding: 16rpx;
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 12rpx;
}

.cell {
  position: relative;
}

.cell__cancel {
  position: absolute;
  right: 12rpx;
  top: 12rpx;
  padding: 6rpx 14rpx;
  border-radius: $radius-pill;
  background: rgba(0, 0, 0, 0.45);
  color: $text-inverse;
  font-size: 20rpx;
}

.cell__check {
  position: absolute;
  left: 12rpx;
  top: 12rpx;
  width: 40rpx;
  height: 40rpx;
  border-radius: 50%;
  border: 2rpx solid #fff;
  background: rgba(0, 0, 0, 0.3);
  display: flex;
  align-items: center;
  justify-content: center;
  box-sizing: border-box;
}

.cell__check--on {
  background: $brand-color-deep;
  border-color: $brand-color-deep;
}

.cell__tick {
  color: #fff;
  font-size: 24rpx;
  line-height: 1;
}

.manage-bar {
  /* 固定到视口底部：页面内容不足一屏时 sticky 会停在内容末尾，看起来悬在中间 */
  position: fixed;
  left: 0;
  right: 0;
  bottom: 0;
  z-index: 10;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16rpx;
  padding: 16rpx 24rpx calc(16rpx + env(safe-area-inset-bottom));
  background: $bg-card;
  box-shadow: 0 -4rpx 16rpx rgba(0, 0, 0, 0.06);
}

.manage-bar__all {
  font-size: 26rpx;
  color: $text-secondary;
}

.manage-bar__remove {
  margin: 0;
  padding: 0 32rpx;
  height: 64rpx;
  line-height: 64rpx;
  border: none;
  border-radius: $radius-pill;
  background: $brand-color-deep;
  color: #fff;
  font-size: 26rpx;
}

.manage-bar__remove::after {
  border: none;
}

.manage-bar__remove[disabled] {
  opacity: 0.45;
}

.end {
  padding: 24rpx;
  text-align: center;
  font-size: 22rpx;
  color: $text-placeholder;
}
</style>