<script setup lang="ts">
import { ref, computed } from 'vue'
import { useQuery, useQueryClient } from '@tanstack/vue-query'
import { createLogger } from '@/shared/utils/logger'
import { getApiErrorMessage } from '@/shared/api/apiError'
import { useAuthSession } from '@/features/auth/composables/useAuthSession'
import ModalShell from '@/shared/components/ModalShell.vue'
import {
  deleteDocument,
  deleteVersion,
  downloadVersion,
  getDocument,
} from '../api/documentApi'
import type { DocItem, DocStatus, DocVersion } from '../api/documentApi'
import { useDocumentUpload } from '../model/useDocumentUpload'
import DocumentFormModal from './DocumentFormModal.vue'
import VersionUploadModal from './VersionUploadModal.vue'

const log = createLogger('document-row')

const props = defineProps<{
  item: DocItem
  /**
   * Ngữ cảnh khuôn.
   * - Có giá trị → gọi endpoint `/molds/{moldId}/documents/*`, kiểm quyền `mold.document.*`.
   * - Không có → endpoint `/documents/*`, kiểm quyền `document.*` (thư viện chung).
   */
  moldId?: number
}>()

const qc = useQueryClient()
const { hasPermission } = useAuthSession()

/**
 * Phân quyền theo ngữ cảnh:
 * - Khuôn (moldId có giá trị): tất cả thao tác ghi đều kiểm `mold.document.edit`.
 * - Chung (không moldId): giữ nguyên 3 quyền độc lập của thư viện (#42).
 */
const canCreate = computed(() =>
  props.moldId != null ? hasPermission('mold.document.edit') : hasPermission('document.create'),
)
const canUpload = computed(() =>
  props.moldId != null ? hasPermission('mold.document.edit') : hasPermission('document.upload'),
)
const canDelete = computed(() =>
  props.moldId != null ? hasPermission('mold.document.edit') : hasPermission('document.delete'),
)

// === Lịch sử phiên bản (lazy — chỉ fetch khi toggle mở) ===
const showHistory = ref(false)
const { data: detail, isLoading: isLoadingHistory } = useQuery({
  // Key phân biệt ngữ cảnh: 'global' hoặc moldId số.
  queryKey: computed(() => ['document', props.moldId ?? 'global', props.item.documentId] as const),
  queryFn: () => getDocument(props.item.documentId, props.moldId),
  enabled: showHistory,
})

function toggleHistory(): void {
  showHistory.value = !showHistory.value
}

// === Retry version FAILED (state machine) ===
const { phase: retryPhase, uploadError: retryUploadError, retry: retryUpload } = useDocumentUpload()
const isRetrying = computed(() => retryPhase.value === 'processing')

async function handleRetry(): Promise<void> {
  if (!props.item.currentVersionId) return
  log.info('retry', { docId: props.item.documentId, vId: props.item.currentVersionId, moldId: props.moldId })
  await retryUpload(props.item.documentId, props.item.currentVersionId, props.moldId)
}

// === Tải file ===
const downloadingVersionId = ref<number | null>(null)

async function handleDownloadVersion(v: DocVersion): Promise<void> {
  downloadingVersionId.value = v.versionId
  try {
    await downloadVersion(props.item.documentId, v.versionId, v.originalName, props.moldId)
    log.info('download:ok', { docId: props.item.documentId, vId: v.versionId })
  } catch (err) {
    log.warn('download:failed', { vId: v.versionId, err })
  } finally {
    downloadingVersionId.value = null
  }
}

async function handleDownloadCurrent(): Promise<void> {
  if (!props.item.currentVersionId || !props.item.originalName) return
  downloadingVersionId.value = props.item.currentVersionId
  try {
    await downloadVersion(
      props.item.documentId,
      props.item.currentVersionId,
      props.item.originalName,
      props.moldId,
    )
    log.info('downloadCurrent:ok', { docId: props.item.documentId })
  } catch (err) {
    log.warn('downloadCurrent:failed', { err })
  } finally {
    downloadingVersionId.value = null
  }
}

// === Xóa tài liệu ===
const showDeleteDocConfirm = ref(false)
const isDeletingDoc = ref(false)
const deleteDocError = ref<string | null>(null)

async function confirmDeleteDoc(): Promise<void> {
  isDeletingDoc.value = true
  deleteDocError.value = null
  try {
    await deleteDocument(props.item.documentId, props.moldId)
    log.info('deleteDoc:ok', { docId: props.item.documentId, moldId: props.moldId })
    qc.invalidateQueries({ queryKey: ['documents', props.moldId ?? 'global'] })
    showDeleteDocConfirm.value = false
  } catch (err) {
    deleteDocError.value = getApiErrorMessage(err, 'Xóa tài liệu thất bại')
    log.warn('deleteDoc:failed', { docId: props.item.documentId, err })
  } finally {
    isDeletingDoc.value = false
  }
}

// === Xóa phiên bản ===
const pendingDeleteVersion = ref<DocVersion | null>(null)
const isDeletingVersion = ref(false)
const deleteVersionError = ref<string | null>(null)

async function confirmDeleteVersion(): Promise<void> {
  if (!pendingDeleteVersion.value) return
  isDeletingVersion.value = true
  deleteVersionError.value = null
  try {
    await deleteVersion(props.item.documentId, pendingDeleteVersion.value.versionId, props.moldId)
    log.info('deleteVersion:ok', { docId: props.item.documentId, vId: pendingDeleteVersion.value.versionId })
    qc.invalidateQueries({ queryKey: ['documents', props.moldId ?? 'global'] })
    qc.invalidateQueries({ queryKey: ['document', props.moldId ?? 'global', props.item.documentId] })
    pendingDeleteVersion.value = null
  } catch (err) {
    deleteVersionError.value = getApiErrorMessage(err, 'Xóa phiên bản thất bại')
    log.warn('deleteVersion:failed', { err })
  } finally {
    isDeletingVersion.value = false
  }
}

// === Modals ===
const showEditModal = ref(false)
const showVersionUpload = ref(false)

function onEditDone(): void {
  showEditModal.value = false
  qc.invalidateQueries({ queryKey: ['documents', props.moldId ?? 'global'] })
}

function onVersionDone(): void {
  showVersionUpload.value = false
  // queries đã được invalidate bởi useDocumentUpload sau khi poll READY
}

// === Helpers hiển thị ===
type BadgeColor = 'neutral' | 'warning' | 'success' | 'error'

const STATUS_META: Record<DocStatus, { color: BadgeColor; label: string }> = {
  STORED: { color: 'neutral', label: 'Đã lưu' },
  PROCESSING: { color: 'warning', label: 'Đang xử lý' },
  READY: { color: 'success', label: 'Sẵn sàng' },
  FAILED: { color: 'error', label: 'Thất bại' },
}

const EXT_COLOR: Record<string, BadgeColor> = {
  PDF: 'error',
  DOC: 'neutral',
  DOCX: 'neutral',
  XLS: 'success',
  XLSX: 'success',
  DWG: 'warning',
}

function extColor(ext: string | null | undefined): BadgeColor {
  return EXT_COLOR[(ext ?? '').toUpperCase()] ?? 'neutral'
}

function formatDate(iso: string | null | undefined): string {
  if (!iso) return '—'
  try {
    return new Date(iso).toLocaleDateString('vi-VN', {
      day: '2-digit',
      month: '2-digit',
      year: 'numeric',
    })
  } catch {
    return iso
  }
}

function formatSize(bytes: number | null | undefined): string {
  if (!bytes) return '—'
  if (bytes < 1024) return `${bytes} B`
  if (bytes < 1024 * 1024) return `${(bytes / 1024).toFixed(1)} KB`
  return `${(bytes / (1024 * 1024)).toFixed(1)} MB`
}
</script>

<template>
  <div class="flex flex-col overflow-hidden rounded-lg border border-line bg-white">
    <!-- Main row -->
    <div class="flex flex-wrap items-center gap-3 px-3 py-2.5">
      <!-- Badge loại file -->
      <UBadge
        :color="extColor(item.ext)"
        variant="subtle"
        class="shrink-0 font-mono text-xs uppercase"
      >
        {{ item.ext ?? '—' }}
      </UBadge>

      <!-- Tên + phiên bản hiện hành -->
      <div class="min-w-0 flex-1">
        <p class="truncate text-sm font-semibold text-ink" :title="item.name">{{ item.name }}</p>
        <p v-if="item.currentVersionNo" class="text-xs text-muted">
          v{{ item.currentVersionNo }} · {{ formatDate(item.currentCreatedAt) }} · {{ item.currentCreatedBy }}
        </p>
        <p v-else class="text-xs text-muted">Chưa có phiên bản</p>
      </div>

      <!-- Badge trạng thái xử lý -->
      <UBadge
        v-if="item.status"
        :color="STATUS_META[item.status].color"
        variant="subtle"
        class="shrink-0"
      >
        {{ STATUS_META[item.status].label }}
      </UBadge>

      <!-- Indicator retry đang xử lý -->
      <div v-if="isRetrying" class="flex shrink-0 items-center gap-1 text-xs text-warning">
        <UIcon name="i-lucide-loader-circle" class="size-3 animate-spin" aria-hidden="true" />
        <span>Xử lý lại...</span>
      </div>

      <!-- Nút hành động -->
      <div class="flex shrink-0 flex-wrap items-center gap-1">
        <!-- Tải phiên bản hiện hành (chỉ khi READY) -->
        <UButton
          v-if="item.status === 'READY' && item.currentVersionId"
          size="xs"
          color="neutral"
          variant="ghost"
          icon="i-lucide-download"
          :loading="downloadingVersionId === item.currentVersionId"
          aria-label="Tải phiên bản hiện hành"
          @click="handleDownloadCurrent"
        >
          Tải
        </UButton>

        <!-- Toggle lịch sử phiên bản -->
        <UButton
          size="xs"
          color="neutral"
          variant="ghost"
          :icon="showHistory ? 'i-lucide-chevron-up' : 'i-lucide-history'"
          :aria-label="showHistory ? 'Ẩn lịch sử' : 'Xem lịch sử phiên bản'"
          @click="toggleHistory"
        >
          Lịch sử ({{ item.versionCount }})
        </UButton>

        <!-- Thêm phiên bản (document.upload hoặc mold.document.edit) -->
        <UButton
          v-if="canUpload"
          size="xs"
          color="neutral"
          variant="ghost"
          icon="i-lucide-plus"
          aria-label="Thêm phiên bản mới"
          @click="showVersionUpload = true"
        >
          Phiên bản
        </UButton>

        <!-- Sửa tên/danh mục (document.create hoặc mold.document.edit) -->
        <UButton
          v-if="canCreate"
          size="xs"
          color="neutral"
          variant="ghost"
          icon="i-lucide-pencil"
          aria-label="Sửa thông tin tài liệu"
          @click="showEditModal = true"
        >
          Sửa
        </UButton>

        <!-- Retry khi FAILED (document.upload hoặc mold.document.edit) -->
        <UButton
          v-if="item.status === 'FAILED' && canUpload && !isRetrying"
          size="xs"
          color="warning"
          variant="ghost"
          icon="i-lucide-refresh-cw"
          aria-label="Xử lý lại phiên bản thất bại"
          @click="handleRetry"
        >
          Thử lại
        </UButton>

        <!-- Xóa tài liệu (document.delete hoặc mold.document.edit) -->
        <UButton
          v-if="canDelete"
          size="xs"
          color="error"
          variant="ghost"
          icon="i-lucide-trash-2"
          aria-label="Xóa tài liệu"
          @click="showDeleteDocConfirm = true"
        />
      </div>
    </div>

    <!-- Lỗi retry -->
    <UAlert
      v-if="retryUploadError && retryPhase === 'failed'"
      class="mx-3 mb-2"
      color="error"
      variant="subtle"
      icon="i-lucide-triangle-alert"
      title="Xử lý lại thất bại"
      :description="retryUploadError"
    />

    <!-- Bảng lịch sử phiên bản (mở khi toggle) -->
    <div v-if="showHistory" class="border-t border-line px-3 py-3">
      <p v-if="isLoadingHistory" class="text-xs text-muted">Đang tải lịch sử...</p>
      <p v-else-if="!detail?.versions.length" class="text-xs text-muted">Chưa có phiên bản nào</p>
      <div v-else class="overflow-x-auto">
        <table class="w-full text-xs">
          <thead>
            <tr class="text-left text-muted">
              <th class="pb-1.5 pr-3 font-medium">Phiên bản</th>
              <th class="pb-1.5 pr-3 font-medium">Ngày</th>
              <th class="pb-1.5 pr-3 font-medium">Ghi chú</th>
              <th class="pb-1.5 pr-3 font-medium">Người tạo</th>
              <th class="pb-1.5 pr-3 font-medium">Dung lượng</th>
              <th class="pb-1.5 font-medium">Trạng thái</th>
              <th class="pb-1.5" />
            </tr>
          </thead>
          <tbody>
            <tr
              v-for="(v, idx) in detail.versions"
              :key="v.versionId"
              class="border-t border-line/50"
            >
              <td class="py-1.5 pr-3">
                <div class="flex items-center gap-1.5">
                  <span class="font-medium text-ink">v{{ v.versionNo }}</span>
                  <!-- Tag "Hiện hành" cho phiên bản đầu tiên (version_no lớn nhất) -->
                  <UBadge v-if="idx === 0" size="xs" color="neutral" variant="subtle">
                    Hiện hành
                  </UBadge>
                </div>
              </td>
              <td class="py-1.5 pr-3 text-muted">{{ formatDate(v.createdAt) }}</td>
              <td class="py-1.5 pr-3 text-muted">{{ v.note ?? '—' }}</td>
              <td class="py-1.5 pr-3 text-muted">{{ v.createdBy }}</td>
              <td class="py-1.5 pr-3 text-muted">{{ formatSize(v.sizeBytes) }}</td>
              <td class="py-1.5 pr-3">
                <UBadge :color="STATUS_META[v.status].color" size="xs" variant="subtle">
                  {{ STATUS_META[v.status].label }}
                </UBadge>
              </td>
              <td class="py-1.5">
                <div class="flex items-center gap-1">
                  <!-- Tải phiên bản này (chỉ khi READY) -->
                  <UButton
                    v-if="v.status === 'READY'"
                    size="xs"
                    color="neutral"
                    variant="ghost"
                    icon="i-lucide-download"
                    :loading="downloadingVersionId === v.versionId"
                    :aria-label="`Tải phiên bản v${v.versionNo}`"
                    @click="handleDownloadVersion(v)"
                  />
                  <!-- Xóa phiên bản (document.delete hoặc mold.document.edit) -->
                  <UButton
                    v-if="canDelete"
                    size="xs"
                    color="error"
                    variant="ghost"
                    icon="i-lucide-trash-2"
                    :aria-label="`Xóa phiên bản v${v.versionNo}`"
                    @click="pendingDeleteVersion = v"
                  />
                </div>
              </td>
            </tr>
          </tbody>
        </table>
      </div>
    </div>

    <!-- Modal xác nhận xóa tài liệu -->
    <ModalShell
      :open="showDeleteDocConfirm"
      title="Xác nhận xóa tài liệu"
      :width="420"
      @close="showDeleteDocConfirm = false"
    >
      <p class="text-sm text-ink">
        Bạn có chắc muốn xóa tài liệu
        <strong class="font-semibold">{{ item.name }}</strong>
        và toàn bộ phiên bản của nó không?
      </p>
      <UAlert
        v-if="deleteDocError"
        class="mt-2"
        color="error"
        variant="subtle"
        icon="i-lucide-triangle-alert"
        title="Xóa thất bại"
        :description="deleteDocError"
      />
      <template #footer>
        <UButton
          color="neutral"
          variant="ghost"
          :disabled="isDeletingDoc"
          @click="showDeleteDocConfirm = false"
        >
          Hủy
        </UButton>
        <UButton color="error" :loading="isDeletingDoc" @click="confirmDeleteDoc">
          Xóa
        </UButton>
      </template>
    </ModalShell>

    <!-- Modal xác nhận xóa phiên bản -->
    <ModalShell
      :open="pendingDeleteVersion !== null"
      title="Xác nhận xóa phiên bản"
      :width="420"
      @close="pendingDeleteVersion = null"
    >
      <p class="text-sm text-ink">
        Bạn có chắc muốn xóa phiên bản
        <strong class="font-semibold">v{{ pendingDeleteVersion?.versionNo }}</strong>
        của tài liệu này không?
      </p>
      <UAlert
        v-if="deleteVersionError"
        class="mt-2"
        color="error"
        variant="subtle"
        icon="i-lucide-triangle-alert"
        title="Xóa thất bại"
        :description="deleteVersionError"
      />
      <template #footer>
        <UButton
          color="neutral"
          variant="ghost"
          :disabled="isDeletingVersion"
          @click="pendingDeleteVersion = null"
        >
          Hủy
        </UButton>
        <UButton color="error" :loading="isDeletingVersion" @click="confirmDeleteVersion">
          Xóa
        </UButton>
      </template>
    </ModalShell>

    <!-- Modal sửa tài liệu (edit mode) -->
    <DocumentFormModal
      v-if="showEditModal"
      :open="showEditModal"
      mode="edit"
      :document-id="item.documentId"
      :initial-name="item.name"
      :initial-category-id="item.categoryId ?? null"
      :mold-id="moldId"
      @close="showEditModal = false"
      @done="onEditDone"
    />

    <!-- Modal thêm phiên bản -->
    <VersionUploadModal
      v-if="showVersionUpload"
      :open="showVersionUpload"
      :document-id="item.documentId"
      :document-name="item.name"
      :mold-id="moldId"
      @close="showVersionUpload = false"
      @done="onVersionDone"
    />
  </div>
</template>
