import { createApp } from 'vue'
import App from './App.vue'
import ElementPlus from 'element-plus'
import 'element-plus/dist/index.css'
import router from './router'
import request from './utils/request'

const app = createApp(App)

// 挂载全局属性
app.config.globalProperties.$axios = request

// 注册插件
app.use(ElementPlus)
app.use(router)

app.mount('#app')
