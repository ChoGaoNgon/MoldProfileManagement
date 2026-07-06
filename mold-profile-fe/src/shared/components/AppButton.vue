<script setup lang="ts">
import { computed } from 'vue'
import AppIcon from './AppIcon.vue'

const props = withDefaults(
  defineProps<{
    variant?: 'primary' | 'secondary'
    size?: 'sm' | 'md'
    icon?: string
    loading?: boolean
    disabled?: boolean
    type?: 'button' | 'submit'
  }>(),
  { variant: 'primary', size: 'md', type: 'button' },
)
const emit = defineEmits<{ click: [MouseEvent] }>()

const blocked = computed(() => props.disabled || props.loading)
// radius 6, padding 9px 16px (md) / 6px 12px (sm), font 13px, không ring.
const sizeCls = computed(() =>
  props.size === 'sm' ? 'px-3 py-1.5 text-[12px]' : 'px-4 py-[9px] text-[13px]',
)
function onClick(e: MouseEvent) {
  if (blocked.value) return
  emit('click', e)
}
</script>

<template>
  <button
    :type="type"
    :disabled="blocked"
    class="inline-flex items-center justify-center gap-1.5 rounded-md font-semibold outline-none transition-colors focus-visible:outline-none disabled:cursor-not-allowed disabled:opacity-60"
    :class="[
      sizeCls,
      variant === 'primary'
        ? 'bg-brand-500 text-white hover:bg-brand-600'
        : 'border border-[#cccccc] bg-white text-ink hover:bg-surface',
    ]"
    @click="onClick"
  >
    <AppIcon v-if="loading" name="progress_activity" :size="16" class="animate-spin" />
    <AppIcon v-else-if="icon" :name="icon" :size="16" />
    <slot />
  </button>
</template>
