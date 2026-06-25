<script setup lang="ts">
// Trang placeholder để xác nhận skeleton (Vite + Vue Router + Nuxt UI + Tailwind) hoạt động.
const apiBase = import.meta.env.VITE_API_BASE
</script>

<template>
  <main class="mx-auto flex min-h-screen max-w-2xl flex-col items-center justify-center gap-6 p-8">
    <UIcon name="i-lucide-box" class="size-12 text-primary" />

    <div class="text-center">
      <h1 class="text-2xl font-bold">Quản lý Hồ sơ Khuôn — HTMP</h1>
      <p class="mt-2 text-muted">
        Frontend skeleton (Vue 3 + Vite + Nuxt UI) đã sẵn sàng. Bắt đầu build feature trong
        <code class="rounded bg-elevated px-1.5 py-0.5 text-sm">src/features/</code>.
      </p>
    </div>

    <UBadge color="neutral" variant="subtle">API: {{ apiBase }}</UBadge>

    <UButton to="/molds" icon="i-lucide-arrow-right" trailing> Xem danh sách khuôn </UButton>
  </main>
</template>
