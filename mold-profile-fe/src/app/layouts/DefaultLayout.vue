<script setup lang="ts">
import AppSidebar from '@/widgets/app-sidebar/AppSidebar.vue'
import AppHeader from '@/widgets/app-header/AppHeader.vue'
</script>

<template>
  <div class="flex h-screen overflow-hidden bg-surface text-ink">
    <AppSidebar />
    <div class="flex min-w-0 flex-1 flex-col">
      <AppHeader />
      <main class="flex-1 overflow-auto p-7">
        <slot />
      </main>
    </div>
  </div>
</template>
