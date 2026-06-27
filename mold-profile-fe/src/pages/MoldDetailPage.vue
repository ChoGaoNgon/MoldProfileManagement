<script setup lang="ts">
import { useRoute } from 'vue-router'

// `id` comes from the route (`props: true`); shown so the placeholder proves the
// param wiring works before the real 6-tab detail screen is built.
defineProps<{ id: string }>()

const route = useRoute()
const title = route.meta.title ?? ''
</script>

<template>
  <section class="rounded-xl border border-line bg-white p-10 text-center">
    <h2 class="text-lg font-bold text-ink">{{ title }}</h2>
    <p class="mt-2 text-sm text-muted">
      Màn hình "{{ title }}" (khuôn <span class="font-mono">{{ id }}</span>) — sẽ build ở phase sau.
    </p>
  </section>
</template>
