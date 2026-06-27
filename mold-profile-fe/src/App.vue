<script setup lang="ts">
// Root component. <UApp> provides Nuxt UI context (toast, overlay, locale…);
// DefaultLayout wraps the routed view in the app shell (sidebar + header).
import DefaultLayout from '@/app/layouts/DefaultLayout.vue'
</script>

<template>
  <UApp>
    <DefaultLayout>
      <RouterView />
    </DefaultLayout>
  </UApp>
</template>
