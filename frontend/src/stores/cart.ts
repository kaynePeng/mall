import { computed, ref } from 'vue'
import { defineStore } from 'pinia'
import { getToken } from '@/utils/auth'
import { addToCart, getCartList, removeCartItem, updateCartItem } from '@/api/cart'
import type { CartItem } from '@/api/types'

const CART_CACHE_KEY = 'mall_cart_cache'
const CART_TAB_INDEX = 2
const MAX_QUANTITY = 99

/**
 * 购物车以服务端为真源；本地只缓存上一次结果，用于首屏占位，写操作全部走接口。
 */
export const useCartStore = defineStore('cart', () => {
  const items = ref<CartItem[]>([])
  const loading = ref(false)

  const count = computed(() => items.value.reduce((sum, item) => sum + item.quantity, 0))
  const checkedItems = computed(() => items.value.filter((item) => item.checked))
  const checkedCount = computed(() => checkedItems.value.reduce((sum, item) => sum + item.quantity, 0))
  const totalAmount = computed(() =>
    checkedItems.value.reduce((sum, item) => sum + item.price * item.quantity, 0)
  )
  const allChecked = computed(() => items.value.length > 0 && items.value.every((item) => item.checked))

  function cache() {
    uni.setStorageSync(CART_CACHE_KEY, items.value)
  }

  function syncBadge() {
    try {
      if (count.value > 0) {
        uni.setTabBarBadge({ index: CART_TAB_INDEX, text: String(Math.min(count.value, 99)) })
      } else {
        uni.removeTabBarBadge({ index: CART_TAB_INDEX })
      }
    } catch {
      // H5 或非 tabBar 环境不支持，忽略即可
    }
  }

  function setItems(next: CartItem[]) {
    items.value = next
    cache()
    syncBadge()
  }

  async function load() {
    if (!getToken()) {
      setItems([])
      return
    }
    loading.value = true
    try {
      setItems(await getCartList())
    } catch (err) {
      const cached = uni.getStorageSync(CART_CACHE_KEY) as CartItem[] | ''
      items.value = Array.isArray(cached) ? cached : []
      throw err
    } finally {
      loading.value = false
    }
  }

  async function add(item: Pick<CartItem, 'goodsId' | 'skuId' | 'quantity'>) {
    await addToCart(item.goodsId, item.quantity, item.skuId)
    await load()
  }

  async function updateQuantity(id: string, quantity: number) {
    const item = items.value.find((i) => i.id === id)
    if (!item) return
    const max = Math.min(MAX_QUANTITY, item.stock ?? MAX_QUANTITY)
    const next = Math.max(1, Math.min(quantity, max))
    if (next === item.quantity) return
    const previous = item.quantity
    item.quantity = next
    cache()
    syncBadge()
    try {
      await updateCartItem(id, { quantity: next })
    } catch (err) {
      item.quantity = previous
      cache()
      syncBadge()
      throw err
    }
  }

  async function toggleChecked(id: string, checked: boolean) {
    const item = items.value.find((i) => i.id === id)
    if (!item) return
    item.checked = checked
    cache()
    try {
      await updateCartItem(id, { checked })
    } catch (err) {
      item.checked = !checked
      cache()
      throw err
    }
  }

  async function toggleAll(checked: boolean) {
    const targets = items.value.filter((item) => item.checked !== checked)
    await Promise.all(targets.map((item) => updateCartItem(item.id, { checked })))
    items.value.forEach((item) => (item.checked = checked))
    cache()
  }

  async function remove(id: string) {
    await removeCartItem(id)
    items.value = items.value.filter((item) => item.id !== id)
    cache()
    syncBadge()
  }

  async function removeMany(ids: string[]) {
    await Promise.all(ids.map((id) => removeCartItem(id)))
    items.value = items.value.filter((item) => !ids.includes(item.id))
    cache()
    syncBadge()
  }

  /** 退出登录时清空本地展示，避免串号 */
  function clear() {
    setItems([])
    uni.removeStorageSync(CART_CACHE_KEY)
  }

  return {
    items,
    loading,
    count,
    checkedItems,
    checkedCount,
    totalAmount,
    allChecked,
    load,
    add,
    updateQuantity,
    toggleChecked,
    toggleAll,
    remove,
    removeMany,
    clear,
    syncBadge
  }
})
