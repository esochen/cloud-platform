import { fileURLToPath, URL } from 'node:url'
import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'
import vueDevTools from 'vite-plugin-vue-devtools'

const configuredBase = process.env.VITE_CONTEXT_PATH || '/backend_war/'
const appBase = configuredBase.endsWith('/') ? configuredBase : `${configuredBase}/`

export default defineConfig({
  base: appBase,
  plugins: [vue(), vueDevTools()],
  resolve: {
    alias: {
      '@': fileURLToPath(new URL('./src', import.meta.url))
    }
  },
  server: {
    port: 5173,
    proxy: {
      '/api': {
        target: 'http://localhost:8080/backend', // Tomcat Maven插件默认直接暴露在8080端口
        changeOrigin: true,

      }
    }
  },
  build: {
    outDir: '../backend/src/main/webapp', // 保持与后端一致
    emptyOutDir: false
  }
})
