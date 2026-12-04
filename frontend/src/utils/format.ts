/** 金额统一用「分」传输，展示时再转元 */
export function fenToYuan(fen: number): string {
  return (fen / 100).toFixed(2)
}

export function splitPrice(fen: number): { integer: string; decimal: string } {
  const value = fenToYuan(fen)
  const [integer, decimal] = value.split('.')
  return { integer, decimal }
}

export function yuanToFen(yuan: string | number): number {
  return Math.round(Number(yuan) * 100)
}

export function formatSales(sales: number): string {
  if (sales >= 10000) return `${(sales / 10000).toFixed(1)}万`
  return String(sales)
}
