<script setup lang="ts">
import { ref, computed } from 'vue'
import { createLogger } from '@/shared/utils/logger'
import { useAuthSession } from '@/features/auth/composables/useAuthSession'
import { useDocuments, DocumentList, DocumentFormModal } from '@/features/documents'

const log = createLogger('documents-page')

const { hasPermission } = useAuthSession()
const canCreate = computed(() => hasPermission('document.create'))

const { documents, isLoading, isError } = useDocuments()

// Tìm kiếm client-side theo tên tài liệu
const searchQuery = ref('')
const filteredDocuments = computed(() => {
  const q = searchQuery.value.trim().toLowerCase()
  if (!q) return documents.value
  return documents.value.filter((d) => d.name.toLowerCase().includes(q))
})

// Modal tạo tài liệu
const showCreateModal = ref(false)

function onCreateDone(): void {
  showCreateModal.value = false
  log.info('createModal:done')
  // Queries đã được invalidate bởi useDocumentUpload bên trong modal
}
</script>

<template>
  <div class="flex flex-col gap-5 p-5">
    <!-- Tiêu đề trang + thanh công cụ -->
    <div class="flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-between">
      <h1 class="text-xl font-bold text-ink">Thư viện tài liệu</h1>
      <div class="flex items-center gap-2">
        <!-- Tìm kiếm theo tên (client-side) -->
        <UInput
          v-model="searchQuery"
          placeholder="Tìm theo tên tài liệu..."
          icon="i-lucide-search"
          class="w-64"
          aria-label="Tìm kiếm tài liệu"
        />
        <!-- Nút tạo tài liệu mới (document.create) -->
        <UButton
          v-if="canCreate"
          icon="i-lucide-plus"
          aria-label="Thêm tài liệu mới"
          @click="showCreateModal = true"
        >
          Thêm tài liệu
        </UButton>
      </div>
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
      description="Vui lòng tải lại trang hoặc liên hệ quản trị viên."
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
      <p v-else class="text-sm text-muted">Chưa có tài liệu nào. Bắt đầu bằng cách thêm tài liệu mới.</p>
      <UButton v-if="canCreate && !searchQuery" icon="i-lucide-plus" @click="showCreateModal = true">
        Thêm tài liệu
      </UButton>
    </div>

    <!-- Danh sách tài liệu nhóm theo category -->
    <DocumentList v-else :documents="filteredDocuments" />

    <!-- Modal tạo tài liệu mới -->
    <DocumentFormModal
      v-if="showCreateModal"
      :open="showCreateModal"
      mode="create"
      @close="showCreateModal = false"
      @done="onCreateDone"
    />
  </div>
</template>
