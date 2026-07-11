<script setup lang="ts">
import { ref, onMounted, onUnmounted } from 'vue'
import type { RepairFileItem } from '@/entities/repair'
import { fetchRepairFileBlob } from '../api/repairApi'
import AppIcon from '@/shared/components/AppIcon.vue'
import { createLogger } from '@/shared/utils/logger'

// Gallery ảnh phiếu sửa chữa — cùng cơ chế fetch-blob→objectURL→lightbox với HandoverFileThumb/TrialFileThumb
// (endpoint yêu cầu Bearer token nên KHÔNG dùng thẳng làm <img src>).
const props = defineProps<{ repairId: number; file: RepairFileItem }>()
const log = createLogger('repair-file-thumb')
const src = ref<string>('')
const failed = ref(false)
const lightbox = ref(false)

onMounted(async () => {
  if (!props.file.isImage) return
  try {
    const blob = await fetchRepairFileBlob(props.repairId, props.file.fileId)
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
    const blob = await fetchRepairFileBlob(props.repairId, props.file.fileId)
    const url = URL.createObjectURL(blob)
    const a = document.createElement('a')
    a.href = url
    a.download = props.file.name
    document.body.appendChild(a)
    a.click()
    a.remove()
    URL.revokeObjectURL(url)
  } catch (err) {
    log.warn('downloadFailed', { fileId: props.file.fileId, err })
  }
}
</script>

<template>
  <template v-if="file.isImage">
    <button v-if="src" type="button" class="block h-16 w-16 overflow-hidden rounded border border-line" @click="lightbox = true">
      <img :src="src" :alt="file.name" class="h-full w-full object-cover" />
    </button>
    <div v-else-if="failed" class="flex h-16 w-16 items-center justify-center rounded border border-line text-[11px] text-muted">Ảnh lỗi</div>
    <div v-else class="h-16 w-16 animate-pulse rounded border border-line bg-surface" />
    <Teleport to="body">
      <div v-if="lightbox" class="fixed inset-0 z-[60] flex items-center justify-center bg-black/70 p-6" @click="lightbox = false">
        <img :src="src" :alt="file.name" class="max-h-[90vh] max-w-[90vw] object-contain" />
      </div>
    </Teleport>
  </template>
  <button v-else type="button" class="flex items-center gap-1.5 rounded border border-line px-2 py-1 text-[12px] text-ink hover:bg-surface" @click="download">
    <AppIcon name="description" :size="16" />{{ file.name }}
  </button>
</template>
