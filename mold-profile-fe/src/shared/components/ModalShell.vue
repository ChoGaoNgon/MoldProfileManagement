<script setup lang="ts">
import { watch, ref, nextTick, onBeforeUnmount } from 'vue'
import AppIcon from './AppIcon.vue'

/**
 * Lightweight modal scaffold: centered card over a dim backdrop, closable via
 * backdrop click or Esc. Built directly (not on UModal) so its open/title/width
 * props + @close contract stay deterministic and unit-testable without the Nuxt
 * UI Vite plugin. Body = default slot, actions = #footer slot.
 */
const props = withDefaults(
  defineProps<{
    open: boolean
    title: string
    width?: number
  }>(),
  { width: 520 },
)

const emit = defineEmits<{ close: [] }>()

const panel = ref<HTMLElement | null>(null)

function close(): void {
  emit('close')
}

function onKeydown(event: KeyboardEvent): void {
  if (event.key === 'Escape') close()
}

// Bind the Esc listener only while open and move focus into the panel so keyboard
// users land on the dialog (basic focus management).
watch(
  () => props.open,
  async (isOpen) => {
    if (isOpen) {
      document.addEventListener('keydown', onKeydown)
      await nextTick()
      panel.value?.focus()
    } else {
      document.removeEventListener('keydown', onKeydown)
    }
  },
  { immediate: true },
)

onBeforeUnmount(() => document.removeEventListener('keydown', onKeydown))
</script>

<template>
  <Teleport to="body">
    <div v-if="open" class="fixed inset-0 z-50 flex items-center justify-center p-4">
      <div data-testid="modal-backdrop" class="absolute inset-0 bg-[rgba(0,0,0,0.35)]" @click="close" />
      <div
        ref="panel"
        tabindex="-1"
        role="dialog"
        aria-modal="true"
        :aria-label="title"
        class="ts-fade relative z-10 flex max-h-[90vh] w-full flex-col overflow-hidden rounded-[10px] bg-card shadow-[0_16px_48px_rgba(0,0,0,0.2)] outline-none"
        :style="{ maxWidth: `${width}px` }"
      >
        <div class="flex items-center justify-between border-b border-line px-5 py-3.5">
          <h2 class="text-[15px] font-bold text-ink">{{ title }}</h2>
          <button
            type="button"
            aria-label="Đóng"
            class="rounded p-1 text-muted hover:bg-surface"
            @click="close"
          >
            <AppIcon name="close" :size="20" />
          </button>
        </div>
        <div class="flex-1 overflow-auto px-5 py-4">
          <slot />
        </div>
        <div v-if="$slots.footer" class="flex justify-end gap-2 border-t border-line px-5 py-3.5">
          <slot name="footer" />
        </div>
      </div>
    </div>
  </Teleport>
</template>
