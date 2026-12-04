import { defineConfig } from 'vite'
import uni from '@dcloudio/vite-plugin-uni'

// H5 开发时把 /api 代理到本地后端（后端接口本身带 /api 前缀，所以不做 rewrite），
// 小程序端直接走 .env 里的完整域名。
export default defineConfig({
  plugins: [uni()],
  server: {
    port: 5174,
    strictPort: true,
    proxy: {
      '/api': {
        target: 'http://127.0.0.1:8080',
        changeOrigin: true
      }
    }
  }
})
