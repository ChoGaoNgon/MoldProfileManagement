/// <reference types="vite/client" />
/// <reference path="./auto-imports.d.ts" />

interface ImportMetaEnv {
  readonly VITE_API_BASE: string
  /** "true" để dùng dev mock thay vì gọi backend thật. */
  readonly VITE_USE_MOCK?: string
  /** Mức log: debug | info | warn | error | silent. Mặc định dev=debug, prod=warn. */
  readonly VITE_LOG_LEVEL?: 'debug' | 'info' | 'warn' | 'error' | 'silent'
}

interface ImportMeta {
  readonly env: ImportMetaEnv
}

declare module '*.vue' {
  import type { DefineComponent } from 'vue'
  const component: DefineComponent<Record<string, unknown>, Record<string, unknown>, unknown>
  export default component
}
