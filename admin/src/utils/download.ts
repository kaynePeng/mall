/**
 * 保存后端导出的二进制文件。request 拦截器已解包 Result，二进制响应没有 code 字段会原样返回 Blob。
 * shortcut: 文件名在调用方按“前缀_日期.xlsx”拼，不解析 Content-Disposition；后端改命名规则时要同步。
 */
export async function saveExcel(blob: Blob, basename: string) {
  // 后端出错时返回的是 JSON（HTTP 200 + 非 0 code），避免把错误信息当表格存下来
  if (blob.type.includes('application/json')) {
    const body = JSON.parse(await blob.text()) as { message?: string }
    throw new Error(body.message || '导出失败')
  }
  const today = new Date().toISOString().slice(0, 10)
  const link = document.createElement('a')
  link.href = URL.createObjectURL(blob)
  link.download = `${basename}_${today}.xlsx`
  link.click()
  URL.revokeObjectURL(link.href)
}