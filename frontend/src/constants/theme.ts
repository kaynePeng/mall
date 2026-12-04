/**
 * JS 侧可用的品牌色常量。
 *
 * 为什么还要一份：uni.scss 的变量只能进样式，组件属性（如 <switch color>、NavBar 的 bg/color）
 * 需要字符串色值，pages.json 的 tabBar 也必须写字面量。这三处无法读取 SCSS 变量，
 * 所以统一在这里收口，改主色时与 src/uni.scss 的 $brand-color 一起改。
 */
export const BRAND_COLOR = '#ff327e'
export const BRAND_COLOR_DEEP = '#e01f6b'
export const TEXT_PRIMARY = '#333333'
export const TEXT_SECONDARY = '#666666'
export const TEXT_PLACEHOLDER = '#999999'
export const BG_CARD = '#ffffff'
export const ACCENT_COLOR = '#ffa200'
