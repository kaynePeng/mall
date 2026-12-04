import type { App, Directive } from 'vue'
import { useAuthStore } from '../stores/auth'

/**
 * v-permission 统一按钮/元素权限指令。
 * 用法：
 *   <el-button v-permission="'mall:goods'">新增商品</el-button>
 *   <el-button v-permission="['mall:goods','mall:banner']">任一权限即显示</el-button>
 * 判断：当前用户（auth store）是否有该权限码；支持单个字符串或数组（数组=任一命中即通过）；
 * 管理员 / 含 '*' 一律放行。无权限的元素在挂载时从 DOM 移除。
 */
const permission: Directive = {
  mounted(el, binding) {
    const auth = useAuthStore()
    const perm = binding.value
    if (perm && !auth.hasPerm(perm)) {
      el.parentNode && el.parentNode.removeChild(el)
    }
  }
}

export default {
  install(app: App) {
    app.directive('permission', permission)
  }
}
