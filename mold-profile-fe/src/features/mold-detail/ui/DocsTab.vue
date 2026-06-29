<script setup lang="ts">
import { ref, computed } from 'vue'
import { createLogger } from '@/shared/utils/logger'
import { useAuthSession } from '@/features/auth/composables/useAuthSession'
import { useDocuments, DocumentList, DocumentFormModal } from '@/features/documents'

const log = createLogger('docs-tab')

const props = defineProps<{
  /** ID khuôn — dùng để gọi endpoint `/molds/{moldId}/documents` và kiểm quyền `mold.document.*`. */
  moldId: number
}>()

const { hasPermission } = useAuthSession()

/**
 * Quyền ghi trong tab tài liệu khuôn: gộp create/upload/delete vào một quyền `mold.document.edit`.
 * Quyền xem (`mold.document.view`) được kiểm bởi BE; FE ẩn nút ghi khi thiếu edit.
 */
const canEdit = computed(() => hasPermission('mold.document.edit'))

const { documents, isLoading, isError } = useDocuments(props.moldId)

// Tìm kiếm client-side theo tên tài liệu
const searchQuery = ref('')
const filteredDocuments = computed(() => {
  const q = searchQuery.value.trim().toLowerCase()
  if (!q) return documents.value
  return documents.value.filter((d) => d.name.toLowerCase().includes(q))
})

const showCreateModal = ref(false)

function onCreateDone(): void {
  showCreateModal.value = false
  log.info('createDone', { moldId: props.moldId })
  // Queries đã được invalidate bởi useDocumentUpload bên trong modal
}
</script>

<template>
  <div class="flex flex-col gap-5 pt-4">
    <!-- Thanh tìm kiếm + nút thêm tài liệu -->
    <div class="flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-between">
      <UInput
        v-model="searchQuery"
        placeholder="Tìm theo tên tài liệu..."
        icon="i-lucide-search"
        class="w-64"
        aria-label="Tìm kiếm tài liệu"
      />
      <UButton
        v-if="canEdit"
        icon="i-lucide-plus"
        aria-label="Thêm tài liệu mới"
        @click="showCreateModal = true"
      >
        Thêm tài liệu
      </UButton>
    </div>

    <!-- Loading state -->
    <div v-if="isLoading" class="flex items-center gap-2 py-10 text-sm text-muted">
      <UIcon name="i-lucide-loader-circle" class="size-5 animate-spin" aria-hidden="true" />
      <span>Đang tải danh sách tài liệu...</span>
    </div>

    <!-- Lỗi fetch -->
    <UAlert
      v-else-if="isError"
      color="error"
      variant="subtle"
      icon="i-lucide-triangle-alert"
      title="Không tải được danh sách tài liệu"
      description="Vui lòng thử lại hoặc liên hệ quản trị viên."
    />

    <!-- Empty state -->
    <div
      v-else-if="!filteredDocuments.length"
      class="flex flex-col items-center gap-3 rounded-xl border border-line bg-white py-16 text-center"
    >
      <UIcon name="i-lucide-folder-open" class="size-10 text-muted" aria-hidden="true" />
      <p v-if="searchQuery" class="text-sm text-muted">
        Không tìm thấy tài liệu nào khớp với "<strong>{{ searchQuery }}</strong>"
      </p>
      <p v-else class="text-sm text-muted">Chưa có tài liệu nào cho khuôn này.</p>
      <UButton v-if="canEdit && !searchQuery" icon="i-lucide-plus" @click="showCreateModal = true">
        Thêm tài liệu
      </UButton>
    </div>

    <!-- Danh sách tài liệu nhóm theo category -->
    <DocumentList v-else :documents="filteredDocuments" :mold-id="moldId" />

    <!-- Modal tạo tài liệu mới -->
    <DocumentFormModal
      v-if="showCreateModal"
      :open="showCreateModal"
      mode="create"
      :mold-id="moldId"
      @close="showCreateModal = false"
      @done="onCreateDone"
    />
  </div>
</template>
