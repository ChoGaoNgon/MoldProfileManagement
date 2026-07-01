<script setup lang="ts">
import { computed } from 'vue'
import { useQuery } from '@tanstack/vue-query'
import { fetchDocumentCategories, type DocumentCategoryOption } from '@/features/master-data/api/masterDataApi'

const props = defineProps<{
  /** ID danh mục (master_data.id) đang được chọn; null = chưa chọn. */
  modelValue: number | null
  disabled?: boolean
}>()

const emit = defineEmits<{
  'update:modelValue': [value: number | null]
}>()

const { data: categoriesData, isLoading } = useQuery({
  queryKey: ['document-categories'] as const,
  queryFn: fetchDocumentCategories,
  /**
   * Cache 5 phút — danh mục tài liệu ít thay đổi trong phiên làm việc.
   * Tránh refetch mỗi lần modal tài liệu mở.
   */
  staleTime: 5 * 60 * 1000,
})

// Options {id, label}: định danh theo id, hiển thị label.
const options = computed<DocumentCategoryOption[]>(() => categoriesData.value ?? [])

/**
 * Xử lý khi user chọn option từ dropdown.
 * UInputMenu với value-key="id" emit số id của item được chọn.
 *
 * Edge case: nếu tài liệu đang gắn danh mục inactive/đã xoá,
 * danh mục đó không có trong options → combobox hiện rỗng,
 * user phải chọn lại. Chấp nhận (spec edge case minor).
 */
function onSelect(id: number | null | undefined): void {
  emit('update:modelValue', id ?? null)
}
</script>

<template>
  <!--
    Danh mục chỉ-chọn (read-only combobox): KHÔNG tạo mới tại đây.
    Quản lý danh mục → màn Master Data (master.manage).
    value-key="id": model-value lưu id (number), label-key="label": hiển thị label.
  -->
  <UInputMenu
    :model-value="props.modelValue ?? undefined"
    :items="options"
    value-key="id"
    label-key="label"
    :disabled="disabled || isLoading"
    :placeholder="isLoading ? 'Đang tải danh mục...' : 'Chọn danh mục'"
    aria-label="Danh mục tài liệu"
    :ui="{ content: 'z-[60]' }"
    @update:model-value="onSelect"
  />
</template>
