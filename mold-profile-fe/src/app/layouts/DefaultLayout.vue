<script setup lang="ts">
import { ref } from 'vue'
import AppSidebar from '@/widgets/app-sidebar/AppSidebar.vue'
import AppHeader from '@/widgets/app-header/AppHeader.vue'

const collapsed = ref(false)
</script>

<template>
  <div class="flex h-screen overflow-hidden bg-surface text-ink">
    <AppSidebar :collapsed="collapsed" />
    <div class="flex min-w-0 flex-1 flex-col">
      <AppHeader @toggle="collapsed = !collapsed" />
      <main class="flex-1 overflow-auto p-7">
        <slot />
      </main>
    </div>
  </div>
</template>
