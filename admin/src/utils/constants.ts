/**
 * 应用品牌：中文名只此一处，改名只改这一行。
 * 侧边栏 Logo、浏览器标签标题都引用下面的派生常量。
 */
export const APP_NAME = '商城管理后台'
/** 侧边栏等窄容器用的短名：由全名去掉末尾「系统」派生，不用单独维护 */
export const APP_NAME_SHORT = APP_NAME.replace(/系统$/, '')
/** 品牌英文副标题（英文名与中文名无法互相推导，改名时一并确认） */
export const APP_NAME_EN = 'Mall Admin'

/** 表格分页可选条数（固定档位） */
export const PAGE_SIZES = [10, 20, 50, 100]

/** 表格默认每页条数 */
export const DEFAULT_PAGE_SIZE = 10
