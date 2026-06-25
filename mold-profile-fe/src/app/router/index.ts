import { createRouter, createWebHistory, type RouteRecordRaw } from 'vue-router'

// Routes lazy-load. Mỗi route khai meta.requiresAuth khi cần guard (thêm guard sau).
const routes: RouteRecordRaw[] = [
  {
    path: '/',
    component: () => import('@/app/layouts/DefaultLayout.vue'),
    children: [
      {
        path: '',
        name: 'home',
        component: () => import('@/pages/HomePage.vue'),
        meta: { requiresAuth: false },
      },
      {
        path: 'molds',
        name: 'mold-list',
        component: () => import('@/pages/MoldListPage.vue'),
        meta: { requiresAuth: false },
      },
    ],
  },
]

export const router = createRouter({
  history: createWebHistory(),
  routes,
})
