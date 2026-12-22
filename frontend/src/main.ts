/**
 * Vue 应用入口。
 *
 * 作用：注册 Pinia、Vue Router、Element Plus 及全局样式，然后挂载到 index.html 的 #app。
 * 业务初始化（恢复真实登录态等）应由成员 A 在认证完成后接入。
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

