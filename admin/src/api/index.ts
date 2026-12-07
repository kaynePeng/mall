import http from './http'

/* ---------- 认证 ---------- */
export const login = (data) => http.post('/admin/auth/login', data)
export const getProfile = () => http.get('/admin/auth/profile')
/** 管理端无 refresh cookie，登出只需清前端 token */
export const logout = () => Promise.resolve()
export const changePassword = (data) => http.post('/admin/profile/password', data)

/* ---------- 菜单 ---------- */
/**
 * 管理端菜单：后端返回 {id,parentId,title,path,component,icon,children}，
 * 这里映射成前端菜单树用的 name / visible / perm。
 */
export const myMenus = () =>
  http.get('/admin/menus').then((list) => {
    const map = (nodes) =>
      (nodes || []).map((n) => ({
        id: n.id,
        parentId: n.parentId,
        name: n.title,
        path: n.path,
        component: n.component,
        icon: n.icon,
        visible: 1,
        perm: null,
        children: map(n.children)
      }))
    return map(list)
  })

/* ---------- 操作审计（platform: admin 后台 / mall 小程序与H5，空=两端） ---------- */
export const listAudits = (params) => http.get('/admin/audits', { params })
export const getAudit = (id) => http.get(`/admin/audits/${id}`)
export const cleanAudits = () => http.delete('/admin/audits/clean')

/* ---------- 登录日志 ---------- */
export const listLoginLogs = (params) => http.get('/admin/login-logs', { params })
export const getLoginLogBoard = (platform?: string) => http.get('/admin/login-logs/board', { params: { platform } })

/* ---------- 系统管理：角色与权限（sys_roles / sys_role_menus） ---------- */
export const adminRoleList = (onlyEnabled = false) => http.get('/admin/roles', { params: { onlyEnabled } })
export const adminRoleCreate = (data) => http.post('/admin/roles', data)
export const adminRoleUpdate = (id: number, data) => http.put(`/admin/roles/${id}`, data)
export const adminRoleDelete = (id: number) => http.delete(`/admin/roles/${id}`)
export const adminRoleMenus = (id: number) => http.get(`/admin/roles/${id}/menus`)
export const adminRoleMenusSave = (id: number, menuIds: number[]) => http.put(`/admin/roles/${id}/menus`, { menuIds })

/* ---------- 系统管理：管理员账号（sys_admins 表） ---------- */
export const adminAccountList = (params) => http.get('/admin/accounts', { params })
export const adminAccountCreate = (data) => http.post('/admin/accounts', data)
export const adminAccountUpdate = (id: number, data) => http.put(`/admin/accounts/${id}`, data)
export const adminAccountDelete = (id: number) => http.delete(`/admin/accounts/${id}`)

/* ---------- 系统管理：菜单（sys_menus 表） ---------- */
/** 全部菜单树（含停用项），菜单管理页用；侧栏/路由仍走 myMenus（只含启用项） */
export const adminMenuTreeAll = () => http.get('/admin/menus/tree')
export const adminMenuCreate = (data) => http.post('/admin/menus', data)
export const adminMenuUpdate = (id: number, data) => http.put(`/admin/menus/${id}`, data)
export const adminMenuDelete = (id: number) => http.delete(`/admin/menus/${id}`)

/* ---------- 商城管理：商品 / 分类 / 轮播 / 素材上传（mall-admin-server） ---------- */
export const adminGoodsList = (params) => http.get('/admin/goods/list', { params })
export const adminGoodsDetail = (id) => http.get(`/admin/goods/${id}`)
export const adminGoodsSave = (data) => http.post('/admin/goods', data)
export const adminGoodsStatus = (id, status) => http.put(`/admin/goods/${id}/status`, null, { params: { status } })
export const adminGoodsDelete = (id) => http.delete(`/admin/goods/${id}`)
export const adminCategoryList = () => http.get('/admin/category/list')
export const adminCategorySave = (data) => http.post('/admin/category', data)
export const adminCategoryStatus = (id, status) => http.put(`/admin/category/${id}/status`, null, { params: { status } })
export const adminCategoryDelete = (id) => http.delete(`/admin/category/${id}`)
export const adminBannerList = () => http.get('/admin/banner/list')
export const adminBannerSave = (data) => http.post('/admin/banner', data)
export const adminBannerStatus = (id, status) => http.put(`/admin/banner/${id}/status`, null, { params: { status } })
export const adminBannerDelete = (id) => http.delete(`/admin/banner/${id}`)
export const adminUpload = (file) => {
  const form = new FormData()
  form.append('file', file)
  return http.post('/admin/upload', form)
}

/* ---------- 商城管理：订单 / 售后 ---------- */
export const adminOrderList = (params) => http.get('/admin/orders', { params })
export const adminOrderExport = (params) => http.get<Blob>('/admin/orders/export', { params, responseType: 'blob' })
export const adminOrderDetail = (id) => http.get(`/admin/orders/${id}`)
export const adminOrderShip = (id, data) => http.put(`/admin/orders/${id}/ship`, data)
export const adminOrderClose = (id) => http.put(`/admin/orders/${id}/close`)
export const adminOrderRemark = (id, data) => http.put(`/admin/orders/${id}/remark`, data)
/** 物流轨迹：只读缓存；refresh 会强制回源一次，受每日配额约束 */
export const adminOrderTraces = (id) => http.get(`/admin/orders/${id}/traces`)
export const adminOrderRefreshTraces = (id) => http.post(`/admin/orders/${id}/traces/refresh`)

/* ---------- 商城管理：会员 / 优惠券 / 评价 / 看板 ---------- */
export const adminMemberList = (params) => http.get('/admin/members', { params })
export const adminMemberExport = (params) => http.get<Blob>('/admin/members/export', { params, responseType: 'blob' })
export const adminMemberStatus = (id, status) => http.put(`/admin/members/${id}/status`, null, { params: { status } })

/* 会员等级规则 */
export const adminMemberLevelList = () => http.get('/admin/member-levels')
export const adminMemberLevelSave = (id, data) => http.put(`/admin/member-levels/${id}`, data)

/* 付费会员 */
export const adminMemberPlanList = () => http.get('/admin/member-plans')
export const adminMemberPlanSave = (id, data) => http.put(`/admin/member-plans/${id}`, data)
export const adminMemberSubscriptionList = (params) => http.get('/admin/member-subscriptions', { params })
export const adminMemberSubscriptionRevenue = () => http.get('/admin/member-subscriptions/revenue')

export const adminCouponList = () => http.get('/admin/coupons')
export const adminCouponSave = (data) => http.post('/admin/coupons', data)
export const adminCouponStatus = (id, status) => http.put(`/admin/coupons/${id}/status`, null, { params: { status } })
export const adminCouponDelete = (id) => http.delete(`/admin/coupons/${id}`)
export const adminCouponIssue = (id, data = {}) => http.post(`/admin/coupons/${id}/issue`, data)

/* ---------- 商城管理：秒杀 ---------- */
export const adminSeckillList = () => http.get('/admin/seckills')
export const adminSeckillSave = (data) => http.post('/admin/seckills', data)
export const adminSeckillStatus = (id, status) => http.put(`/admin/seckills/${id}/status`, null, { params: { status } })
export const adminSeckillDelete = (id) => http.delete(`/admin/seckills/${id}`)

export const adminReviewList = (params) => http.get('/admin/reviews', { params })
export const adminReviewStatus = (id, status) => http.put(`/admin/reviews/${id}/status`, null, { params: { status } })
export const adminReviewReply = (id, reply) => http.put(`/admin/reviews/${id}/reply`, { reply })
export const adminReviewDelete = (id) => http.delete(`/admin/reviews/${id}`)

export const adminDashboard = () => http.get('/admin/dashboard')

export const adminAfterSaleList = (params) => http.get('/admin/after-sales', { params })
export const adminAfterSaleExport = (params) => http.get<Blob>('/admin/after-sales/export', { params, responseType: 'blob' })
export const adminAfterSaleDetail = (id) => http.get(`/admin/after-sales/${id}`)
export const adminAfterSaleAction = (id, action, data) => http.post(`/admin/after-sales/${id}/${action}`, data || {})
