<script setup lang="ts">
import ModalShell from '@/shared/components/ModalShell.vue'
import { MOLD_OPTIONS } from '@/shared/constants/moldOptions'
import type { MoldFormState } from '@/shared/validation/moldSchema'
import type { MoldDetail } from '@/entities/mold'
import { useMoldForm } from '../model/useMoldForm'

const props = defineProps<{
  open: boolean
  mode: 'create' | 'edit'
  moldId?: number
  initial?: Partial<MoldFormState>
}>()

const emit = defineEmits<{ close: []; saved: [mold: MoldDetail] }>()

const { values, errors, submit, isSaving, saveError } = useMoldForm({
  mode: props.mode,
  moldId: props.moldId,
  initial: props.initial,
  onSaved: (m) => emit('saved', m),
})

type FieldDef = { key: keyof MoldFormState; label: string; required?: boolean; list?: keyof typeof MOLD_OPTIONS; number?: boolean }

const FIELDS: FieldDef[] = [
  { key: 'code', label: 'Mã khuôn', required: true },
  { key: 'name', label: 'Tên khuôn', required: true },
  { key: 'customer', label: 'Khách hàng', required: true, list: 'customer' },
  { key: 'model', label: 'Model' },
  { key: 'dieNo', label: 'Die no' },
  { key: 'type', label: 'Loại khuôn', list: 'type' },
  { key: 'cavity', label: 'Số cavity', number: true },
  { key: 'gateType', label: 'Loại gate', list: 'gateType' },
  { key: 'surface', label: 'Loại bề mặt', list: 'surface' },
  { key: 'size', label: 'Kích thước (R×C×D)' },
  { key: 'weight', label: 'Trọng lượng (kg)', number: true },
  { key: 'moldTemp', label: 'Nhiệt độ khuôn' },
  { key: 'plasticColor', label: 'Màu nhựa' },
  { key: 'plasticProp', label: 'Tính chất nhựa', list: 'plasticProp' },
  { key: 'coreMaterial', label: 'Vật liệu lõi', list: 'coreMaterial' },
  { key: 'hskClass', label: 'Phân loại HSK', list: 'hskClass' },
  { key: 'moldPos', label: 'Vị trí khuôn', list: 'moldPos' },
  { key: 'hskPos', label: 'Vị trí HSK' },
]

const MAINT_FIELDS: FieldDef[] = [
  { key: 'maintShotThreshold', label: 'Ngưỡng shot bảo trì', number: true, required: true },
  { key: 'maxMaintDays', label: 'TG bảo trì tối đa (ngày)', number: true, required: true },
]
</script>

<template>
  <ModalShell
    :open="open"
    :title="mode === 'create' ? 'Thêm khuôn' : 'Sửa khuôn'"
    :width="760"
    @close="emit('close')"
  >
    <form class="grid grid-cols-1 gap-3 sm:grid-cols-2" @submit.prevent="submit">
      <div v-for="f in FIELDS" :key="f.key" class="flex flex-col gap-1">
        <label class="text-xs font-semibold text-ink-soft">
          {{ f.label }}<span v-if="f.required" class="text-error"> *</span>
        </label>
        <input
          v-model="values[f.key]"
          :type="f.number ? 'number' : 'text'"
          :list="f.list ? `opt-${f.list}` : undefined"
          class="rounded-md border border-line px-2.5 py-1.5 text-sm focus:border-primary focus:outline-none"
        />
        <span v-if="errors[f.key]" class="text-xs text-error">{{ errors[f.key] }}</span>
      </div>

      <div class="flex flex-col gap-1 sm:col-span-2">
        <label class="text-xs font-semibold text-ink-soft">Điểm chú ý đặc biệt</label>
        <textarea
          v-model="values.specialNote"
          rows="2"
          class="rounded-md border border-line px-2.5 py-1.5 text-sm focus:border-primary focus:outline-none"
        />
      </div>

      <div v-for="f in MAINT_FIELDS" :key="f.key" class="flex flex-col gap-1">
        <label class="text-xs font-semibold text-ink-soft">{{ f.label }} <span class="text-error">*</span></label>
        <input
          v-model="values[f.key]"
          type="number"
          class="rounded-md border border-line px-2.5 py-1.5 text-sm focus:border-primary focus:outline-none"
        />
        <span v-if="errors[f.key]" class="text-xs text-error">{{ errors[f.key] }}</span>
      </div>
    </form>

    <!-- datalist nguồn cho các field gợi ý (tạm hardcode; P1a thay Master Data) -->
    <datalist v-for="(opts, key) in MOLD_OPTIONS" :id="`opt-${key}`" :key="key">
      <option v-for="o in opts" :key="o" :value="o" />
    </datalist>

    <UAlert
      v-if="saveError"
      class="mt-3"
      color="error"
      variant="subtle"
      icon="i-lucide-triangle-alert"
      title="Lưu khuôn thất bại"
      :description="String(saveError?.message ?? '')"
    />

    <template #footer>
      <UButton color="neutral" variant="ghost" @click="emit('close')">Hủy</UButton>
      <UButton :loading="isSaving" @click="submit">Lưu</UButton>
    </template>
  </ModalShell>
</template>
