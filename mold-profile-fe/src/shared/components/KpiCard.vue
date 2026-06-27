<script setup lang="ts">
import { computed } from 'vue'
import { RouterLink, type RouteLocationRaw } from 'vue-router'

/**
 * Compact metric card with a colored left accent. Renders as a RouterLink when
 * `to` is provided (clickable drill-down) and a plain div otherwise.
 */
const props = withDefaults(
  defineProps<{
    label: string
    value: string | number
    accent?: string
    to?: RouteLocationRaw
  }>(),
  { accent: '#1d4ed8' },
)

const tag = computed(() => (props.to ? RouterLink : 'div'))
</script>

<template>
  <component
    :is="tag"
    :to="to"
    class="flex flex-col gap-1.5 rounded-xl border border-line bg-white p-4 text-left"
    :class="to ? 'cursor-pointer transition-shadow hover:shadow-sm' : ''"
    :style="{ borderLeftWidth: '3px', borderLeftColor: accent }"
  >
    <span class="text-xs font-semibold text-ink-soft">{{ label }}</span>
    <span class="text-2xl font-extrabold tabular-nums text-ink">{{ value }}</span>
  </component>
</template>
