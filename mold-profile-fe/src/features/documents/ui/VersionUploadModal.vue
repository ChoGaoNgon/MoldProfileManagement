<script setup lang="ts">
import { ref, computed, watch } from 'vue'
import ModalShell from '@/shared/components/ModalShell.vue'
import { createLogger } from '@/shared/utils/logger'
import { useDocumentUpload } from '../model/useDocumentUpload'

const log = createLogger('version-upload-modal')

const props = defineProps<{
  open: boolean
  documentId: number
  documentName: string
  /**
   * Ngữ cảnh khuôn: truyền để addVersion gọi đúng endpoint khuôn.
   * Không truyền → endpoint thư viện chung.
   */
  moldId?: number
}>()

const emit = defineEmits<{
  close: []
  done: []
}>()

const selectedFile = ref<File | null>(null)
const note = ref('')
const clientError = ref<string | null>(null)

const ALLOWED_EXT = new Set(['pdf', 'doc', 'docx', 'xls', 'xlsx', 'dwg'])
const MAX_SIZE_BYTES = 209_715_200 // 200 MB

const { progress, phase, uploadError, start } = useDocumentUpload()

const isUploading = computed(() => phase.value === 'uploading')
const isProcessing = computed(() => phase.value === 'processing')
const isBusy = computed(() => isUploading.value || isProcessing.value)

// Reset form mỗi khi modal mở
watch(
  () => props.open,
  (isOpen) => {
    if (isOpen) {
      selectedFile.value = null
      note.value = ''
      clientError.value = null
      phase.value = 'idle'
      uploadError.value = null
      progress.value = 0
    }
  },
  { immediate: true },
)

// Tự đóng khi upload + poll thành công (READY)
watch(phase, (p) => {
  if (p === 'ready') {
    log.info('versionReady:close', { documentId: props.documentId, moldId: props.moldId })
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
  if (!selectedFile.value) {
    clientError.value = 'Vui lòng chọn file'
    return
  }
  log.info('addVersion', { documentId: props.documentId, fileName: selectedFile.value.name, moldId: props.moldId })
  await start(props.documentId, selectedFile.value, note.value.trim(), props.moldId)
}

function handleClose(): void {
  if (isBusy.value) return
  emit('close')
}
</script>

<template>
  <ModalShell
    :open="open"
    :title="`Thêm phiên bản — ${documentName}`"
    :width="460"
    @close="handleClose"
  >
    <form class="flex flex-col gap-4" @submit.prevent="handleSubmit">
      <!-- Chọn file -->
      <div class="flex flex-col gap-1">
        <label class="text-xs font-semibold text-ink-soft">
          File tài liệu <span class="text-error">*</span>
        </label>
        <input
          type="file"
          accept=".pdf,.doc,.docx,.xls,.xlsx,.dwg"
          :disabled="isBusy"
          aria-label="Chọn file phiên bản"
          class="block w-full text-sm text-ink file:mr-3 file:cursor-pointer file:rounded file:border-0 file:bg-neutral-100 file:px-3 file:py-1.5 file:text-xs file:font-medium file:text-ink hover:file:bg-neutral-200 disabled:opacity-50"
          @change="onFileChange"
        />
        <p class="text-xs text-muted">Cho phép: pdf, doc, docx, xls, xlsx, dwg — tối đa 200 MB</p>
        <p v-if="selectedFile" class="text-xs text-success">
          Đã chọn: <strong>{{ selectedFile.name }}</strong>
          ({{ (selectedFile.size / 1024 / 1024).toFixed(1) }} MB)
        </p>
      </div>

      <!-- Ghi chú phiên bản -->
      <div class="flex flex-col gap-1">
        <label class="text-xs font-semibold text-ink-soft">Ghi chú phiên bản</label>
        <textarea
          v-model="note"
          rows="2"
          :disabled="isBusy"
          placeholder="Mô tả thay đổi trong phiên bản này..."
          class="rounded-md border border-line px-2.5 py-1.5 text-sm focus:border-primary focus:outline-none disabled:opacity-50"
        />
      </div>

      <!-- Thanh tiến trình upload -->
      <div v-if="isUploading" class="flex flex-col gap-1.5">
        <div class="flex items-center justify-between text-xs text-muted">
          <span>Đang tải file lên...</span>
          <span>{{ progress }}%</span>
        </div>
        <UProgress :value="progress" />
      </div>

      <!-- Trạng thái xử lý async (poll) -->
      <div v-if="isProcessing" class="flex items-center gap-2 text-sm text-warning">
        <UIcon name="i-lucide-loader-circle" class="size-4 animate-spin" aria-hidden="true" />
        <span>Đang xử lý file...</span>
      </div>

      <!-- Lỗi client -->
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
        title="Tải phiên bản thất bại"
        :description="uploadError"
      />
    </form>

    <template #footer>
      <UButton color="neutral" variant="ghost" :disabled="isBusy" @click="handleClose">
        Hủy
      </UButton>
      <UButton :loading="isBusy" :disabled="isBusy" @click="handleSubmit">
        Tải phiên bản lên
      </UButton>
    </template>
  </ModalShell>
</template>
