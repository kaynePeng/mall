import { computed, ref } from 'vue'
import { defineStore } from 'pinia'
import { platform } from '@/platform'
import { clearToken, getCachedUser, getToken, setCachedUser, setToken } from '@/utils/auth'
import { getProfile } from '@/api/user'
import { useCartStore } from '@/stores/cart'
import type { UserProfile } from '@/api/types'

export const useUserStore = defineStore('user', () => {
  const token = ref('')
  const profile = ref<UserProfile | null>(null)

  const isLogin = computed(() => !!token.value)
  const nickname = computed(() => profile.value?.nickname || '未登录')

  /** App onLaunch 时从本地恢复登录态 */
  function restore() {
    token.value = getToken()
    profile.value = getCachedUser<UserProfile>()
  }

  async function login() {
    const res = await platform.login()
    token.value = res.token
    setToken(res.token)
    await fetchProfile()
    await mergeGuestCart()
  }

  async function loginWithToken(nextToken: string) {
    token.value = nextToken
    setToken(nextToken)
    await fetchProfile()
    await mergeGuestCart()
  }

  /** 登录后把未登录期间的本地购物车并进服务端 */
  async function mergeGuestCart() {
    await useCartStore().mergeLocal().catch(() => void 0)
  }

  async function fetchProfile() {
    if (!token.value) return
    const data = await getProfile()
    profile.value = data
    setCachedUser(data)
  }

  function logout() {
    token.value = ''
    profile.value = null
    clearToken()
    uni.reLaunch({ url: '/pages/home/index' })
  }

  return { token, profile, isLogin, nickname, restore, login, loginWithToken, fetchProfile, logout }
})
