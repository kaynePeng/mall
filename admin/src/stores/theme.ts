import { defineStore } from 'pinia'
import { THEMES, buildThemeVars } from '../utils/theme'

const STORAGE_KEY = 'ui_theme'

function applyVars(vars) {
  const root = document.documentElement
  Object.entries(vars).forEach(([k, v]) => root.style.setProperty(k, String(v)))
}

export const useThemeStore = defineStore('theme', {
  state: () => ({
    key: localStorage.getItem(STORAGE_KEY) || 'teal',
    list: THEMES
  }),
  getters: {
    current(state) {
      return state.list.find(t => t.key === state.key) || state.list[0]
    },
    /** 当前主题调色板（供 ECharts 等运行时读取；中性灰阶/网格/边框色不在主题内，由使用方自行定义） */
    palette() {
      const t = this.current
      return {
        primary: t.primary, success: t.success, warning: t.warning,
        danger: t.danger, purple: t.purple, orange: t.orange, cyan: t.cyan,
        sidebar: t.sidebar
      }
    }
  },
  actions: {
    /** 应用指定主题到 :root（刷新后由 init 恢复） */
    setTheme(key) {
      const theme = this.list.find(t => t.key === key)
      if (!theme) return
      this.key = key
      document.documentElement.setAttribute('data-theme', key)
      applyVars(buildThemeVars(theme))
      localStorage.setItem(STORAGE_KEY, key)
    },
    /** 应用启动时初始化（避免首屏闪默认色） */
    init() {
      const theme = this.list.find(t => t.key === this.key) || this.list[0]
      document.documentElement.setAttribute('data-theme', theme.key)
      applyVars(buildThemeVars(theme))
    }
  }
})
