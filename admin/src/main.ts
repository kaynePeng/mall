import { createApp } from 'vue'
import { useAuthStore } from './stores/auth'
import { useThemeStore } from './stores/theme'
import { createPinia } from 'pinia'
// Element Plus 组件与样式都按需引入（见 vite.config.ts）。
// message / message-box 是程序化调用（ElMessage / ElMessageBox），不在模板里，需在此补样式。
import 'element-plus/es/components/message/style/css'
import 'element-plus/es/components/message-box/style/css'
// 注册 SVG Sprite：把 vite-plugin-svg-icons 生成的 <symbol> 集合注入 document.body，
// 供 SvgIcon 组件用 <use :href="#svg-xxx"> 引用（必须在组件使用前注册一次）。
import 'virtual:svg-icons-register'
import './styles/design-system.css'
import './styles/table-layout.css'
import App from './App.vue'
import router from './router'
import { ELEMENT_ICONS } from './utils/icons'
import permission from './directives/permission'
import { APP_NAME } from './utils/constants'

/* 浏览器标签标题只认常量，改名不用再动 index.html */
document.title = APP_NAME

const app = createApp(App)

app.use(createPinia())

/* 全局权限指令：v-permission="'权限码'" 控制元素显隐 */
app.use(permission)

/* 应用启动前先应用已保存的主题，避免颜色闪烁 */
const themeStore = useThemeStore()
themeStore.init()

app.use(router)

/* 全局注册注册表内的图标（icons.ts 显式 import 的按需集合），
   使模板里直接 <IconName/> 也能解析（此前靠全量注册，现只注册实际用到的图标） */
for (const [key, component] of Object.entries(ELEMENT_ICONS)) {
  app.component(key, component)
}

app.mount('#app')
