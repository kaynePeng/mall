import type { PlatformAdapter } from './types'
import { h5Adapter } from './h5'
import { mpWeixinAdapter } from './mp-weixin'

export type PlatformName = 'h5' | 'mp-weixin'

/** UNI_PLATFORM 由 uni-app 编译期注入，配合常量折叠可让另一端实现被摇掉 */
export const PLATFORM = (process.env.UNI_PLATFORM || 'h5') as PlatformName
export const isH5 = PLATFORM === 'h5'

/**
 * 业务层只 import 这个对象，永远不要直接调 uni.login / uni.requestPayment
 */
export const platform: PlatformAdapter = isH5 ? h5Adapter : mpWeixinAdapter

export type { PlatformAdapter, LoginResult, PayRequest, PayParams, ShareOptions } from './types'
