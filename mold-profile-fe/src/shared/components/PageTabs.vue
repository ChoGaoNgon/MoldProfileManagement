<script setup lang="ts">
/**
 * Tab selector (the bar only — parents render content per `modelValue`).
 * Built as an accessible button group rather than UTabs because this is a pure
 * selector with a simple {tabs, modelValue} + @update:modelValue contract.
 */
export interface PageTab {
  key: string
  label: string
}

defineProps<{
  tabs: PageTab[]
  modelValue: string
}>()

const emit = defineEmits<{ 'update:modelValue': [key: string] }>()
</script>

<template>
  <div role="tablist" class="flex gap-1 border-b border-line">
    <button
      v-for="tab in tabs"
      :key="tab.key"
      type="button"
      role="tab"
      :aria-selected="tab.key === modelValue"
      class="-mb-px border-b-2 px-4 py-2 text-sm font-semibold transition-colors"
      :class="
        tab.key === modelValue
          ? 'border-primary text-ink'
          : 'border-transparent text-muted hover:text-ink-soft'
      "
      @click="emit('update:modelValue', tab.key)"
    >
      {{ tab.label }}
    </button>
  </div>
</template>
