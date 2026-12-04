<template>
  <el-container class="layout" :class="{ bare: isBare }">
    <!-- ===== 左侧固定深色侧边栏（bare 模式下隐藏，适用于大屏/对外填写/独立展示页） ===== -->
    <el-aside v-if="!isBare" :width="isCollapse ? '64px' : '228px'" class="aside" :class="{ collapsed: isCollapse }">
      <div class="logo">
        <div class="logo-mark">
          <SvgIcon class="logo-mark-icon" name="svg-brand-sys-logo"
                   width="100%" height="100%" color="var(--ui-primary)" />
        </div>
        <div class="logo-text" v-show="!isCollapse">
          <b>{{ APP_NAME_SHORT }}</b>
          <span>{{ APP_NAME_EN }}</span>
        </div>
      </div>
      <el-scrollbar class="menu-scroll">
        <el-menu
          :key="menuResetKey"
          :default-active="activeMenu"
          class="menu"
          background-color="transparent"
          :collapse="isCollapse"
          :collapse-transition="false"
          @select="onMenuSelect"
        >
          <SidebarMenu :items="auth.menus" :collapsed="isCollapse" :active-parent-id="activeParentId" />
        </el-menu>
      </el-scrollbar>
    </el-aside>

    <!-- ===== 右侧主内容区 ===== -->
    <el-container class="right">
      <!-- 顶部导航（bare 模式下隐藏） -->
      <el-header v-if="!isBare" class="header">
        <div class="header-left">
          <!-- 侧栏折叠/展开 -->
          <el-tooltip :content="isCollapse ? '展开菜单' : '收起菜单'" placement="bottom">
            <el-button circle text class="icon-btn collapse-btn" @click="toggleCollapse">
              <el-icon :size="18"><component :is="isCollapse ? Expand : Fold" /></el-icon>
            </el-button>
          </el-tooltip>
          <el-breadcrumb class="crumb">
            <template #separator><el-icon class="sep-ico"><CaretRight /></el-icon></template>
            <el-breadcrumb-item :to="{ path: '/' }" class="crumb-item">
              <el-icon class="home-ico"><HomeFilled /></el-icon>
              <span>首页</span>
            </el-breadcrumb-item>
            <el-breadcrumb-item v-for="(c, i) in crumbs" :key="i"
                                 :to="i < crumbs.length - 1 && c.path ? { path: c.path } : undefined"
                                 class="crumb-item">
              <el-icon class="crumb-ico" v-if="c.icon"><component :is="c.icon" /></el-icon>
              <span :class="{ current: i === crumbs.length - 1 }">{{ c.title }}</span>
            </el-breadcrumb-item>
          </el-breadcrumb>
        </div>

        <div class="header-right">
          <!-- 主题切换 -->
          <el-tooltip content="切换主题风格" placement="bottom">
            <el-dropdown trigger="click" @command="themeStore.setTheme">
              <el-button circle text class="icon-btn">
                <el-icon :size="18"><Brush /></el-icon>
              </el-button>
              <template #dropdown>
                <el-dropdown-menu class="theme-menu">
                  <el-dropdown-item v-for="t in themeStore.list" :key="t.key" :command="t.key">
                    <span class="theme-swatch">
                      <span class="dot" :style="{ background: t.primary }" />
                      <span>{{ t.name }}</span>
                      <el-icon v-if="t.key === themeStore.key" class="check"><Check /></el-icon>
                    </span>
                  </el-dropdown-item>
                </el-dropdown-menu>
              </template>
            </el-dropdown>
          </el-tooltip>
          <!-- 全屏切换 -->
          <el-tooltip :content="isFullscreen ? '退出全屏' : '进入全屏'" placement="bottom">
            <el-button circle text class="icon-btn" @click="toggleFullscreen">
              <el-icon :size="18"><component :is="isFullscreen ? minimizeIcon : maximizeIcon" /></el-icon>
            </el-button>
          </el-tooltip>
          <!-- 用户 -->
          <el-dropdown @command="onCommand">
            <span class="user-box">
              <el-avatar :size="32" class="avatar">{{ (auth.user?.realName || '?').slice(0, 1) }}</el-avatar>
              <span class="uname">{{ auth.user?.realName }}</span>
              <el-icon><ArrowDown /></el-icon>
            </span>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item command="profile">个人中心</el-dropdown-item>
                <el-dropdown-item divided command="logout">退出登录</el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
      </el-header>

      <!-- 主内容 -->
      <el-main class="main">
        <!-- page-view 带 key：路由切换时整块重建，触发淡入动画（见 styles/design-system.css） -->
        <div class="page-view" :key="route.fullPath">
          <!-- key 用 fullPath：不同路由地址复用同一个组件（或同一详情页换 id）时强制重建，避免旧状态残留 -->
          <router-view :key="route.fullPath" />
        </div>
      </el-main>
    </el-container>
  </el-container>
</template>

<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import {
  HomeFilled, Brush, Check, CaretRight, Fold, Expand
} from '@element-plus/icons-vue'
import { useAuthStore } from '../stores/auth'
import { useThemeStore } from '../stores/theme'
import { resolveIcon } from '../utils/icons'
import { APP_NAME_EN, APP_NAME_SHORT } from '../utils/constants'
import SidebarMenu from '../components/SidebarMenu.vue'
import SvgIcon from '../components/SvgIcon.vue'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()
const themeStore = useThemeStore()
const maximizeIcon = resolveIcon('svg-action-maximize')
const minimizeIcon = resolveIcon('svg-action-minimize')

/* bare 模式：路由 meta.bare === true 时隐藏左侧菜单和顶部栏，
   用于对外填写页、独立展示页等不需要业务外壳的场景 */
const isBare = computed(() => !!route.meta?.bare)

/* 窄屏(<1200px)自动收起侧边栏，宽屏按用户手动偏好恢复；手动偏好持久化，刷新后保持 */
const BREAKPOINT = 1200
const SIDEBAR_KEY = 'ui_sidebar_collapsed'
const isCollapse = ref(false)
const manualCollapse = ref(localStorage.getItem(SIDEBAR_KEY) === '1')
let smallScreen = ref(false)

function applyCollapse() {
  isCollapse.value = smallScreen.value ? true : manualCollapse.value
}

function onWindowResize() {
  smallScreen.value = window.innerWidth < BREAKPOINT
  applyCollapse()
}

function toggleCollapse() {
  manualCollapse.value = !isCollapse.value
  isCollapse.value = manualCollapse.value
  localStorage.setItem(SIDEBAR_KEY, manualCollapse.value ? '1' : '0')
}

/* 全屏切换 */
const isFullscreen = ref(false)
function toggleFullscreen() {
  if (document.fullscreenElement) {
    document.exitFullscreen()
  } else {
    document.documentElement.requestFullscreen()
  }
}
function onFullscreenChange() {
  isFullscreen.value = !!document.fullscreenElement
}

/* 在菜单树中按 path 查找菜单节点（含详情路由前缀回退） */
const findByPath = (path, nodes) => {
  for (const n of nodes || []) {
    if (n.path && n.path === path) return n
    if (n.children && n.children.length) {
      const hit = findByPath(path, n.children)
      if (hit) return hit
    }
  }
  return null
}

/* 侧边栏点击：菜单开了「新窗口打开」就另起标签页（大屏类必备，否则进去没有返回入口），否则常规跳转 */
const menuResetKey = ref(0)
function onMenuSelect(index) {
  const node = findByPath(index, auth.menus)
  if (node && node.openNewTab === 1) {
    window.open(router.resolve(index).href, '_blank', 'noopener')
    // el-menu 自己会把被点的项点亮，但当前路由没变；重建菜单让高亮回到真实路由
    menuResetKey.value++
    return
  }
  if (route.fullPath !== index) router.push(index)
}

/* 菜单摊平成一维，便于按路由匹配 */
const flattenMenus = (nodes, out = []) => {  for (const n of nodes || []) {
    out.push(n)
    if (n.children && n.children.length) flattenMenus(n.children, out)
  }
  return out
}

/* 在树中查找 node 的父节点 */
const parentOf = (node, nodes = auth.menus) => {
  for (const n of nodes || []) {
    if ((n.children || []).some((c) => c.id === node.id)) return n
    const p = parentOf(node, n.children)
    if (p) return p
  }
  return null
}

/* 命中隐藏页（visible=0）时上溯到最近的可见祖先，高亮与面包屑归属到所属菜单 */
const visibleAncestor = (node) => {
  let cur = node
  while (cur && cur.visible === 0) cur = parentOf(cur)
  return cur
}

/* 菜单里配置的路由地址可能带查询串（/goods?tab=sku），
   同一路由地址的多条入口只能靠查询串区分，所以先按 fullPath 整串匹配 */
const basePathOf = (p) => (p || '').split('?')[0]

const currentMenuNode = computed(() => {
  const hit = findByPath(route.fullPath, auth.menus)
    || findByPath(route.path, auth.menus)
  if (hit) return visibleAncestor(hit)
  // 直接访问不带查询串的地址时，只有唯一一条入口才回退高亮它
  const baseHits = flattenMenus(auth.menus).filter(n => n.path && basePathOf(n.path) === route.path)
  const only = baseHits.length === 1 ? baseHits[0] : null
  return only ? visibleAncestor(only) : null
})

const activeMenu = computed(() => {
  const node = currentMenuNode.value
  if (node && node.path) return node.path
  const { path } = route
  // 隐藏子页（如详情/编辑）回退到其在菜单树上的可见祖先；
  // 各业务页面都有自己的菜单项，所以不做路径前缀回退，避免错高亮成别的菜单。
  return path
})

/* 折叠态：当前路由所属的顶级分组菜单 id（用于高亮一级菜单） */
const activeParentId = computed(() => {
  const p = activeMenu.value
  const has = (node) => {
    if (node.path && node.path === p) return true
    if (node.children) return node.children.some(has)
    return false
  }
  for (const it of auth.menus) {
    if (it.children && it.children.length && has(it)) return it.id
  }
  return null
})

/* 面包屑：首页 / 所属分组(若有) / 当前页 —— 图标一律取自菜单数据 icon 字段 */
const crumbs = computed(() => {
  const t = route.meta?.title
  const node = currentMenuNode.value
  if (!node && !t) return []
  // 详情路由(/xxx/detail, /xxx/detail?id=)按路径前缀回退到所属菜单；命中隐藏页再上溯到可见祖先
  const fallback0 = node || flattenMenus(auth.menus)
    .filter(n => n.path && n.path !== '/' && basePathOf(n.path) && route.path.startsWith(basePathOf(n.path)))
    .sort((a, b) => basePathOf(b.path).length - basePathOf(a.path).length)[0] || null
  const fallback = visibleAncestor(fallback0)
  const parent = fallback
    ? (auth.menus || []).find(m => (m.children || []).some(c => c.id === fallback.id))
    : null
  const list = []
  if (parent) list.push({ title: parent.name, icon: resolveIcon(parent.icon) })
  // 多入口菜单（同路由不同查询串）名称取各自菜单节点，不能只看路由 meta
  list.push({ title: fallback?.name || t, icon: fallback ? resolveIcon(fallback.icon) : null })
  return list
})

onMounted(async () => {
  window.addEventListener('resize', onWindowResize)
  document.addEventListener('fullscreenchange', onFullscreenChange)
  /* 页面重新可见时校验一次字典版本：长时间挂着不动的页面也能拿到最新字典 */
  document.addEventListener('visibilitychange', onVisibilityChange)
  onWindowResize() // 初始化：首屏即按当前视口宽度决定是否收起
  if (!auth.menus.length) {
    try { await auth.loadMenus() } catch (e) { /* ignore */ }
  }
})

onBeforeUnmount(() => {
  window.removeEventListener('resize', onWindowResize)
  document.removeEventListener('fullscreenchange', onFullscreenChange)
  document.removeEventListener('visibilitychange', onVisibilityChange)
})

/* 回到前台不做事：本项目没有数据字典后端，别在这里发起请求吃 404 */
function onVisibilityChange() {
  return
}

const onCommand = (cmd) => {
  if (cmd === 'logout') {
    auth.logout()
    router.push('/login')
  } else if (cmd === 'profile') {
    router.push('/profile/profile')
  }
}
</script>

<style scoped>
.layout { height: 100%; }

/* ---- 侧边栏（白色浅色风格，选中项浅蓝高亮） ---- */
.aside {
  display: flex;
  flex-direction: column;
  border-right: 1px solid var(--ui-sidebar-border);
  background: var(--ui-sidebar-bg);
  transition: width 0.25s ease, background 0.3s ease, border-color 0.3s ease;
  overflow: hidden;
}
.logo {
  height: 64px;
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 0 18px;
  transition: padding 0.25s ease;
}
.aside.collapsed .logo { justify-content: center; padding: 0 14px; }
.logo-mark {
  width: 34px; height: 34px;
  flex-shrink: 0;
  border-radius: 8.5px;
  overflow: hidden;
  /* 阴影跟随主题主色；不支持 color-mix 的环境回落到中性阴影 */
  box-shadow: 0 4px 10px -2px rgba(15, 23, 42, .28);
  box-shadow: 0 4px 10px -2px color-mix(in srgb, var(--ui-primary) 45%, transparent);
}
.logo-mark-icon { width: 100%; height: 100%; }
.logo-text { display: flex; flex-direction: column; line-height: 1.2; white-space: nowrap; }
.logo-text b { color: var(--ui-sidebar-logo-text); font-size: 15px; }
.logo-text span { color: var(--ui-sidebar-logo-sub); font-size: 11px; letter-spacing: 0.3px; }

.menu-scroll { flex: 1; overflow: hidden; }
.menu { border-right: none; padding: 0 10px 10px; transition: padding 0.25s ease; }
/* 折叠时：去掉左右 padding，图标随 Element 默认居中，并抑制横向滚动条 */
.aside.collapsed .menu { padding: 0 0 10px; width: 64px; }
.aside.collapsed :deep(.el-menu--collapse),
.aside.collapsed :deep(.el-menu-item),
.aside.collapsed :deep(.el-sub-menu__title) { width: 64px; overflow: hidden; }
.aside.collapsed .menu-scroll :deep(.el-scrollbar__wrap) { overflow-x: hidden; }
/* 侧栏只做纵向滚动：隐藏自定义横向滚动条（收起态 64px 内容仍会被算出 1~2px 溢出） */
.menu-scroll :deep(.el-scrollbar__bar.is-horizontal) { display: none; }
/* 折叠态：当前路由所属的顶级分组菜单高亮 */
.aside.collapsed :deep(.el-menu--collapse .el-sub-menu.is-active-parent > .el-sub-menu__title) {
  background: var(--ui-sidebar-active-bg);
  color: var(--ui-sidebar-active-text);
  font-weight: 600;
}
.aside.collapsed :deep(.el-menu--collapse .el-sub-menu.is-active-parent > .el-sub-menu__title [class^="el-icon"]) { color: var(--ui-primary); }

/* 菜单项：选中 = 浅蓝圆角高亮 + 主色文字（浅色/深色侧栏自适应）。
   注意：纵向间距只能用 margin，不要改成容器 flex gap —— el-menu 的展开动画
   依赖 .el-menu--inline 的 max-height/overflow，改成 flex 会让展开卡在首帧。 */
:deep(.el-menu-item) {
  height: 46px;
  border-radius: 9px;
  margin: 4px 0;
  font-size: 14px;
  color: var(--ui-sidebar-text);
  gap: 12px;
}
:deep(.el-menu-item [class^="el-icon"]),
:deep(.el-sub-menu__title [class^="el-icon"]) {
  font-size: 17px;
  flex-shrink: 0;
  color: var(--ui-sidebar-text);
}
:deep(.el-menu-item:hover) { background: var(--ui-sidebar-hover); color: var(--ui-sidebar-text-active); }
:deep(.el-menu-item:hover [class^="el-icon"]) { color: var(--ui-primary); }
:deep(.el-menu-item.is-active) {
  background: var(--ui-sidebar-active-bg);
  color: var(--ui-sidebar-active-text);
  font-weight: 600;
}
:deep(.el-menu-item.is-active [class^="el-icon"]) { color: var(--ui-primary); }
:deep(.el-sub-menu__title) {
  height: 46px; border-radius: 9px; margin: 4px 0;
  font-size: 14px; color: var(--ui-sidebar-text);
  gap: 12px;
}
:deep(.el-sub-menu__title [class^="el-icon"]) { color: var(--ui-sidebar-text); }
:deep(.el-sub-menu__title:hover) { background: var(--ui-sidebar-hover); }
/* 内联子菜单的展开动画会放大几何抖动：子项在首帧被 margin 塌陷差异顶下 4px、
   收尾再回弹 2px，看着就是子菜单「往上浮动一下」。让子菜单自成一个布局根，
   子项 margin 不再随动画切换的 overflow 改变塌陷方式，几何恒定。 */
:deep(.el-menu--inline) { display: flow-root; }
:deep(.el-menu--inline .el-menu-item) { margin: 4px 0 0 !important; padding-left: 46px !important; }

/* ---- 右侧 ---- */
.right { min-width: 0; }
.header {
  height: 60px;
  background: #fff;
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 24px 0 12px;                  /* 左侧收紧，折叠按钮往左靠 */
  border-bottom: 1px solid var(--ui-border);
  box-shadow: 0 1px 3px rgba(16, 24, 40, 0.04);
  z-index: 10;
}
.header-left { display: flex; align-items: center; gap: 12px; }

/* 面包屑：中性风格 —— 每级小图标 + 细箭头分隔，节点间距拉开 */
.crumb { font-size: 14px; line-height: 1; }
.crumb :deep(.el-breadcrumb__inner) { display: inline-flex; align-items: center; gap: 8px; }
.crumb :deep(.el-breadcrumb__separator) {
  color: var(--ui-text-3);
  margin: 0 9px;
  display: inline-flex;
  align-items: center;
}
.crumb :deep(.el-breadcrumb__separator .sep-ico) { font-size: 13px; }
.crumb-item {
  display: inline-flex;
  align-items: center;
  transition: color 0.2s;
}
/* 最后一个节点后面不再显示分隔符/箭头 */
.crumb :deep(.el-breadcrumb__item:last-child .el-breadcrumb__separator) { display: none; }
.crumb-item .home-ico,
.crumb-item .crumb-ico {
  font-size: 15px;
  color: #0f172a;              /* 一二级(父级)图标：与加粗文字同色，显得更粗 */
  display: inline-flex;
  align-items: center;
  justify-content: center;
  line-height: 1;
}
/* 描边型图标：加粗描边，与字体一致 */
.crumb-item .home-ico svg,
.crumb-item .crumb-ico svg { stroke-width: 2.2; }
/* 第三级(当前)图标：与不粗文字一致，浅色 + 描边复原（不加粗） */
.crumb :deep(.el-breadcrumb__item:last-child .home-ico),
.crumb :deep(.el-breadcrumb__item:last-child .crumb-ico) { color: #94a3b8; }
.crumb :deep(.el-breadcrumb__item:last-child .home-ico svg),
.crumb :deep(.el-breadcrumb__item:last-child .crumb-ico svg) { stroke-width: 1; }
.crumb-item span {
  color: #0f172a;              /* 一二级(父级)面包屑：深色 + 加粗 */
  font-weight: 600;
  font-size: 14px;
  letter-spacing: 0.2px;
  line-height: 1;
}
/* 第三级(当前)与一二级对调：不粗、浅一档 */
.crumb-item .current { color: #475569; font-weight: 500; }
/* 可点击层级悬停时稍加深，不使用大块主色 */
.crumb :deep(.el-breadcrumb__item:not(:last-child) .crumb-item:hover) { color: var(--ui-primary); cursor: pointer; }
.crumb :deep(.el-breadcrumb__item:not(:last-child) .crumb-item:hover .home-ico),
.crumb :deep(.el-breadcrumb__item:not(:last-child) .crumb-item:hover .crumb-ico) { color: var(--ui-primary); }

.header-right { display: flex; align-items: center; gap: 16px; }
/* 主题/铃铛的 circle 圆按钮(32px)内含 18px 图标，带 7px 隐形内边距，
   会造成图标间可见间距不均；改为图标本身尺寸(flush)，间距由 gap 统一控制(紧凑且均匀)。
   同时 16px gap 保证通知角标不会覆盖到相邻图标 */
.header-right :deep(.icon-btn) {
  width: 18px; height: 18px; min-width: 18px; min-height: 18px; padding: 0;
}
.icon-btn { color: var(--ui-text-2); }
/* 折叠图标与面包屑一致：深色 + 加粗描边 */
.collapse-btn { color: #0f172a; }
.collapse-btn :deep(.el-icon svg) { stroke-width: 2.2; }
.notice-badge :deep(.el-badge__content) { top: 6px; right: 6px; }
.user-box { display: flex; align-items: center; gap: 8px; cursor: pointer; color: var(--ui-text-1); }
/* 通知角标(Element 默认 translate(50%,-50%) 使红点中心贴铃铛右上角)会向右伸出铃铛右缘约 20px。
   故铃铛→头像需留出 >20px 空隙，否则两位数角标会盖住头像；theme↔铃铛仅需 >13px，16px 已够。 */
.user-box { margin-left: 8px; }
.avatar { background: var(--ui-primary); font-weight: 600; }
.uname { font-size: 14px; font-weight: 500; }

/* 主题切换器 */
.theme-menu :deep(.el-dropdown-menu__item) { padding: 7px 14px; }
.theme-swatch { display: inline-flex; align-items: center; gap: 9px; min-width: 110px; }
.theme-swatch .dot { width: 14px; height: 14px; border-radius: 50%; box-shadow: inset 0 0 0 1px rgba(15,23,42,0.08); }
.theme-swatch .check { margin-left: auto; color: var(--ui-primary); font-size: 14px; }

/* ---- 主内容 ---- */
.main {
  padding: 10px;
  overflow-y: auto;
  overflow-x: hidden;   /* 禁止横向撑开，内容宽度始终随视口收缩，保证内部自适应布局即时生效 */
  min-width: 0;
  background: var(--ui-bg);
}

/* bare 模式：去掉内边距和背景，由页面自身掌控视觉 */
.layout.bare .main {
  padding: 0;
  background: transparent;
}
</style>

