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
  { accent: '#6b6fbf' },
)

const tag = computed(() => (props.to ? RouterLink : 'div'))
</script>

<template>
  <component
    :is="tag"
    :to="to"
    class="flex min-h-[92px] flex-col justify-center gap-1.5 rounded-lg border border-line bg-card p-4 text-left"
    :class="to ? 'cursor-pointer transition-colors hover:bg-surface' : ''"
    :style="{ borderLeftWidth: '3px', borderLeftColor: accent }"
  >
    <span class="text-[12px] font-semibold text-ink-soft">{{ label }}</span>
    <span class="text-[28px] font-extrabold leading-none tabular-nums text-ink">{{ value }}</span>
  </component>
</template>
