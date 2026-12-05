import { computed, ref } from 'vue'
import { defineStore } from 'pinia'
import { getToken } from '@/utils/auth'
import { addToCart, getCartList, removeCartItem, updateCartItem } from '@/api/cart'
import type { CartItem } from '@/api/types'

/** 登录后的服务端结果缓存，只做首屏占位 */
const CART_CACHE_KEY = 'mall_cart_cache'
/** 未登录时的本地车，登录后并进服务端并清掉 */
const CART_LOCAL_KEY = 'mall_cart_local'
const CART_TAB_INDEX = 2
const MAX_QUANTITY = 99

type CartKey = Pick<CartItem, 'goodsId' | 'skuId'>

/** 同商品同 SKU 视为一行，本地合并与服务端补齐都按这个口径 */
function keyOf(item: CartKey) {
  return `${item.goodsId}#${item.skuId ?? ''}`
}

/**
 * 登录用户以服务端为真源，本地只缓存上次结果做首屏占位；
 * 未登录时把车存在本地，登录后并进服务端再清本地（见 mergeLocal）。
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

  function loggedIn() {
    return !!getToken()
  }

  function cache(key = CART_CACHE_KEY) {
    uni.setStorageSync(key, items.value)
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

  function setItems(next: CartItem[], key = CART_CACHE_KEY) {
    items.value = next
    cache(key)
    syncBadge()
  }

  /** 未登录：只读本地车 */
  function loadLocal() {
    const cached = uni.getStorageSync(CART_LOCAL_KEY) as CartItem[] | ''
    setItems(Array.isArray(cached) ? cached : [], CART_LOCAL_KEY)
  }

  function load() {
    if (!loggedIn()) {
      loadLocal()
      return Promise.resolve()
    }
    loading.value = true
    return getCartList()
      .then((list) => setItems(list))
      .catch((err) => {
        const cached = uni.getStorageSync(CART_CACHE_KEY) as CartItem[] | ''
        items.value = Array.isArray(cached) ? cached : []
        throw err
      })
      .finally(() => {
        loading.value = false
      })
  }

  function addLocal(item: Pick<CartItem, 'goodsId' | 'skuId' | 'quantity'> & Partial<CartItem>) {
    const key = keyOf(item)
    const exist = items.value.find((i) => keyOf(i) === key)
    if (exist) {
      const max = Math.min(MAX_QUANTITY, exist.stock ?? MAX_QUANTITY)
      exist.quantity = Math.min(max, exist.quantity + item.quantity)
      exist.checked = true
    } else {
      items.value = [
        ...items.value,
        {
          id: `local-${key}`,
          goodsId: item.goodsId,
          skuId: item.skuId,
          name: item.name ?? '',
          cover: item.cover ?? '',
          spec: item.spec,
          price: item.price ?? 0,
          quantity: Math.min(MAX_QUANTITY, item.quantity),
          stock: item.stock,
          checked: true
        }
      ]
    }
    setItems(items.value, CART_LOCAL_KEY)
  }

  async function add(item: Pick<CartItem, 'goodsId' | 'skuId' | 'quantity'> & Partial<CartItem>) {
    if (!loggedIn()) {
      addLocal(item)
      return
    }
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
    if (!loggedIn()) {
      setItems(items.value, CART_LOCAL_KEY)
      return
    }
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
    if (!loggedIn()) {
      setItems(items.value, CART_LOCAL_KEY)
      return
    }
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
    if (!loggedIn()) {
      items.value.forEach((item) => (item.checked = checked))
      setItems(items.value, CART_LOCAL_KEY)
      return
    }
    const targets = items.value.filter((item) => item.checked !== checked)
    await Promise.all(targets.map((item) => updateCartItem(item.id, { checked })))
    items.value.forEach((item) => (item.checked = checked))
    cache()
  }

  async function remove(id: string) {
    if (!loggedIn()) {
      items.value = items.value.filter((item) => item.id !== id)
      setItems(items.value, CART_LOCAL_KEY)
      return
    }
    await removeCartItem(id)
    items.value = items.value.filter((item) => item.id !== id)
    cache()
    syncBadge()
  }

  async function removeMany(ids: string[]) {
    if (!loggedIn()) {
      items.value = items.value.filter((item) => !ids.includes(item.id))
      setItems(items.value, CART_LOCAL_KEY)
      return
    }
    await Promise.all(ids.map((id) => removeCartItem(id)))
    items.value = items.value.filter((item) => !ids.includes(item.id))
    cache()
    syncBadge()
  }

  /**
   * 下单成功后从本地车摘掉已结算商品；服务端那些行由后端在下单时删除，这里不再调接口。
   * 只动 pinia 与缓存，避免把「按 goodsId 反查服务端购物车 id」的活搬到前端。
   */
  function dropSettled(list: CartKey[]) {
    if (!list.length) return
    const keys = new Set(list.map(keyOf))
    const next = items.value.filter((item) => !keys.has(keyOf(item)))
    setItems(next, loggedIn() ? CART_CACHE_KEY : CART_LOCAL_KEY)
  }

  /**
   * 登录后把本地车并进服务端：同款数量取两者较大值，服务端没有的补写一条，完成后清本地。
   */
  async function mergeLocal() {
    const cached = uni.getStorageSync(CART_LOCAL_KEY) as CartItem[] | ''
    const local = Array.isArray(cached) ? cached : []
    await load()
    if (local.length) {
      for (const item of local) {
        const exist = items.value.find((i) => keyOf(i) === keyOf(item))
        if (!exist) {
          await addToCart(item.goodsId, item.quantity, item.skuId).catch(() => void 0)
        } else if (item.quantity > exist.quantity) {
          await updateCartItem(exist.id, { quantity: Math.min(item.quantity, MAX_QUANTITY) }).catch(() => void 0)
        }
      }
      await load()
    }
    uni.removeStorageSync(CART_LOCAL_KEY)
  }

  /** 退出登录时清空展示，避免串号 */
  function clear() {
    setItems([])
    uni.removeStorageSync(CART_CACHE_KEY)
    uni.removeStorageSync(CART_LOCAL_KEY)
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
    loadLocal,
    add,
    updateQuantity,
    toggleChecked,
    toggleAll,
    remove,
    removeMany,
    dropSettled,
    mergeLocal,
    clear,
    syncBadge
  }
})