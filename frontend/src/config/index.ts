/**
 * 全局环境配置
 * 注意：这里不能 import platform，避免 platform -> request -> config 的循环依赖
 */
const PLATFORM_NAME = process.env.UNI_PLATFORM || 'h5'
const IS_H5 = PLATFORM_NAME === 'h5'

export const BASE_URL = IS_H5
  ? import.meta.env.VITE_H5_API_BASE || '/api'
  : import.meta.env.VITE_API_BASE || ''

export const TIMEOUT = 15000
export const APP_NAME = '康康集市'
