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

// 8 sidebar screens + a mold-detail route. Names must match NAV_ITEMS[].route
// (src/shared/config/tokens.ts) so the sidebar active state lines up. All pages
// are lazy-loaded placeholders for now — real screens land in later phases.
const routes: RouteRecordRaw[] = [
  {
    path: '/',
    name: 'dashboard',
    component: () => import('@/pages/DashboardPage.vue'),
    meta: { title: 'Tổng quan', requiresAuth: true },
  },
  {
    path: '/molds',
    name: 'mold-list',
    component: () => import('@/pages/MoldListPage.vue'),
    meta: { title: 'Danh sách khuôn', requiresAuth: true },
  },
  {
    path: '/molds/:id',
    name: 'mold-detail',
    component: () => import('@/pages/MoldDetailPage.vue'),
    props: true,
    meta: { title: 'Chi tiết khuôn', requiresAuth: true },
  },
  {
    path: '/maintenance',
    name: 'maintenance',
    component: () => import('@/pages/MaintenancePage.vue'),
    meta: { title: 'Bảo trì & cảnh báo', requiresAuth: true },
  },
  {
    path: '/documents',
    name: 'documents',
    component: () => import('@/pages/DocumentsPage.vue'),
    meta: { title: 'Tài liệu', requiresAuth: true },
  },
  {
    path: '/activity',
    name: 'activity',
    component: () => import('@/pages/ActivityPage.vue'),
    meta: { title: 'Nhật ký hoạt động', requiresAuth: true },
  },
  {
    path: '/permissions',
    name: 'permissions',
    component: () => import('@/pages/PermissionsPage.vue'),
    meta: { title: 'Cấu hình quyền', requiresAuth: true },
  },
  {
    path: '/master',
    name: 'master',
    component: () => import('@/pages/MasterDataPage.vue'),
    meta: { title: 'Master Data', requiresAuth: true },
  },
  {
    path: '/batch',
    name: 'batch',
    component: () => import('@/pages/BatchPage.vue'),
    meta: { title: 'Batch / Cronjob', requiresAuth: true },
  },
  // Đích khi portal-SSO không cấp được session. KHÔNG có route /login (đăng nhập qua portal).
  {
    path: '/access-denied',
    name: 'access-denied',
    component: () => import('@/pages/AccessDeniedPage.vue'),
    meta: { title: 'Không có quyền truy cập', requiresAuth: false },
  },
]

// Dev-only visual parity page — never shipped in production bundles.
if (import.meta.env.DEV) {
  routes.push({
    path: '/_design',
    name: 'design-reference',
    component: () => import('@/pages/DesignReferencePage.vue'),
    meta: { title: 'Design Reference', requiresAuth: false },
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
