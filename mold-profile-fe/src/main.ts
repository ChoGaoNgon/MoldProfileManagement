import { createApp } from 'vue'
import { z } from 'zod'
import App from './App.vue'
import './assets/main.css'
import '@fontsource/be-vietnam-pro/400.css'
import '@fontsource/be-vietnam-pro/500.css'
import '@fontsource/be-vietnam-pro/600.css'
import '@fontsource/be-vietnam-pro/700.css'
import 'material-symbols/outlined.css'
import { registerProviders } from '@/app/providers'

// Mọi message lỗi mặc định của zod hiển thị tiếng Việt (custom message từng field vẫn ưu tiên).
z.config(z.locales.vi())

const app = createApp(App)
registerProviders(app)
app.mount('#app')
