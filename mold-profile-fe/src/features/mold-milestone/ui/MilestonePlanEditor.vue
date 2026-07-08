<script setup lang="ts">
import type { MilestoneInput } from '@/entities/milestone'
import AppInput from '@/shared/components/AppInput.vue'
import AppButton from '@/shared/components/AppButton.vue'
import AppIcon from '@/shared/components/AppIcon.vue'

const model = defineModel<MilestoneInput[]>({ default: () => [] })

function addRow(): void {
  model.value = [...model.value, { code: '', label: '', planDate: '' }]
}
function removeRow(i: number): void {
  model.value = model.value.filter((_, idx) => idx !== i)
}
function update(i: number, key: keyof MilestoneInput, val: string): void {
  model.value = model.value.map((m, idx) => (idx === i ? { ...m, [key]: val } : m))
}
</script>

<template>
  <div class="flex flex-col gap-2">
    <p v-if="!model.length" class="text-sm text-muted">
      Chưa có mốc — bấm "Thêm mốc" để lên kế hoạch (T0, T1, LPP…).
    </p>
    <div v-for="(m, i) in model" :key="i" class="flex items-center gap-2">
      <AppInput
        :model-value="m.code"
        placeholder="Mã (T0/T1…)"
        class="w-24"
        @update:model-value="(v: string) => update(i, 'code', v)"
      />
      <AppInput
        :model-value="m.label ?? ''"
        placeholder="Tên mốc (tùy chọn)"
        class="flex-1"
        @update:model-value="(v: string) => update(i, 'label', v)"
      />
      <AppInput
        :model-value="m.planDate ?? ''"
        type="date"
        class="w-40"
        @update:model-value="(v: string) => update(i, 'planDate', v)"
      />
      <button
        type="button"
        :aria-label="`Xóa mốc ${m.code}`"
        class="text-muted hover:text-error"
        @click="removeRow(i)"
      >
        <AppIcon name="close" :size="18" />
      </button>
    </div>
    <div>
      <AppButton
        variant="secondary"
        size="sm"
        icon="add"
        type="button"
        data-testid="add-milestone"
        @click="addRow"
      >
        Thêm mốc
      </AppButton>
    </div>
  </div>
</template>
