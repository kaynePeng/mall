/** 后端时间形如 2026-12-04 14:00:00；iOS 不认横杠，统一替换成斜杠再解析 */
export function parseServerTime(value?: string): number {
  if (!value) return 0
  return new Date(value.replace('T', ' ').replace(/-/g, '/').replace(/\.\d+/, '')).getTime()
}

export function splitCountdown(ms: number): { h: string; m: string; s: string } {
  const total = Math.max(0, Math.floor(ms / 1000))
  return {
    h: String(Math.floor(total / 3600)).padStart(2, '0'),
    m: String(Math.floor((total % 3600) / 60)).padStart(2, '0'),
    s: String(total % 60).padStart(2, '0')
  }
}
