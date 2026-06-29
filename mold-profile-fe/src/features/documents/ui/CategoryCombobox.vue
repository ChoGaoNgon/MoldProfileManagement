<script setup lang="ts">
import { computed } from 'vue'
import { useQuery } from '@tanstack/vue-query'
import { createLogger } from '@/shared/utils/logger'
import { fetchDocumentCategories, type DocumentCategoryOption } from '@/features/master-data/api/masterDataApi'

const log = createLogger('category-combobox')

const props = defineProps<{
  modelValue: string
  disabled?: boolean
}>()

const emit = defineEmits<{
  'update:modelValue': [value: string]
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

// Options {label, value}: hiển thị label, model/submit value. (api đã lọc value rỗng.)
const options = computed<DocumentCategoryOption[]>(() => categoriesData.value ?? [])

/**
 * Xử lý khi user chọn 1 option có sẵn trong dropdown.
 * UInputMenu với items string[] emit string theo GetModelValue.
 */
function onSelect(value: string): void {
  emit('update:modelValue', value)
}

/**
 * Xử lý khi user gõ giá trị chưa có trong danh sách và xác nhận tạo mới.
 * BE sẽ auto-create master_data entry qua resolveOrCreate khi lưu tài liệu —
 * FE chỉ cần truyền value string như bình thường.
 */
function onCreate(item: string): void {
  log.info('category:create', { item })
  emit('update:modelValue', item)
}
</script>

<template>
  <!--
    UInputMenu: combobox cho phép chọn option có sẵn HOẶC gõ value mới.
    createItem: hiện option "Tạo: {text}" khi search term chưa khớp bất kỳ option nào.
    @create: emit string → wire vào form state; BE resolveOrCreate khi lưu tài liệu.
  -->
  <UInputMenu
    :model-value="props.modelValue || undefined"
    :items="options"
    value-key="value"
    label-key="label"
    :disabled="disabled || isLoading"
    :placeholder="isLoading ? 'Đang tải danh mục...' : 'Nhập hoặc chọn danh mục'"
    :create-item="true"
    aria-label="Danh mục tài liệu"
    :ui="{ content: 'z-[60]' }"
    @update:model-value="onSelect"
    @create="onCreate"
  />
</template>
