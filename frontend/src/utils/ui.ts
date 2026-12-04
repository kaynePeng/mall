export function toast(title: string, icon: 'none' | 'success' | 'error' = 'none') {
  uni.showToast({ title, icon, duration: 2000 })
}

export function showLoading(title = '加载中') {
  uni.showLoading({ title, mask: true })
}

export function hideLoading() {
  uni.hideLoading()
}

export function confirm(content: string, title = '提示'): Promise<boolean> {
  return new Promise((resolve) => {
    uni.showModal({
      title,
      content,
      success: (res) => resolve(!!res.confirm),
      fail: () => resolve(false)
    })
  })
}

/** 从当前页面或 URL 里取查询参数（H5 授权回跳时用） */
export function getQuery(name: string): string {
  // #ifdef H5
  const search = window.location.search || window.location.hash.split('?')[1] || ''
  const params = new URLSearchParams(search)
  return params.get(name) || ''
  // #endif
  // #ifndef H5
  const pages = getCurrentPages()
  const page = pages[pages.length - 1] as unknown as { options?: Record<string, string> }
  return page?.options?.[name] || ''
  // #endif
}

export function navigate(url: string, type: 'navigate' | 'redirect' | 'switchTab' | 'reLaunch' = 'navigate') {
  const map: Record<string, (options: { url: string }) => void> = {
    navigate: uni.navigateTo,
    redirect: uni.redirectTo,
    switchTab: uni.switchTab,
    reLaunch: uni.reLaunch
  }
  map[type]({ url })
}
