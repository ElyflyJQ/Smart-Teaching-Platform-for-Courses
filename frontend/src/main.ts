/**
 * Vue 应用入口。
 *
 * 作用：注册 Pinia、Vue Router、Element Plus 及全局样式，然后挂载到 index.html 的 #app。
 * auth store 在首次使用时从 localStorage 恢复 A 已实现的真实 JWT 登录态。
 */
import { createApp } from 'vue'
import { createPinia } from 'pinia'
import ElementPlus from 'element-plus'
import 'element-plus/dist/index.css'
import App from './App.vue'
import router from './router'
import './styles/global.css'

const app = createApp(App)

app.use(createPinia())
app.use(router)
app.use(ElementPlus)
app.mount('#app')
