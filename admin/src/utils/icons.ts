// 图标注册表：数据库里 icon 字段与页面模板按名字映射到实际组件。
// 图标采用“全量引入”：直接把 @element-plus/icons-vue 整个命名空间对象当映射表，
// 因此无需逐个手写图标名，图标选择器可选全部 300+ 个图标，新增图标零维护。
// 注意：这里只全量引入“图标库”，Element 组件仍由 vite.config 按需自动引入，体积仍可控。
import { h, defineComponent } from 'vue'
import * as ElementPlusIconsVue from '@element-plus/icons-vue'
import SvgIcon from '../components/SvgIcon.vue'

// 名字 -> 组件 的注册表（同时被 resolveIcon 与 IconSelect 使用）
// 直接复用图标库全部导出（PascalCase 键名，如 HomeFilled / Tickets）
export const ELEMENT_ICONS = ElementPlusIconsVue

// 扫描 src/assets/icons/ 下的所有 .svg 文件名（不再取文件内容：渲染交给
// vite-plugin-svg-icons 生成的 SVG Sprite，见 vite.config.ts）。
// 这里只用文件名清单构造「可用 symbolId 集合」，供 resolveIcon 校验与 IconSelect 展示。
const svgModules = import.meta.glob('../assets/icons/**/*.svg', { eager: true })

// 把模块相对路径（如 '../assets/icons/menu/dashboard.svg' 或 '../assets/icons/rocket.svg'）
// 转成与 vite.config.ts 里 createSvgIconsPlugin(symbolId: 'svg-[dir]-[name]') 完全一致的 symbolId：
//   - 平铺：rocket.svg            -> svg-rocket
//   - 一级子目录：menu/dashboard  -> svg-menu-dashboard
// 目录层级同样用 "-" 连接（多级如 ops/dept/tree.svg -> svg-ops-dept-tree），
// 与 vite-plugin-svg-icons 的 [dir] 规则完全一致；建议控制层级，避免 symbolId 过长。
function toSymbolId(modulePath: string): string {
  const m = modulePath.match(/assets\/icons\/(.+)\.svg$/)
  if (!m) return ''
  const parts = m[1].split('/')
  const name = parts.pop()
  const dir = parts.join('-')
  return dir ? `svg-${dir}-${name}` : `svg-${name}`
}

// symbolId -> true 的集合（key 即数据库 icon 字段可用的值，如 svg-rocket / svg-menu-dashboard）
export const CUSTOM_SVG_MAP: Record<string, boolean> = {}
for (const path in svgModules) {
  const id = toSymbolId(path)
  if (id) CUSTOM_SVG_MAP[id] = true
}

// 向后兼容：旧代码里的 ICON_MAP 仍然可用
export const ICON_MAP = ELEMENT_ICONS

// 根据 icon 字段值拿到可渲染组件：
//   - "Setting"      -> Element Plus 图标组件
//   - "svg-rocket"   -> 渲染 SvgIcon(name=...) 的包装组件（use 引用 Sprite 中的 symbol）
export function resolveIcon(name: string) {
  if (!name) return null
  if (name.startsWith('svg-')) {
    if (!CUSTOM_SVG_MAP[name]) return null
    return defineComponent({
      name: 'SvgIcon-' + name,
      render() {
        return h(SvgIcon, { name })
      }
    })
  }
  return ELEMENT_ICONS[name] || null
}
