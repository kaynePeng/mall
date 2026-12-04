import { createRouter, createWebHistory, type RouteRecordRaw } from 'vue-router'
import { useAuthStore } from '../stores/auth'
import { setCurrentPage } from '../utils/currentPage'

/**
 * 动态路由方案：菜单驱动的路由
 * - 固定路由只保留：登录页 / 主布局 / 非菜单功能页（个人中心等）
 * - 菜单叶子节点由 sys_menu 驱动：用 component 字段（相对 src/views 的路径）懒加载生成子路由
 * - 在菜单管理里新增/修改叶子菜单并填「组件地址」后，无需改动本文件即可获得路由
 */

// 全量扫描 views 下的组件，供菜单 component 路径解析
const viewModules = import.meta.glob('../views/**/*.vue')

// 业务功能页（详情/新建/编辑/个人中心等）一般由 sys_menus 驱动：
// 可见页进侧边栏，隐藏页（visible=0）不进侧边栏但同样注册动态路由。
// 例外是「只能从列表点进去的纯详情页」——库里不建菜单，直接在这里静态注册，避免菜单树里出现无用条目。
const staticChildren: Array<{ path: string; name: string; component: () => Promise<unknown>; meta?: Record<string, unknown> }> = [
  {
    path: '/system/log/auditDetail',
    name: 'auditDetail',
    component: () => import('../views/system/log/AuditDetail.vue'),
    meta: { perm: 'system:audit:view', title: '操作详情' }
  }
]

// 已作为静态子路由注册的路径，动态菜单注册时跳过，避免与参数路由冲突/重复注册
const STATIC_PATHS = new Set(staticChildren.map((c) => c.path))

const routes: RouteRecordRaw[] = [
  { path: '/login', name: 'login', component: () => import('../views/auth/Login.vue') },
  // 错误页（顶层独立页，无需主布局）
  { path: '/401', name: 'forbidden', component: () => import('../views/error/401.vue') },
  { path: '/404', name: 'not-found', component: () => import('../views/error/404.vue') },
  {
    path: '/',
    name: 'layout',
    component: () => import('../layout/MainLayout.vue'),
    children: staticChildren
  },
  // 未知路径兜底：直接渲染 404 组件（不 redirect）。
  // ⚠️ 必须不用 redirect：若写成 redirect:'/404'，未注册路径会在匹配阶段被直接改成 /404，
  // 守卫收到的是 /404 而非原始菜单路径，导致“登录/刷新时动态路由未注册”的菜单页被误判成 404。
  { path: '/:pathMatch(.*)*', name: 'catch-all', component: () => import('../views/error/404.vue') }
]

const router = createRouter({
  history: createWebHistory(),
  routes
})

/* ---------------- 菜单 → 动态路由 ---------------- */

let dynamicRegistered = false
const addedNames = new Set<string>()

/** 把菜单 component 路径解析为 views 下的懒加载组件
 *  支持两种写法：`system/adminMenu/index`（推荐，功能目录 + index.vue）
 *  与 `system/adminMenu`（自动兜底到该目录下的 index.vue） */
function resolveComponent(comp) {
  if (!comp) return null
  let key = comp.trim()
  if (!key) return null
  if (!key.startsWith('../')) key = '../views/' + key.replace(/^\/+/, '')
  if (!key.endsWith('.vue')) key += '.vue'
  return viewModules[key] || viewModules[key.replace(/\.vue$/, '') + '/index.vue'] || null
}

/** 取菜单树中第一个可见叶子节点的路由地址（兜底首页）；隐藏页(visible=0)不作为首页入口 */
function firstLeafPath(menus) {
  for (const m of menus || []) {
    if (m.visible === 0) continue
    if (m.children && m.children.length) {
      const r = firstLeafPath(m.children)
      if (r) return r
    }
    if (m.path) return m.path
  }
  return '/'
}

/** 清空已注册的动态菜单路由（登出/换用户时调用） */
function clearDynamicRoutes() {
  addedNames.forEach((n) => {
    if (router.hasRoute(n)) router.removeRoute(n)
  })
  addedNames.clear()
  dynamicRegistered = false
}

/** 拆分菜单路由地址里的查询串：`/x?k=v` → 路由只注册 `/x`，查询串由侧栏跳转时携带
 *  说明：vue-router 的 path 语法里 `?` 是“前一段可选”而不是查询分隔符，
 *  带 `?` 的字符串直接注册会编译成匹配不上的规则（表现为 404），必须先拆开。 */
function splitMenuPath(raw) {
  const s = (raw || '').trim()
  const i = s.indexOf('?')
  return i < 0 ? { path: s, query: '' } : { path: s.slice(0, i), query: s.slice(i + 1) }
}

/** 在菜单树中按完整路由地址（含查询串）查找节点，用于多入口菜单的按入口权限校验 */
function findMenuByFullPath(path, nodes) {
  for (const n of nodes || []) {
    if (n.path === path) return n
    if (n.children && n.children.length) {
      const hit = findMenuByFullPath(path, n.children)
      if (hit) return hit
    }
  }
  return null
}

/** 依据菜单树注册动态子路由（挂到主布局 layout 下） */
export function registerMenuRoutes(menus) {
  clearDynamicRoutes()
  // 同一个路由地址被多条菜单复用（靠查询串区分入口）时只注册一次，避免重复 path 导致匹配歧义
  const registeredBase = new Set()
  const walk = (list) => {
    for (const m of list) {
      // 只要配置了组件地址就注册路由（无论是否为父节点、是否 visible=0 隐藏页）：
      // 像 /system 这类“既有页面又有子菜单”的节点也必须注册，否则刷新/直达会 404。
      // 去掉前导斜杠后与 STATIC_PATHS 比对，避免已作为静态子路由注册的路径被重复注册
      //（重复注册 name/路径冲突会中断本次菜单注册）。
      const basePath = splitMenuPath(m.path).path
      const rel = basePath.replace(/^\/+/, '')
      if (basePath && !STATIC_PATHS.has(rel) && !registeredBase.has(basePath)) {
        const component = resolveComponent(m.component)
        if (component) {
          try {
            router.addRoute('layout', {
              path: basePath,
              name: 'menu-' + m.id,
              component,
              meta: { perm: m.perm || null, title: m.name, menuId: m.id, bare: !!m.bare }
            })
            addedNames.add('menu-' + m.id)
            registeredBase.add(basePath)
          } catch (e) {
            // 单个菜单注册失败不影响其它菜单（尤其首页），避免整体动态路由注册中断
            console.warn('[route] 跳过菜单注册', m.path, e)
          }
        }
      }
      if (m.children && m.children.length) walk(m.children)
    }
  }
  walk(menus)
  dynamicRegistered = true
}

export function resetDynamicRoutes() {
  clearDynamicRoutes()
}

router.beforeEach(async (to) => {
  // 导航目标确定后即记录当前页面，供守卫内发出的请求（如菜单加载）带上来源页面
  setCurrentPage(to.fullPath)
  const auth = useAuthStore()
  if (to.path === '/login') {
    clearDynamicRoutes() // 回登录页时清掉上一个登录用户的动态路由
    return auth.isLogin ? '/' : true
  }
  // 错误页 401/404 独立展示，无需登录
  if (to.path === '/401' || to.path === '/404') return true
  if (!auth.isLogin) return '/login'
  // 首次进入：确保用户信息与菜单已加载并注册动态路由（user/menus 仅存内存，刷新后重新拉取最新）
  if (!dynamicRegistered) {
    if (!auth.user) await auth.refresh()
    if (!auth.menus.length) await auth.loadMenus()
    registerMenuRoutes(auth.menus)
    // 登录/刷新直达菜单页时，目标在动态路由注册前会先被兜底(catch-all)命中；
    // 注册后若能重新解析到具体路由，则 replace 重新导航，避免被误判为 404。
    if (to.name === 'catch-all') {
      const re = router.resolve({ path: to.path, query: to.query, hash: to.hash })
      if (re.matched.length > 0 && re.name !== 'catch-all' && re.name !== 'not-found') {
        return { path: to.path, query: to.query, hash: to.hash, replace: true }
      }
    }
  }
  // 根路径：重定向到第一个可见叶子菜单。
  // 一个可见菜单都没有（新账号没授权、菜单全 visible=0）时 firstLeafPath 返回 '/'，
  // 直接返回它会再次进入本守卫、再次返回 '/'，形成无限重定向（生产环境没有 30 次保护会一直卡住），
  // 所以这里落到 /401 终止。
  if (to.path === '/') {
    const home = firstLeafPath(auth.menus)
    return home === to.path ? '/401' : { path: home }
  }
  // 无权限：跳转 401 无权限页。同一路由地址可能配了多条菜单入口（查询串不同、权限码不同），
  // 入口自己的 perm 优先于注册路由的 meta
  const entry = findMenuByFullPath(to.fullPath, auth.menus)
  const needPerm = (entry && entry.perm) || to.meta?.perm
  if (needPerm && !auth.hasPerm(needPerm)) {
    return { path: '/401', replace: true }
  }
  return true
})

// 导航完成后同步当前页面，供审计来源页面记录
router.afterEach((to) => {
  setCurrentPage(to.fullPath)
})

export default router
