<script setup lang="ts">
withDefaults(
  defineProps<{ type?: string; placeholder?: string; disabled?: boolean }>(),
  { type: 'text' },
)
const model = defineModel<string>({ default: '' })
</script>

<template>
  <input
    v-model="model"
    :type="type"
    :placeholder="placeholder"
    :disabled="disabled"
    class="w-full rounded-md border border-line bg-white px-[11px] py-[9px] text-[13px] text-ink outline-none placeholder:text-[#999999] focus:border-brand-500 disabled:cursor-not-allowed disabled:opacity-60"
  />
</template>
