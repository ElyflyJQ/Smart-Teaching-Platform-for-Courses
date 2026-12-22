/// <reference types="vite/client" />

/**
 * 让 TypeScript 识别 .vue 单文件组件。
 * 作用：解决编辑器/tsc 对 import ... from '*.vue' 的类型声明问题。
 */
declare module '*.vue' {
  import type { DefineComponent } from 'vue'
  const component: DefineComponent<Record<string, unknown>, Record<string, unknown>, unknown>
  export default component
}

