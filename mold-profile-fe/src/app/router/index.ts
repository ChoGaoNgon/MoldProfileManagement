import { createRouter, createWebHistory, type RouteRecordRaw } from 'vue-router'
import { useAuthStore } from '@/app/stores/auth'

// Typed route meta — `title` feeds the header/sidebar, `requiresAuth` is read by
// the auth guard added in the auth+RBAC phase.
declare module 'vue-router' {
  interface RouteMeta {
    title?: string
    requiresAuth?: boolean
  }
}

// 7 màn ToolingHub (blueprint 2026-07-06): nhóm Khuôn MP (5) + nhóm Khuôn mới (2).
// Names phải khớp TAB_GROUPS (src/shared/config/tokens.ts). Tất cả placeholder —
// màn thật lên dần theo slice 1-4 của EPIC #55.
const routes: RouteRecordRaw[] = [
  {
    path: '/',
    name: 'dashboard',
    component: () => import('@/pages/DashboardPage.vue'),
    meta: { title: 'Màn hình tổng', requiresAuth: true },
  },
  {
    path: '/molds',
    name: 'mold-list',
    component: () => import('@/pages/MoldListPage.vue'),
    props: { stage: 'production', title: 'Danh mục khuôn MP' },
    meta: { title: 'Danh sách khuôn', requiresAuth: true },
  },
  {
    path: '/maintenance',
    name: 'maintenance',
    component: () => import('@/features/maintenance/ui/MaintenanceListPage.vue'),
    meta: { title: 'Bảo dưỡng', requiresAuth: true },
  },
  {
    path: '/repair',
    name: 'repair',
    component: () => import('@/features/repair/ui/RepairListPage.vue'),
    meta: { title: 'Sửa chữa', requiresAuth: true },
  },
  {
    path: '/location',
    name: 'location',
    component: () => import('@/pages/LocationPage.vue'),
    meta: { title: 'Vị trí khuôn', requiresAuth: true },
  },
  {
    path: '/dev/molds',
    name: 'dev-molds',
    component: () => import('@/pages/MoldListPage.vue'),
    props: { stage: 'develop', title: 'Danh mục khuôn mới' },
    meta: { title: 'Khuôn mới — Danh sách', requiresAuth: true },
  },
  {
    path: '/dev/problems',
    name: 'dev-problems',
    component: () => import('@/pages/PlaceholderPage.vue'),
    meta: { title: 'Khuôn mới — Vấn đề', requiresAuth: true },
  },
  // Đích khi portal-SSO không cấp được session. KHÔNG có route /login (đăng nhập qua portal).
  {
    path: '/access-denied',
    name: 'access-denied',
    component: () => import('@/pages/AccessDeniedPage.vue'),
    meta: { title: 'Không có quyền truy cập', requiresAuth: false },
  },
]

// Trang QA design-system — chỉ có ở dev, không vào bundle production.
if (import.meta.env.DEV) {
  routes.push({
    path: '/_ui',
    name: 'ui-gallery',
    component: () => import('@/pages/UiGalleryPage.vue'),
    meta: { title: 'UI Gallery', requiresAuth: false },
  })
}

export const router = createRouter({
  history: createWebHistory(),
  routes,
})

// Portal-SSO guard: route bảo vệ cần session. Nếu chưa có token → thử bootstrap (gửi
// portal cookie). Thất bại (401/403) → điều hướng tới trang "không có quyền". KHÔNG route login.
router.beforeEach(async (to) => {
  if (to.meta.requiresAuth === false) return true

  const auth = useAuthStore()
  if (auth.token) return true

  try {
    await auth.bootstrap()
    return true
  } catch {
    return { name: 'access-denied' }
  }
})
