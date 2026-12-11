import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'

// 使用相对 base，方便把 dist 直接丢到任意静态目录 / 本机预览
export default defineConfig({
  plugins: [vue()],
  base: './',
  server: {
    host: '192.168.68.24',
    port: 5173,
    // 把 /api 开头的请求转发到 Spring Boot 后端（默认 8081）。
    // 走代理后前后端同源，开发时完全不用处理跨域。
    proxy: {
      '/api': {
        target: 'http://192.168.68.24:8081',
        changeOrigin: true
      }
    }
  },
  // src 源码缺失时用 `npm run preview` 直接跑 dist 构建产物，
  // preview 默认不继承 server.proxy，这里单独配置一份，浏览器端 /api 依旧同源。
  preview: {
    port: 8123,
    proxy: {
      '/api': {
        target: 'http://192.168.68.24:8081',
        changeOrigin: true
      }
    }
  }
})
