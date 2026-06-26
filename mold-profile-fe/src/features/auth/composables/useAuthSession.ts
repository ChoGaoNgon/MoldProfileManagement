import { storeToRefs } from 'pinia'
import { useAuthStore } from '@/app/stores/auth'
import type { AuthStore } from '@/app/stores/auth'

/**
 * Composable tiện dụng cho component: bóc tách state phản ứng + helper từ auth store.
 * Dùng trong `<script setup>` thay vì gọi thẳng store để giữ ranh giới feature rõ ràng.
 */
export function useAuthSession(): AuthStore {
  const store = useAuthStore()
  const { token, user, permissions, isAuthenticated } = storeToRefs(store)

  return {
    token,
    user,
    permissions,
    isAuthenticated,
    hasPermission: store.hasPermission,
    bootstrap: store.bootstrap,
    clear: store.clear,
  }
}
