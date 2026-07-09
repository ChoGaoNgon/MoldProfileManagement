<script setup lang="ts">
import { ref, computed, watch } from 'vue'
import AppInput from '@/shared/components/AppInput.vue'
import AppButton from '@/shared/components/AppButton.vue'
import AppIcon from '@/shared/components/AppIcon.vue'

/** 1 dòng "hiện trạng" đang soạn trong modal ghi nhận — file thô (chưa upload), khác `TrialCondition` (đọc từ BE). */
export interface ConditionRow {
  category: string
  description: string
  errorCode: string
  cause: string
  files: File[]
}

const props = withDefaults(defineProps<{ mode?: 'basic' | 'ng' }>(), { mode: 'ng' })
// basic (vd nhận bàn giao) không cần phân loại lỗi/nguyên nhân — chỉ trial (NG) mới cần.
const isNg = computed(() => props.mode === 'ng')

const model = defineModel<ConditionRow[]>({ default: () => [] })

/** Preview song song từng dòng (index khớp `model`) — tách khỏi model vì chỉ FE dùng để hiển thị + revoke objectURL. */
const previews = ref<{ name: string; url: string | null }[][]>([])

// Đồng bộ khi model bị thay thế toàn bộ từ bên ngoài (TrialRecordModal reset về [] khi mở lại modal).
// Chỉ can thiệp lúc lệch độ dài — thao tác nội bộ (addRow/removeRow/addFiles/removeFile) luôn cập nhật
// `previews` cùng lúc với `model` nên watcher no-op trong các trường hợp đó.
watch(model, (rows) => {
  if (rows.length !== previews.value.length) {
    previews.value.forEach((list) => list.forEach((p) => p.url && URL.revokeObjectURL(p.url)))
    previews.value = rows.map(() => [])
  }
})

function addRow(): void {
  model.value = [...model.value, { category: '', description: '', errorCode: '', cause: '', files: [] }]
  previews.value = [...previews.value, []]
}
function removeRow(i: number): void {
  previews.value[i]?.forEach((p) => p.url && URL.revokeObjectURL(p.url))
  model.value = model.value.filter((_, idx) => idx !== i)
  previews.value = previews.value.filter((_, idx) => idx !== i)
}
function update(i: number, key: keyof Omit<ConditionRow, 'files'>, val: string): void {
  model.value = model.value.map((r, idx) => (idx === i ? { ...r, [key]: val } : r))
}

/** Thêm file cho 1 dòng, sinh preview ảnh (mirror TrialRecordModal.addFiles). */
function addFiles(i: number, list: FileList | null | undefined): void {
  if (!list) return
  const added = Array.from(list)
  const addedPreviews = added.map((f) => ({ name: f.name, url: f.type.startsWith('image/') ? URL.createObjectURL(f) : null }))
  model.value = model.value.map((r, idx) => (idx === i ? { ...r, files: [...r.files, ...added] } : r))
  previews.value = previews.value.map((p, idx) => (idx === i ? [...p, ...addedPreviews] : p))
}
function onFileChange(i: number, e: Event): void {
  const input = e.target as HTMLInputElement
  addFiles(i, input.files)
  input.value = '' // cho phép chọn lại cùng file
}
function removeFile(i: number, j: number): void {
  const p = previews.value[i]?.[j]
  if (p?.url) URL.revokeObjectURL(p.url)
  model.value = model.value.map((r, idx) => (idx === i ? { ...r, files: r.files.filter((_, fi) => fi !== j) } : r))
  previews.value = previews.value.map((p2, idx) => (idx === i ? p2.filter((_, fi) => fi !== j) : p2))
}

/** Icon Material Symbols theo đuôi file (khi không phải ảnh) — mirror TrialRecordModal.iconFor. */
function iconFor(name: string): string {
  const ext = name.slice(name.lastIndexOf('.') + 1).toLowerCase()
  if (ext === 'pdf') return 'picture_as_pdf'
  if (ext === 'doc' || ext === 'docx') return 'description'
  if (ext === 'xls' || ext === 'xlsx') return 'table'
  return 'draft'
}
const ACCEPT = 'image/*,.pdf,.doc,.docx,.xls,.xlsx'
</script>

<template>
  <div class="flex flex-col gap-2">
    <p v-if="!model.length" class="text-sm text-muted">Chưa có hiện trạng</p>
    <div v-for="(row, i) in model" :key="i" class="flex flex-col gap-2 rounded-md border border-line p-3">
      <div class="flex items-center justify-between">
        <span class="text-xs font-semibold text-ink-soft">Hiện trạng #{{ i + 1 }}</span>
        <button
          type="button"
          :aria-label="`Xóa hiện trạng ${i + 1}`"
          class="text-muted hover:text-error"
          @click="removeRow(i)"
        >
          <AppIcon name="close" :size="18" />
        </button>
      </div>
      <div class="grid gap-2" :class="isNg ? 'grid-cols-2' : 'grid-cols-1'">
        <AppInput
          :model-value="row.category"
          placeholder="Hạng mục"
          @update:model-value="(v: string) => update(i, 'category', v)"
        />
        <AppInput
          v-if="isNg"
          :model-value="row.errorCode"
          placeholder="Mã lỗi"
          @update:model-value="(v: string) => update(i, 'errorCode', v)"
        />
      </div>
      <textarea
        :value="row.description"
        placeholder="Mô tả hiện trạng"
        rows="2"
        class="rounded-md border border-line px-2.5 py-1.5 text-sm focus:border-primary focus:outline-none"
        @input="update(i, 'description', ($event.target as HTMLTextAreaElement).value)"
      />
      <textarea
        v-if="isNg"
        :value="row.cause"
        placeholder="Nguyên nhân"
        rows="2"
        class="rounded-md border border-line px-2.5 py-1.5 text-sm focus:border-primary focus:outline-none"
        @input="update(i, 'cause', ($event.target as HTMLTextAreaElement).value)"
      />
      <div class="flex flex-col gap-2">
        <div>
          <label
            class="inline-flex cursor-pointer items-center gap-1.5 rounded-md border border-line px-3 py-2 text-xs font-medium text-ink hover:bg-surface"
          >
            <AppIcon name="upload_file" :size="16" />
            Thêm ảnh/tài liệu
            <input type="file" multiple :accept="ACCEPT" class="hidden" @change="onFileChange(i, $event)" />
          </label>
        </div>
        <!-- Preview: ảnh = thumbnail; file khác = thẻ icon + tên (mirror TrialRecordModal) -->
        <div v-if="previews[i]?.length" class="grid grid-cols-4 gap-2 sm:grid-cols-6">
          <div v-for="(p, j) in previews[i]" :key="j" class="group relative">
            <img
              v-if="p.url" :src="p.url" :alt="p.name"
              class="aspect-square w-full rounded-md border border-line object-cover"
            />
            <div
              v-else
              class="flex aspect-square w-full flex-col items-center justify-center gap-1 rounded-md border border-line bg-surface px-1"
              :title="p.name"
            >
              <AppIcon :name="iconFor(p.name)" :size="18" class="text-muted" />
              <span class="w-full truncate px-0.5 text-center text-[9px] text-muted">{{ p.name }}</span>
            </div>
            <button
              type="button" :aria-label="`Bỏ ${p.name}`"
              class="absolute -right-1.5 -top-1.5 flex size-4 items-center justify-center rounded-full bg-error text-white shadow ring-2 ring-white transition hover:brightness-110"
              @click.stop="removeFile(i, j)"
            >
              <AppIcon name="close" :size="11" />
            </button>
          </div>
        </div>
      </div>
    </div>
    <div>
      <AppButton variant="secondary" size="sm" type="button" data-testid="add-condition" @click="addRow">
        ＋ Thêm hiện trạng
      </AppButton>
    </div>
  </div>
</template>
