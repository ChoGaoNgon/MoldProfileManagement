import type { App } from 'vue'
import { createPinia } from 'pinia'
import { VueQueryPlugin, QueryClient, QueryCache } from '@tanstack/vue-query'
import ui from '@nuxt/ui/vue-plugin'
import { router } from '@/app/router'
import { createLogger } from '@/shared/utils/logger'

const log = createLogger('app')

// QueryClient có log lỗi tập trung cho mọi query.
const queryClient = new QueryClient({
  queryCache: new QueryCache({
    onError: (error, query) => {
      log.error(`query failed ${JSON.stringify(query.queryKey)}`, error)
    },
  }),
  defaultOptions: {
    queries: {
      // Data "tươi" trong 30s → bỏ qua refetch tự động (focus/remount) trong khoảng này,
      // giảm gọi API thừa. Mutation vẫn invalidateQueries nên thay đổi của user hiện tức thì.
      // Giữ refetchOnWindowFocus mặc định (true): sau 30s, quay lại tab sẽ tự làm tươi.
      staleTime: 30_000,
    },
  },
})

/**
 * Đăng ký mọi plugin cấp ứng dụng tại một chỗ.
 * - Pinia: client-state (auth, user, permissions, theme, settings).
 * - VueQuery: server-state (data fetching/cache) + log lỗi query tập trung.
 * - Nuxt UI: component library.
 * - Vue Router: điều hướng.
 * - errorHandler: bắt lỗi runtime không xử lý của Vue.
 */
export function registerProviders(app: App): void {
  app.config.errorHandler = (err, _instance, info) => {
    log.error(`vue error (${info})`, err)
  }

  app.use(createPinia())
  app.use(router)
  app.use(VueQueryPlugin, { queryClient })
  app.use(ui)
}
