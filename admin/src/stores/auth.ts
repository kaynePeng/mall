import { defineStore } from 'pinia'
import { login as apiLogin, getProfile, myMenus, logout as apiLogout } from '../api'

/**
 * 管理端认证与菜单。token 持久化到 localStorage（刷新保持登录），
 * user / menus 只存内存，刷新后由路由守卫重新拉取，避免残留脏值。
 */
export const useAuthStore = defineStore('auth', {
  state: () => ({
    token: localStorage.getItem('app_token') || '',
    user: null as any,
    menus: [] as any[]
  }),
  getters: {
    isLogin: (state) => !!state.token,
    permissions: (state) => state.user?.permissions || [],
    roles: (state) => state.user?.roles || [],
    isAdmin: (state) => state.user?.admin !== false
  },
  actions: {
    /** 权限码来自「账号 → 角色 → 菜单」的 perm 汇总；'*' 表示超级管理员 */
    hasPerm(perm?: string | string[]) {
      if (!perm) return true
      const owned = this.permissions || []
      if (owned.includes('*')) return true
      const need = Array.isArray(perm) ? perm : [perm]
      return need.some((p) => owned.includes(p))
    },
    async login(payload: { username: string; password: string }) {
      const data = await apiLogin(payload)
      this.setToken(data.token)
      this.user = {
        username: data.username,
        realName: data.realName || data.username,
        admin: true,
        permissions: ['*'],
        roles: ['ADMIN']
      }
      return this.user
    },
    setToken(token: string) {
      this.token = token
      localStorage.setItem('app_token', token)
    },
    async refresh() {
      this.user = await getProfile()
      this.user.admin = this.user.admin !== false
      this.user.permissions = this.user.permissions || ['*']
      this.user.roles = this.user.roles || ['ADMIN']
    },
    async loadMenus() {
      this.menus = (await myMenus()) || []
    },
    logout() {
      this.token = ''
      this.user = null
      this.menus = []
      localStorage.removeItem('app_token')
      Promise.resolve(apiLogout()).catch(() => {})
    }
  }
})
