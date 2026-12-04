/**
 * 当前页面路径的可靠来源
 * 在路由守卫（beforeEach 导航目标确定时）与导航完成后（afterEach）由 router 维护，
 * 供 http 拦截器记录审计「来源页面」使用。
 * 说明：不能直接用 router.currentRoute.value.path——菜单加载等请求在 beforeEach 守卫内发出，
 * 此时 currentRoute 仍是导航前的旧路由，会丢失来源页面。
 */
let currentPath = ''

/** 记录当前页面路径（路由守卫/导航完成后调用） */
export function setCurrentPage(path: string): void {
  if (path) currentPath = path
}

/** 取当前页面路径 */
export function getCurrentPage(): string {
  return currentPath
}
