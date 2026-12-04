/**
 * JS 侧可用的品牌色常量。
 *
 * 为什么还要一份：uni.scss 的变量只能进样式，组件属性（如 <switch color>、NavBar 的 bg/color）
 * 需要字符串色值，pages.json 的 tabBar 也必须写字面量。这三处无法读取 SCSS 变量，
 * 所以统一在这里收口，改主色时与 src/uni.scss 的 $brand-color 一起改。
 */
export const BRAND_COLOR = '#ff327e'
export const BRAND_COLOR_DEEP = '#c2145a'
export const TEXT_PRIMARY = '#262426'
export const TEXT_SECONDARY = '#5c5a58'
export const TEXT_PLACEHOLDER = '#8a8a8a'
export const BG_CARD = '#ffffff'
export const ACCENT_COLOR = '#b45309'
