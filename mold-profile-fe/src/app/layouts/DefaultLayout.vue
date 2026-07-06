<script setup lang="ts">
import AppHeader from '@/widgets/app-header/AppHeader.vue'
</script>

<template>
  <div class="flex h-screen flex-col overflow-hidden bg-app text-ink">
    <AppHeader />
    <main class="flex-1 overflow-auto px-6 py-5">
      <slot />
    </main>
  </div>
</template>
