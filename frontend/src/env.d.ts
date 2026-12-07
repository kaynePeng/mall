/// <reference types="vite/client" />
/// <reference types="@dcloudio/types" />

interface ImportMetaEnv {
  readonly VITE_API_BASE: string
  readonly VITE_H5_API_BASE: string
  /** 联调开关：true 时小程序降级到 dev 固定账号登录，生产必须留空 */
  readonly VITE_DEV_LOGIN: string
}

interface ImportMeta {
  readonly env: ImportMetaEnv
}

declare const process: {
  env: Record<string, string | undefined>
}

declare module '*.vue' {
  import type { DefineComponent } from 'vue'
  const component: DefineComponent<Record<string, unknown>, Record<string, unknown>, any>
  export default component
}
