<script setup lang="ts">
import { computed } from 'vue'
import { badgeStyle, type BadgeKind } from '@/shared/config/tokens'

/**
 * Data-driven semantic pill. Colors come from the typed token tables
 * (DEPT/STAGE/MAINT/SEVERITY) so any backend value renders consistently and
 * unknown codes degrade to a neutral style instead of throwing.
 */
const props = withDefaults(
  defineProps<{
    kind: BadgeKind
    /** Semantic key looked up in the token table (e.g. 'production', 'NG-2'). */
    code: string
    /** Human-readable text shown inside the pill. */
    label: string
    dot?: boolean
  }>(),
  { dot: false },
)

const style = computed(() => badgeStyle(props.kind, props.code))
</script>

<template>
  <span
    class="inline-flex items-center gap-1.5 rounded-full px-2.5 py-0.5 text-xs font-semibold whitespace-nowrap"
    :style="{ background: style.bg, color: style.c }"
  >
    <span
      v-if="dot"
      class="size-1.5 flex-none rounded-full"
      :style="{ background: style.dot ?? style.c }"
    />
    {{ label }}
  </span>
</template>
