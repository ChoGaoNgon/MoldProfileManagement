<script setup lang="ts">
import AppHeader from '@/widgets/app-header/AppHeader.vue'
</script>

<template>
  <div class="flex h-screen flex-col overflow-hidden bg-surface text-ink">
    <AppHeader />
    <main class="flex-1 overflow-auto p-7">
      <slot />
    </main>
  </div>
</template>
