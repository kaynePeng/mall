/* ============================================================
   主题系统：预置主题 + 颜色工具
   组件内禁止写死颜色，一律读取 var(--ui-*) 令牌或本主题调色板。
   ============================================================ */

/** 将 #RRGGBB 转为 { r, g, b } */
export function hexToRgb(hex) {
  const h = hex.replace('#', '')
  const v = h.length === 3 ? h.split('').map(c => c + c).join('') : h
  return {
    r: parseInt(v.slice(0, 2), 16),
    g: parseInt(v.slice(2, 4), 16),
    b: parseInt(v.slice(4, 6), 16)
  }
}

function toHex(n) {
  const s = n.toString(16)
  return s.length === 1 ? '0' + s : s
}

/** 将 c1 与 c2 按权重 w (0-1) 混合；w=0 返回 c1，w=1 返回 c2 */
export function mix(c1, c2, w) {
  const a = hexToRgb(c1)
  const b = hexToRgb(c2)
  const r = Math.round(a.r + (b.r - a.r) * w)
  const g = Math.round(a.g + (b.g - a.g) * w)
  const bl = Math.round(a.b + (b.b - a.b) * w)
  return `#${toHex(r)}${toHex(g)}${toHex(bl)}`
}

/** 主色衍生：Element Plus 所需的 light-N 与 dark-2 渐变阶 */
export function derivePrimary(primary) {
  return {
    '--el-color-primary': primary,
    '--el-color-primary-light-3': mix(primary, '#ffffff', 0.3),
    '--el-color-primary-light-5': mix(primary, '#ffffff', 0.5),
    '--el-color-primary-light-7': mix(primary, '#ffffff', 0.7),
    '--el-color-primary-light-8': mix(primary, '#ffffff', 0.8),
    '--el-color-primary-light-9': mix(primary, '#ffffff', 0.9),
    '--el-color-primary-dark-2': mix(primary, '#000000', 0.2),
    '--ui-primary': primary,
    '--ui-primary-weak': mix(primary, '#ffffff', 0.92),
    '--ui-primary-border': mix(primary, '#ffffff', 0.75)
  }
}

/** 语义色衍生（weak = 95% 白的极浅底） */
function deriveSemantic(name, color) {
  return {
    [`--ui-${name}`]: color,
    [`--ui-${name}-weak`]: mix(color, '#ffffff', 0.93),
    [`--el-color-${name === 'cyan' ? 'info' : name}`]: color
  }
}

/* ---- 预置主题 ---- */
export const THEMES = [
  {
    key: 'teal', name: '松石绿', sidebar: 'light',
    primary: '#009688', success: '#10b981', warning: '#d97706',
    danger: '#dc2626', purple: '#8b5cf6', orange: '#ea580c', cyan: '#0891b2'
  },
  {
    key: 'blue', name: '科技蓝', sidebar: 'light',
    primary: '#2563eb', success: '#10b981', warning: '#f59e0b',
    danger: '#ef4444', purple: '#8b5cf6', orange: '#f97316', cyan: '#06b6d4'
  },
  {
    key: 'emerald', name: '翡翠绿', sidebar: 'light',
    primary: '#059669', success: '#10b981', warning: '#d97706',
    danger: '#dc2626', purple: '#8b5cf6', orange: '#ea580c', cyan: '#0891b2'
  },
  {
    key: 'lagoon', name: '孔雀蓝', sidebar: 'light',
    primary: '#0c819f', success: '#10b981', warning: '#f59e0b',
    danger: '#ef4444', purple: '#8b5cf6', orange: '#f97316', cyan: '#06b6d4'
  },
  {
    key: 'dark-blue', name: '深海夜', sidebar: 'dark',
    primary: '#3b82f6', success: '#10b981', warning: '#f59e0b',
    danger: '#ef4444', purple: '#a78bfa', orange: '#fb923c', cyan: '#22d3ee'
  }
]

/** 图表调色板：跟随主题，供 ECharts 的 color 使用（第一个数据系列用主题主色） */
export function chartPalette(p) {
  return [p.primary, p.cyan, p.warning, p.orange, p.purple, p.success, p.danger]
}

/** 根据主题对象构建需要写入 :root 的 CSS 变量集合 */
export function buildThemeVars(theme) {
  const vars = {
    ...derivePrimary(theme.primary),
    ...deriveSemantic('success', theme.success),
    ...deriveSemantic('warning', theme.warning),
    ...deriveSemantic('danger', theme.danger),
    ...deriveSemantic('purple', theme.purple),
    ...deriveSemantic('orange', theme.orange),
    '--ui-cyan': theme.cyan,
    '--ui-cyan-weak': mix(theme.cyan, '#ffffff', 0.93)
  }

  /* 侧栏浅色 / 深色两套变量 */
  if (theme.sidebar === 'dark') {
    Object.assign(vars, {
      '--ui-sidebar-bg': '#0f172a',
      '--ui-sidebar-bg-deep': '#0b1220',
      '--ui-sidebar-text': '#94a3b8',
      '--ui-sidebar-text-active': '#e2e8f0',
      '--ui-sidebar-border': 'rgba(148,163,184,0.12)',
      '--ui-sidebar-hover': 'rgba(148,163,184,0.08)',
      '--ui-sidebar-active-bg': mix(theme.primary, '#0f172a', 0.28),
      '--ui-sidebar-active-text': '#ffffff',
      '--ui-sidebar-logo-text': '#f1f5f9',
      '--ui-sidebar-logo-sub': '#64748b',
      '--ui-sidebar-logo-mark-bg': mix(theme.primary, '#0f172a', 0.28)
    })
  } else {
    Object.assign(vars, {
      '--ui-sidebar-bg': '#ffffff',
      '--ui-sidebar-bg-deep': '#f8fafc',
      '--ui-sidebar-text': '#475569',
      '--ui-sidebar-text-active': vars['--ui-primary'],
      '--ui-sidebar-border': '#e5e9f0',
      '--ui-sidebar-hover': '#f5f7fa',
      '--ui-sidebar-active-bg': vars['--ui-primary-weak'],
      '--ui-sidebar-active-text': vars['--ui-primary'],
      '--ui-sidebar-logo-text': '#0f172a',
      '--ui-sidebar-logo-sub': '#94a3b8',
      '--ui-sidebar-logo-mark-bg': vars['--ui-primary-weak']
    })
  }

  return vars
}
