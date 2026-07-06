<script setup lang="ts">
defineProps<{ label?: string; disabled?: boolean }>()
const model = defineModel<boolean>({ default: false })
</script>

<template>
  <label class="inline-flex cursor-pointer items-center gap-2 text-[13px] text-ink" :class="disabled ? 'cursor-not-allowed opacity-60' : ''">
    <input
      v-model="model"
      type="checkbox"
      :disabled="disabled"
      class="size-4 rounded border-line text-brand-500 outline-none focus:ring-0 focus-visible:outline-none accent-[#6b6fbf]"
    />
    <span v-if="label">{{ label }}</span>
  </label>
</template>
