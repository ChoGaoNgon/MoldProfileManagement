<script setup lang="ts">
/** File attachment pill: icon + truncated name + optional size and remove button. */
withDefaults(
  defineProps<{
    name: string
    size?: string
    removable?: boolean
  }>(),
  { removable: false },
)

const emit = defineEmits<{ remove: [] }>()
</script>

<template>
  <span
    class="inline-flex max-w-full items-center gap-2 rounded-lg border border-line bg-surface px-2.5 py-1.5 text-xs"
  >
    <UIcon name="i-lucide-file-text" class="size-4 flex-none text-ink-soft" />
    <span class="truncate font-medium text-ink">{{ name }}</span>
    <span v-if="size" class="flex-none text-muted">{{ size }}</span>
    <button
      v-if="removable"
      type="button"
      aria-label="Xóa tệp"
      class="flex-none rounded text-muted transition-colors hover:text-error"
      @click="emit('remove')"
    >
      <UIcon name="i-lucide-x" class="size-3.5" />
    </button>
  </span>
</template>
