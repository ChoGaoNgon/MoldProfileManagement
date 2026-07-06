<script setup lang="ts">
import AppIcon from './AppIcon.vue'
defineProps<{ title?: string }>()
</script>

<template>
  <div class="flex gap-2.5 rounded-md border border-warn-line bg-warn px-4 py-3 text-[13px] text-warn-ink">
    <AppIcon name="warning" :size="18" color="#8a6d00" class="flex-none" />
    <div class="min-w-0">
      <div v-if="title" class="mb-1 font-semibold">{{ title }}</div>
      <slot />
    </div>
  </div>
</template>
