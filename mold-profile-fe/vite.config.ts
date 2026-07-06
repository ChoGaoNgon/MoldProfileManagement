import { fileURLToPath, URL } from 'node:url'
import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'
import ui from '@nuxt/ui/vite'

// https://vite.dev/config/
export default defineConfig({
  // Nuxt UI standalone-Vite: theme đọc từ option truyền vào ui() (virtual:nuxt-ui-app-config),
  // KHÔNG tự quét app.config.ts như full-Nuxt. primary='brand' map sang --color-brand-* (main.css @theme).
  plugins: [vue(), ui({ ui: { colors: { primary: 'brand', neutral: 'neutral' } } })],
  resolve: {
    alias: {
      '@': fileURLToPath(new URL('./src', import.meta.url)),
    },
  },
  server: {
    port: 3000,
    // Dev: cùng origin với FE để cookie portal (access_token) + JWT đi qua không vướng CORS.
    // FE gọi base "/api/v1" (xem .env.development) → Vite forward sang BE :9000.
    proxy: {
      '/api/v1': {
        target: 'http://localhost:9000',
        changeOrigin: true,
      },
    },
  },
})
