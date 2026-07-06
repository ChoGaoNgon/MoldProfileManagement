<script setup lang="ts">
defineProps<{ title?: string }>()
</script>

<template>
  <section class="overflow-hidden rounded-lg border border-line bg-card">
    <header v-if="title || $slots.header" class="flex items-center justify-between border-b border-line px-6 py-4">
      <h3 class="text-[15px] font-bold text-ink">{{ title }}</h3>
      <slot name="header" />
    </header>
    <div class="p-6"><slot /></div>
  </section>
</template>
