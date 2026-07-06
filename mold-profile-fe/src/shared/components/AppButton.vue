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
    class="inline-flex items-center justify-center gap-1.5 rounded-md outline-none transition-colors focus-visible:outline-none disabled:cursor-not-allowed disabled:opacity-60"
    :class="[
      sizeCls,
      variant === 'primary'
        ? 'bg-brand-500 font-semibold text-white hover:bg-brand-600'
        : 'border border-[#cccccc] bg-white font-medium text-[#555555] hover:bg-[#f5f5f5]',
    ]"
    @click="onClick"
  >
    <AppIcon v-if="loading" name="progress_activity" :size="17" class="animate-spin" />
    <AppIcon v-else-if="icon" :name="icon" :size="17" />
    <slot />
  </button>
</template>
