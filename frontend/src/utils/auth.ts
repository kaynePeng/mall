const TOKEN_KEY = 'mall_token'
const USER_KEY = 'mall_user'

export function getToken(): string {
  return (uni.getStorageSync(TOKEN_KEY) as string) || ''
}

export function setToken(token: string) {
  uni.setStorageSync(TOKEN_KEY, token)
}

export function getCachedUser<T>(): T | null {
  const raw = uni.getStorageSync(USER_KEY)
  return raw ? (raw as T) : null
}

export function setCachedUser(user: unknown) {
  uni.setStorageSync(USER_KEY, user)
}

export function clearToken() {
  uni.removeStorageSync(TOKEN_KEY)
  uni.removeStorageSync(USER_KEY)
}

/** 跳转登录页（登录页在主包外的分包里，navigateTo 足够） */
export function goLogin() {
  uni.navigateTo({ url: '/pagesUser/login/index' })
}
