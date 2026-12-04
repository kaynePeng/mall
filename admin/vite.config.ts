import fs from 'node:fs'
import path from 'node:path'
import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'
import { createSvgIconsPlugin } from 'vite-plugin-svg-icons'
import AutoImport from 'unplugin-auto-import/vite'
import Components from 'unplugin-vue-components/vite'
import { ElementPlusResolver } from 'unplugin-vue-components/resolvers'

/*
 * ElementPlusResolver 在转换阶段才注入 element-plus 的样式裸模块，Vite 启动扫描看不到，
 * 首次打开菜单就触发重新预构建 + 整页 reload。解决：从已装的 element-plus 里自动读出这些
 * 样式模块，提前登记进 optimizeDeps.include，升级组件库或新增组件都不会漏。
 */
function elementPlusStyleDeps(): string[] {
  try {
    const dir = path.resolve(process.cwd(), 'node_modules/element-plus/es/components')
    const ids = fs
      .readdirSync(dir, { withFileTypes: true })
      .filter((d) => d.isDirectory() && fs.existsSync(path.join(dir, d.name, 'style', 'css.mjs')))
      .map((d) => `element-plus/es/components/${d.name}/style/css`)
    if (!ids.length) console.warn('[vite] 未找到 element-plus 组件样式模块，切菜单可能重新预构建')
    return ids
  } catch (e) {
    console.warn('[vite] 读取 element-plus 组件样式失败，切换菜单可能触发重新预构建', e)
    return []
  }
}

export default defineConfig({
  plugins: [
    vue(),
    // src/assets/icons/*.svg 打包成 <symbol id="svg-[dir]-[name]">，SvgIcon 用 <use :href="#..."> 引用；
    // id 规则须与库里 icon 字段和 utils/icons.ts 的 toSymbolId 保持一致，目录层级别太深。
    createSvgIconsPlugin({
      iconDirs: [path.resolve(process.cwd(), 'src/assets/icons')],
      symbolId: 'svg-[dir]-[name]'
    }),
    // Element Plus 按需自动引入（组件 + API + 样式，样式仍按组件加载，CSS 体积最小）
    AutoImport({
      resolvers: [ElementPlusResolver()]
    }),
    Components({
      resolvers: [ElementPlusResolver()]
    })
  ],
  optimizeDeps: {
    include: elementPlusStyleDeps()
  },
  server: {
    host: true,
    port: 5175,
    proxy: {
      '/api': {
        target: 'http://127.0.0.1:8081',
        changeOrigin: true
      }
    }
  },
  build: {
    outDir: 'dist',
    chunkSizeWarningLimit: 1500,
    // 稳定的第三方库拆成独立 vendor chunk，长期命中缓存；element-plus 已有按组件拆分，不再合并。
    rollupOptions: {
      output: {
        manualChunks(id) {
          if (!id.includes('node_modules')) return
          const p = id.replace(/\\/g, '/')
          if (/\/node_modules\/(echarts|zrender)\//.test(p)) return 'vendor-echarts'
          if (/\/node_modules\/(vue|vue-router|pinia|@vue)\//.test(p)) return 'vendor-vue'
          if (/\/node_modules\/(axios|dayjs)\//.test(p)) return 'vendor-utils'
          return
        }
      }
    }
  }
})

