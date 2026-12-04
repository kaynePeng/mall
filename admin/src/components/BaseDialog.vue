<template>
  <!--
    统一弹框（基于 el-dialog 封装）：header / content / footer 三段式 + 可拖拽 + 属性驱动。
    关键：弹框高度受 max-height 限制、内容区独立滚动，页面与遮罩层都不会产生滚动条。
    属性透传：组件只声明自有业务属性，其余 el-dialog 属性（width / top / fullscreen /
    z-index / modal / transition / append-to / before-close …及以后新增的）都由
    v-bind="dialogProps"（含 $attrs）自动透传，无需在组件里逐个复写。
  -->
  <el-dialog
    ref="dialogRef"
    v-model="visible"
    v-bind="dialogProps"
    class="base-dialog"
    :style="cssVars"
    @open="emit('open')"
    @opened="emit('opened')"
    @close="emit('close')"
    @closed="emit('closed')"
  >
    <!-- 头部：默认渲染 title；传入 #header 插槽可自定义（插槽参数含 close 方法） -->
    <template #header="scope">
      <slot v-if="$slots.header" name="header" v-bind="scope" />
      <span v-else :id="scope.titleId" class="base-dialog__title" role="heading" aria-level="2">{{ title }}</span>
    </template>

    <!-- 内容区：超出最大高度时只在本区域滚动 -->
    <slot />

    <!-- 底部操作区：一般放按钮；默认「取消 + 确定」，传 #footer 插槽则整体替换 -->
    <template v-if="showFooter" #footer>
      <slot name="footer">
        <el-button v-if="showCancelBtn" :disabled="confirmLoading" @click="handleCancel">
          {{ cancelText }}
        </el-button>
        <el-button
          :type="confirmType"
          :loading="confirmLoading"
          :disabled="confirmDisabled"
          @click="emit('confirm')"
        >
          {{ confirmText }}
        </el-button>
      </slot>
    </template>
  </el-dialog>
</template>

<script setup lang="ts">
import { ref, computed, useAttrs } from 'vue'

/**
 * 统一弹框组件（全库弹窗统一入口，基于 Element Plus el-dialog）。
 *
 * 三段式结构：
 * - header（标题 / 自定义头部，可拖拽）
 * - content（默认插槽，超高时内部滚动）
 * - footer（默认插槽，一般放按钮，默认「取消 / 确定」）
 *
 * 不出现页面滚动条的三个保证：
 * 1. 弹框最大高度由 maxHeight 限制（默认 84vh），超高只滚内容区；
 * 2. 遮罩层滚动容器强制 overflow: hidden，弹框永远不会把遮罩撑出滚动条；
 * 3. lockScroll 默认 true，打开时锁定页面滚动，关闭后恢复。
 *
 * 属性透传（重点）：
 * - 组件只声明「有自有语义 / 需要改默认值」的属性（见下方 props）；
 * - 其余 el-dialog 属性一律走 $attrs 自动透传：`<BaseDialog width="640px" :z-index="3000"
 *   :close-on-click-modal="true" append-to-body>` 直接生效，无需在组件里逐个声明；
 * - 组件给 el-dialog 预设了若干默认值（draggable=true、close-on-click-modal=false、
 *   destroy-on-close=true、lock-scroll=true、append-to-body=true、top=10vh），
 *   使用者显式传同名属性时以使用者为准。
 *
 * 用法：
 * <BaseDialog v-model="visible" title="新增表计" width="640px">
 *   ...表单...
 * </BaseDialog>
 *
 * 自定义底部：
 * <BaseDialog v-model="visible" title="编辑" :show-footer="false"> ... </BaseDialog>
 * 或
 * <BaseDialog v-model="visible" title="编辑">
 *   <template #footer><el-button @click="visible = false">关闭</el-button></template>
 * </BaseDialog>
 */

/** 关掉自动继承：attrs 不会被当成普通 HTML 属性糊到 .el-dialog 上，而是作为 props 转给 el-dialog */
defineOptions({ inheritAttrs: false })

const props = withDefaults(
  defineProps<{
    /** 标题（传了 #header 插槽时标题由插槽自行渲染） */
    title?: string
    /** 弹框最大高度：内容超出时仅内容区滚动（组件自有，非 el-dialog 属性） */
    maxHeight?: string
    /** 内容区内边距（组件自有） */
    bodyPadding?: string
    /** 是否显示底部操作区（组件自有） */
    showFooter?: boolean
    /** 底部按钮对齐方式（组件自有） */
    footerAlign?: 'left' | 'center' | 'right'
    /** 确定按钮文案（组件自有） */
    confirmText?: string
    /** 取消按钮文案（组件自有） */
    cancelText?: string
    /** 确定按钮类型（组件自有） */
    confirmType?: 'primary' | 'success' | 'warning' | 'danger' | 'info'
    /** 确定按钮 loading（异步保存时由外部控制） */
    confirmLoading?: boolean
    /** 确定按钮禁用 */
    confirmDisabled?: boolean
    /** 是否显示取消按钮（只有确定按钮时传 false） */
    showCancelBtn?: boolean
  }>(),
  {
    title: '',
    maxHeight: '84vh',
    bodyPadding: '20px',
    showFooter: true,
    footerAlign: 'right',
    confirmText: '确定',
    cancelText: '取消',
    confirmType: 'primary',
    confirmLoading: false,
    confirmDisabled: false,
    showCancelBtn: true
  }
)

/** 未声明为 props 的属性（即使用者传的 el-dialog 原生属性） */
const attrs = useAttrs() as Record<string, any>

/** 显隐，支持 v-model 双向绑定 */
const visible = defineModel<boolean>({ default: false })

const emit = defineEmits<{
  /** 开始打开 */
  (e: 'open'): void
  /** 打开动画结束 */
  (e: 'opened'): void
  /** 开始关闭 */
  (e: 'close'): void
  /** 关闭动画结束 */
  (e: 'closed'): void
  /** 点击「确定」（不自动关闭，由外部保存成功后置 visible=false） */
  (e: 'confirm'): void
  /** 点击「取消」 */
  (e: 'cancel'): void
}>()

const dialogRef = ref()

/**
 * 传给 el-dialog 的全部属性：
 * 1. 先放组件默认值（可被使用者传入的同名 el-dialog 属性覆盖）；
 * 2. 再展开 $attrs —— 其余属性（width/top/fullscreen/before-close/modal/...）全量透传；
 * 3. 最后合并组件布局必需的 class（不能被使用者覆盖掉，否则三段式与不出滚动条失效）。
 */
const dialogProps = computed(() => ({
  draggable: true,
  overflow: false,
  alignCenter: false,
  showClose: true,
  lockScroll: true,
  appendToBody: true,
  closeOnClickModal: false,
  closeOnPressEscape: true,
  destroyOnClose: true,
  top: '10vh',
  ...attrs,
  title: props.title,
  modalClass: ['base-dialog-modal', attrs.modalClass],
  headerClass: ['base-dialog__header', attrs.headerClass],
  bodyClass: ['base-dialog__body', attrs.bodyClass],
  footerClass: ['base-dialog__footer', `is-${props.footerAlign}`, attrs.footerClass]
}))

/** 通过 CSS 变量把组件自有属性透传给弹框样式（.base-dialog 与内容区各自取用） */
const cssVars = computed(() => ({
  '--base-dialog-max-height': props.maxHeight,
  '--base-dialog-body-padding': props.bodyPadding
}))

const handleCancel = () => {
  emit('cancel')
  visible.value = false
}

const open = () => { visible.value = true }
const close = () => { visible.value = false }

defineExpose({ open, close, dialogRef })
</script>

<style scoped>
/* 弹框被 teleport 到 body 外层，scoped 选择器触达不到 el-dialog 内部结构，
   因此统一用 :global 并以 .base-dialog / .base-dialog-modal 为锚点，避免污染其它弹窗。 */

/* ---- 骨架：纵向 flex + 高度上限，保证弹框永远装得下视口 ---- */
:global(.base-dialog) {
  display: flex;
  flex-direction: column;
  max-height: var(--base-dialog-max-height, calc(100vh - var(--el-dialog-margin-top, 15vh) - 24px));
  padding: 0 !important; /* 内边距改由 header / body / footer 各自控制，保证分隔线通栏 */
  overflow: hidden;
}
/* 去掉 Element 默认的 50px 下外边距（会把遮罩撑出滚动条）；居中模式保留 margin:auto 不动 */
:global(.base-dialog:not(.is-align-center)) {
  margin-bottom: 0;
}
/* 全屏时铺满视口 */
:global(.base-dialog.is-fullscreen) {
  height: 100vh;
  max-height: 100vh;
  border-radius: 0;
  overflow: hidden !important;
}

/* ---- 遮罩层：禁止整体滚动，滚动只发生在内容区（页面不出滚动条） ---- */
:global(.base-dialog-modal .el-overlay-dialog) {
  overflow: hidden;
}

/* ---- 头部 ---- */
:global(.base-dialog .el-dialog__header) {
  flex: 0 0 auto;
  display: flex;
  align-items: center;
  gap: 8px;
  margin: 0;
  padding: 14px 20px;
  min-height: 54px;
  box-sizing: border-box;
  border-bottom: 1px solid var(--ui-border);
  background: var(--ui-card);
}
:global(.base-dialog .el-dialog__header.show-close) {
  padding-right: 52px;
}
:global(.base-dialog .base-dialog__title) {
  min-width: 0;
  font-size: 15px;
  font-weight: 600;
  line-height: 1.4;
  color: var(--ui-text-1);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
:global(.base-dialog .el-dialog__headerbtn) {
  top: 7px;
  right: 7px;
  width: 40px;
  height: 40px;
}

/* ---- 内容区：唯一可滚动区域 ---- */
:global(.base-dialog .el-dialog__body) {
  flex: 1 1 auto;
  min-height: 0;
  padding: var(--base-dialog-body-padding, 20px);
  overflow: auto;
  overscroll-behavior: contain; /* 滚到边界不再带动页面 */
}

/* ---- 底部操作区 ---- */
:global(.base-dialog .el-dialog__footer) {
  flex: 0 0 auto;
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 12px 20px;
  border-top: 1px solid var(--ui-border);
  text-align: right;
}
:global(.base-dialog .el-dialog__footer.is-right) { justify-content: flex-end; }
:global(.base-dialog .el-dialog__footer.is-center) { justify-content: center; }
:global(.base-dialog .el-dialog__footer.is-left) { justify-content: flex-start; }
/* 间距统一交给 footer 的 gap，避免 Element 默认的按钮左边距造成双倍间隔 */
:global(.base-dialog .el-dialog__footer .el-button + .el-button) { margin-left: 0; }
</style>
