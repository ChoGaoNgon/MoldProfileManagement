<script setup lang="ts">
import { useRoute } from 'vue-router'

const route = useRoute()
const title = route.meta.title ?? ''
</script>

<template>
  <section class="rounded-xl border border-line bg-white p-10 text-center">
    <h2 class="text-lg font-bold text-ink">{{ title }}</h2>
    <p class="mt-2 text-sm text-muted">Màn hình "{{ title }}" — sẽ build ở slice sau (EPIC #55).</p>
  </section>
</template>
