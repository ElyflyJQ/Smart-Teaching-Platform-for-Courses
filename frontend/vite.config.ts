/**
 * Vite 构建与开发服务器配置。
 *
 * 作用：
 * 1. 注册 Vue 插件并使用 @ 指向 src；
 * 2. 开发时把 /api 与 /actuator 代理到本机 Spring Boot（8081），避免跨域；
 * 3. 构建输出 dist，随后由 Maven 复制到可执行 jar 的 static 目录。
 */
import { fileURLToPath, URL } from 'node:url'
import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'

export default defineConfig({
  plugins: [vue()],
  resolve: {
    alias: {
      '@': fileURLToPath(new URL('./src', import.meta.url)),
    },
  },
  server: {
    port: 5173,
    strictPort: true,
    proxy: {
      '/api': {
        target: 'http://localhost:8081',
        changeOrigin: true,
      },
      '/actuator': {
        target: 'http://localhost:8081',
        changeOrigin: true,
      },
    },
  },
  build: {
    outDir: 'dist',
    emptyOutDir: true,
  },
})

