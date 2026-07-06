<script setup lang="ts">
import { computed } from 'vue'

const props = withDefaults(
  defineProps<{
    /** Tên icon Material Symbols (ligature), vd 'close', 'warning', 'chevron_left'. */
    name: string
    size?: number | string
    color?: string
  }>(),
  { size: 18 },
)

const style = computed(() => ({
  fontSize: typeof props.size === 'number' ? `${props.size}px` : props.size,
  color: props.color,
  lineHeight: 1,
}))
</script>

<template>
  <span class="material-symbols-outlined select-none" :style="style" aria-hidden="true">{{ name }}</span>
</template>
