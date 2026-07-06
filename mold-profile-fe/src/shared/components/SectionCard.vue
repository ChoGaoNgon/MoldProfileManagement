<script setup lang="ts">
defineProps<{ title?: string }>()
</script>

<template>
  <section class="rounded-lg border border-line bg-card p-5">
    <header v-if="title || $slots.header" class="mb-3.5 flex items-center justify-between">
      <h3 class="text-[14px] font-semibold text-ink">{{ title }}</h3>
      <slot name="header" />
    </header>
    <slot />
  </section>
</template>
