<script setup lang="ts">
import { computed, ref, onBeforeUnmount } from 'vue'
import AppIcon from './AppIcon.vue'

interface Item { label: string; value: string | number }
const props = withDefaults(
  defineProps<{ items: Item[]; placeholder?: string; disabled?: boolean }>(),
  { placeholder: 'Chọn…' },
)
const model = defineModel<string | number | null>({ default: null })
const open = ref(false)
const root = ref<HTMLElement | null>(null)

const selectedLabel = computed(
  () => props.items.find((i) => i.value === model.value)?.label ?? '',
)
function toggle() {
  if (props.disabled) return
  open.value = !open.value
}
function pick(item: Item) {
  model.value = item.value
  open.value = false
}
function onDocClick(e: MouseEvent) {
  if (root.value && !root.value.contains(e.target as Node)) open.value = false
}
document.addEventListener('click', onDocClick)
onBeforeUnmount(() => document.removeEventListener('click', onDocClick))
</script>

<template>
  <div ref="root" class="relative inline-block w-full text-[13px]">
    <button
      type="button"
      data-testid="select-trigger"
      :disabled="disabled"
      class="flex w-full items-center justify-between gap-2 rounded-md border border-line bg-white px-[11px] py-[9px] text-left text-ink outline-none disabled:cursor-not-allowed disabled:opacity-60"
      @click="toggle"
    >
      <span :class="selectedLabel ? 'text-ink' : 'text-[#999999]'">
        {{ selectedLabel || placeholder }}
      </span>
      <AppIcon name="expand_more" :size="18" color="#888888" />
    </button>
    <ul
      v-if="open"
      class="absolute z-20 mt-1 max-h-60 w-full overflow-auto rounded-md border border-line bg-white py-1 shadow-[0_8px_24px_rgba(0,0,0,0.12)]"
    >
      <li
        v-for="item in items"
        :key="item.value"
        data-testid="select-option"
        class="cursor-pointer px-[11px] py-2 hover:bg-surface"
        :class="item.value === model ? 'font-semibold text-brand-600' : 'text-ink'"
        @click="pick(item)"
      >
        {{ item.label }}
      </li>
    </ul>
  </div>
</template>
