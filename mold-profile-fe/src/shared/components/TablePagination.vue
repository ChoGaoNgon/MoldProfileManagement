<script setup lang="ts">
import { computed } from 'vue'
import AppButton from './AppButton.vue'

// Named so DataTable's tests (and any parent) can locate it via findComponent.
defineOptions({ name: 'TablePagination' })

const props = defineProps<{
  page: number
  pageSize: number
  total: number
}>()

const emit = defineEmits<{ 'update:page': [page: number] }>()

const totalPages = computed<number>(() => Math.max(1, Math.ceil(props.total / props.pageSize)))
const rangeStart = computed<number>(() =>
  props.total === 0 ? 0 : (props.page - 1) * props.pageSize + 1,
)
const rangeEnd = computed<number>(() => Math.min(props.page * props.pageSize, props.total))

function go(target: number): void {
  if (target < 1 || target > totalPages.value || target === props.page) return
  emit('update:page', target)
}
</script>

<template>
  <div class="flex items-center justify-between gap-4 text-[13px] text-muted">
    <span>{{ rangeStart }}–{{ rangeEnd }} / {{ total }}</span>
    <div class="flex items-center gap-1">
      <AppButton
        variant="secondary"
        size="sm"
        icon="chevron_left"
        aria-label="Trang trước"
        :disabled="page <= 1"
        @click="go(page - 1)"
      />
      <span class="px-2 font-medium text-ink-soft">{{ page }} / {{ totalPages }}</span>
      <AppButton
        variant="secondary"
        size="sm"
        icon="chevron_right"
        aria-label="Trang sau"
        :disabled="page >= totalPages"
        @click="go(page + 1)"
      />
    </div>
  </div>
</template>
