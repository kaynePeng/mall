type AnyApi = (options: Record<string, unknown>) => void

/**
 * 把 uni 的回调式 API 包成 Promise，避免不同平台的类型重载差异
 */
export function uniPromisify<T = unknown>(fn: AnyApi, options: Record<string, unknown> = {}): Promise<T> {
  return new Promise<T>((resolve, reject) => {
    fn({
      ...options,
      success: (res: T) => resolve(res),
      fail: (err: unknown) => reject(err)
    })
  })
}
