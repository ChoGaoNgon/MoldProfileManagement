<script setup lang="ts">
import { ref, computed, watch } from 'vue'
import ModalShell from '@/shared/components/ModalShell.vue'
import { createLogger } from '@/shared/utils/logger'
import { getApiErrorMessage } from '@/shared/api/apiError'
import { updateDocument } from '../api/documentApi'
import type { DocItem } from '../api/documentApi'
import { useDocumentUpload } from '../model/useDocumentUpload'

const log = createLogger('doc-form-modal')

const props = defineProps<{
  open: boolean
  mode: 'create' | 'edit'
  documentId?: number
  initialName?: string
  initialCategory?: string
  /**
   * Ngữ cảnh khuôn: truyền để create/update gọi đúng endpoint khuôn.
   * Không truyền → endpoint thư viện chung.
   */
  moldId?: number
}>()

const emit = defineEmits<{
  close: []
  done: [item?: DocItem]
}>()

// === Form state ===
const name = ref('')
const category = ref('')
const selectedFile = ref<File | null>(null)
const clientError = ref<string | null>(null)
const saveError = ref<string | null>(null)
const isSaving = ref(false)

const ALLOWED_EXT = new Set(['pdf', 'doc', 'docx', 'xls', 'xlsx', 'dwg'])
const MAX_SIZE_BYTES = 209_715_200 // 200 MB

/** Gợi ý danh mục phổ biến (có thể mở rộng từ Master Data sau). */
const CATEGORY_SUGGESTIONS = ['NMD', 'MOLD', 'HSK', 'QC', 'Bảo trì', 'Khác']

// === Upload state machine (chỉ hoạt động khi mode=create) ===
const { progress, phase, uploadError, create: uploadCreate } = useDocumentUpload()

const isUploading = computed(() => phase.value === 'uploading')
const isProcessing = computed(() => phase.value === 'processing')
const isBusy = computed(() => isUploading.value || isProcessing.value || isSaving.value)

// Reset form mỗi khi modal mở
watch(
  () => props.open,
  (isOpen) => {
    if (isOpen) {
      name.value = props.initialName ?? ''
      category.value = props.initialCategory ?? ''
      selectedFile.value = null
      clientError.value = null
      saveError.value = null
      isSaving.value = false
      phase.value = 'idle'
      uploadError.value = null
      progress.value = 0
    }
  },
  { immediate: true },
)

// Tự đóng modal khi upload hoàn tất thành công
watch(phase, (p) => {
  if (p === 'ready') {
    log.info('uploadReady:close', { mode: props.mode })
    emit('done')
  }
})

function onFileChange(event: Event): void {
  const input = event.target as HTMLInputElement
  const file = input.files?.[0]
  if (!file) return
  clientError.value = null
  const ext = file.name.split('.').pop()?.toLowerCase() ?? ''
  if (!ALLOWED_EXT.has(ext)) {
    clientError.value = `Định dạng không hỗ trợ: .${ext}. Cho phép: pdf, doc, docx, xls, xlsx, dwg`
    selectedFile.value = null
    return
  }
  if (file.size > MAX_SIZE_BYTES) {
    const mb = (file.size / 1024 / 1024).toFixed(1)
    clientError.value = `File quá lớn (${mb} MB). Giới hạn: 200 MB`
    selectedFile.value = null
    return
  }
  selectedFile.value = file
}

async function handleSubmit(): Promise<void> {
  clientError.value = null
  saveError.value = null
  if (!name.value.trim()) {
    clientError.value = 'Tên tài liệu không được để trống'
    return
  }
  if (props.mode === 'create') {
    if (!selectedFile.value) {
      clientError.value = 'Vui lòng chọn file tài liệu'
      return
    }
    log.info('submitCreate', { name: name.value, moldId: props.moldId })
    // create() tự poll + emit done khi READY (qua watch phase)
    await uploadCreate(name.value.trim(), category.value.trim(), selectedFile.value, props.moldId)
  } else {
    if (!props.documentId) return
    isSaving.value = true
    try {
      await updateDocument(props.documentId, name.value.trim(), category.value.trim(), props.moldId)
      log.info('submitEdit:ok', { documentId: props.documentId, moldId: props.moldId })
      emit('done')
    } catch (err) {
      saveError.value = getApiErrorMessage(err, 'Cập nhật tài liệu thất bại')
      log.warn('submitEdit:failed', { documentId: props.documentId, err })
    } finally {
      isSaving.value = false
    }
  }
}

function handleClose(): void {
  // Không cho đóng trong khi đang upload / poll
  if (isBusy.value) return
  emit('close')
}
</script>

<template>
  <ModalShell
    :open="open"
    :title="mode === 'create' ? 'Thêm tài liệu' : 'Sửa thông tin tài liệu'"
    :width="480"
    @close="handleClose"
  >
    <form class="flex flex-col gap-4" @submit.prevent="handleSubmit">
      <!-- Tên tài liệu -->
      <div class="flex flex-col gap-1">
        <label class="text-xs font-semibold text-ink-soft">
          Tên tài liệu <span class="text-error">*</span>
        </label>
        <UInput
          v-model="name"
          placeholder="Nhập tên tài liệu"
          :disabled="isBusy"
          aria-label="Tên tài liệu"
          maxlength="255"
        />
      </div>

      <!-- Danh mục (datalist gợi ý) -->
      <div class="flex flex-col gap-1">
        <label class="text-xs font-semibold text-ink-soft">Danh mục</label>
        <input
          v-model="category"
          list="doc-form-category-list"
          placeholder="Nhập hoặc chọn danh mục"
          :disabled="isBusy"
          maxlength="100"
          class="rounded-md border border-line px-2.5 py-1.5 text-sm focus:border-primary focus:outline-none disabled:opacity-50"
        />
        <datalist id="doc-form-category-list">
          <option v-for="s in CATEGORY_SUGGESTIONS" :key="s" :value="s" />
        </datalist>
      </div>

      <!-- Chọn file (chỉ khi tạo mới) -->
      <div v-if="mode === 'create'" class="flex flex-col gap-1">
        <label class="text-xs font-semibold text-ink-soft">
          File tài liệu <span class="text-error">*</span>
        </label>
        <input
          type="file"
          accept=".pdf,.doc,.docx,.xls,.xlsx,.dwg"
          :disabled="isBusy"
          aria-label="Chọn file tài liệu"
          class="block w-full text-sm text-ink file:mr-3 file:cursor-pointer file:rounded file:border-0 file:bg-neutral-100 file:px-3 file:py-1.5 file:text-xs file:font-medium file:text-ink hover:file:bg-neutral-200 disabled:opacity-50"
          @change="onFileChange"
        />
        <p class="text-xs text-muted">Cho phép: pdf, doc, docx, xls, xlsx, dwg — tối đa 200 MB</p>
        <p v-if="selectedFile" class="text-xs text-success">
          Đã chọn: <strong>{{ selectedFile.name }}</strong>
          ({{ (selectedFile.size / 1024 / 1024).toFixed(1) }} MB)
        </p>
      </div>

      <!-- Thanh tiến trình upload -->
      <div v-if="isUploading" class="flex flex-col gap-1.5">
        <div class="flex items-center justify-between text-xs text-muted">
          <span>Đang tải file lên...</span>
          <span>{{ progress }}%</span>
        </div>
        <UProgress :value="progress" />
      </div>

      <!-- Trạng thái xử lý async (poll checksum) -->
      <div v-if="isProcessing" class="flex items-center gap-2 text-sm text-warning">
        <UIcon name="i-lucide-loader-circle" class="size-4 animate-spin" aria-hidden="true" />
        <span>Đang xử lý file...</span>
      </div>

      <!-- Lỗi validate phía client -->
      <UAlert
        v-if="clientError"
        color="error"
        variant="subtle"
        icon="i-lucide-triangle-alert"
        :description="clientError"
      />

      <!-- Lỗi upload từ BE -->
      <UAlert
        v-if="uploadError && phase === 'failed'"
        color="error"
        variant="subtle"
        icon="i-lucide-triangle-alert"
        title="Tải file thất bại"
        :description="uploadError"
      />

      <!-- Lỗi cập nhật metadata (edit mode) -->
      <UAlert
        v-if="saveError"
        color="error"
        variant="subtle"
        icon="i-lucide-triangle-alert"
        title="Cập nhật thất bại"
        :description="saveError"
      />
    </form>

    <template #footer>
      <UButton color="neutral" variant="ghost" :disabled="isBusy" @click="handleClose">
        Hủy
      </UButton>
      <UButton :loading="isBusy" :disabled="isBusy" @click="handleSubmit">
        {{ mode === 'create' ? 'Tạo tài liệu' : 'Lưu' }}
      </UButton>
    </template>
  </ModalShell>
</template>
