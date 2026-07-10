<script setup lang="ts">
import { ref, onMounted, onUnmounted } from 'vue'
import type { TrialFile } from '@/entities/trial'
import { fetchHandoverFileBlob } from '../api/moldHandoverApi'
import { createLogger } from '@/shared/utils/logger'

// Hồ sơ bàn giao dùng chung kiểu file với thử khuôn (fileId/originalName/contentType/isImage).
const props = defineProps<{ file: TrialFile }>()
const log = createLogger('handover-file')
const src = ref<string>('')
const failed = ref(false)
const lightbox = ref(false)

onMounted(async () => {
  if (!props.file.isImage) return
  try {
    const blob = await fetchHandoverFileBlob(props.file.fileId)
    src.value = URL.createObjectURL(blob)
  } catch (err) {
    failed.value = true
    log.warn('loadImageFailed', { fileId: props.file.fileId, err })
  }
})
onUnmounted(() => {
  if (src.value) URL.revokeObjectURL(src.value)
})

async function download(): Promise<void> {
  try {
    const blob = await fetchHandoverFileBlob(props.file.fileId)
    const url = URL.createObjectURL(blob)
    const a = document.createElement('a')
    a.href = url; a.download = props.file.originalName
    document.body.appendChild(a); a.click(); a.remove(); URL.revokeObjectURL(url)
  } catch (err) { log.warn('downloadFailed', { fileId: props.file.fileId, err }) }
}
</script>

<template>
  <!-- Ảnh: thumbnail bấm mở lightbox -->
  <template v-if="file.isImage">
    <button v-if="src" type="button" class="block h-16 w-16 overflow-hidden rounded border border-line" @click="lightbox = true">
      <img :src="src" :alt="file.originalName" class="h-full w-full object-cover" />
    </button>
    <div v-else-if="failed" class="flex h-16 w-16 items-center justify-center rounded border border-line text-[11px] text-muted">Ảnh lỗi</div>
    <div v-else class="h-16 w-16 animate-pulse rounded border border-line bg-surface" />
    <Teleport to="body">
      <div v-if="lightbox" class="fixed inset-0 z-[60] flex items-center justify-center bg-black/70 p-6" @click="lightbox = false">
        <img :src="src" :alt="file.originalName" class="max-h-[90vh] max-w-[90vw] object-contain" />
      </div>
    </Teleport>
  </template>
  <!-- File thường: chip tải -->
  <button v-else type="button" class="flex items-center gap-1.5 rounded border border-line px-2 py-1 text-[12px] text-ink hover:bg-surface" @click="download">
    <span class="material-symbols-outlined text-[16px]">description</span>{{ file.originalName }}
  </button>
</template>
