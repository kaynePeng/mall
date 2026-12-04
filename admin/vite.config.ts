import fs from 'node:fs'
import path from 'node:path'
import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'
import { createSvgIconsPlugin } from 'vite-plugin-svg-icons'
import AutoImport from 'unplugin-auto-import/vite'
import Components from 'unplugin-vue-components/vite'
import { ElementPlusResolver } from 'unplugin-vue-components/resolvers'

/*
 * 「每个菜单第一次点开都卡 + 页面刷一下（像按了 F5）」的根因：
 * ElementPlusResolver 会按组件注入 `element-plus/es/components/<组件>/style/css` 这类裸模块导入，
 * 且是在 unplugin 的「转换阶段」才生成的 —— Vite 启动时的依赖预构建扫描看不到它们。
 * 于是每首次打开一个菜单，Vite 才按需发现一批新依赖 → 重新预构建 →
 * 终端打印「✨ optimized dependencies changed. reloading」并整页重载（预构建 1~2s + 整站重载）。
 *
 * 解法：把这些「插件注入、扫描器看不见」的样式模块显式登记进 optimizeDeps.include，
 * 启动时一并预构建；运行期不再出现新依赖，切菜单既不重新预构建、也不重载。
 * 列表从已安装的 element-plus 包里读出来生成（118 个组件样式模块），
 * 不手写、不用维护：升级 element-plus 或页面用到新组件都不会漏。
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
    /*
     * 自定义 SVG 图标（src/assets/icons/*.svg）→ SVG Sprite。
     * 构建时把每个 svg 转成 <symbol id="svg-[dir]-[name]"> 并注入 document.body，
     * 运行时由 SvgIcon 组件用 <use :href="#svg-xxx"> 按需引用（symbol 只存一份，复用/性能最优）。
     * symbolId 与数据库 icon 字段存的值（如 svg-rocket、svg-menu-dashboard）保持一致。
     * 目录层级会被 "-" 连接（多级如 ops/dept/tree.svg -> svg-ops-dept-tree），
     * 与 utils/icons.ts 的 toSymbolId 规则一致；建议控制层级，避免 id 过长。
     */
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
    // 内网穿透（花生壳等）用外部域名访问时，Vite 会做 Host 校验并返回
    // "Blocked request. This host is not allowed."（防 DNS rebinding，不是代码问题）。
    // 这里放行当前穿透域名；换域名时同步改这一行，想放行整段子域可写 '.vicp.fun'。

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
    /*
     * 产物分隔：把「不随业务改动」的大依赖拆成独立 vendor chunk，让它长期命中浏览器缓存，
     * 业务代码（views / components）每次发版只换自己的 hash，用户不用重下整个 vendor。
     * 规则按「谁大、谁稳定、谁按需」来切，不按 node_modules 一刀切：
     *  - echarts + zrender：只在图表页用，单独切出去后首页不再被它拖累（约 1MB）
     *  - vue / vue-router / pinia：全站骨架，版本一变就该整体失效
     *  - axios / dayjs：工具库，改动极少
     * element-plus 故意不并成一个大 chunk：ElementPlusResolver 按组件注入样式与组件，
     * Rollup 已经按 el-xxx 自动拆成小 chunk，按页面需要加载；强行合并会让首屏多下几百 KB。
     */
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

