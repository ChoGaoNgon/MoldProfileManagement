<script setup lang="ts">
import { computed } from 'vue'
import type { TrialCondition } from '@/entities/trial'
import AppCheckbox from '@/shared/components/AppCheckbox.vue'
import AppInput from '@/shared/components/AppInput.vue'
import TrialCondFileThumb from './TrialCondFileThumb.vue'

// 'basic' (receive/send/fixed): chỉ 4 cột đọc — không theo dõi mã lỗi/nguyên nhân/giải quyết.
// 'ng' (trial): đủ 7 cột, có checkbox + ngày xử lý cho từng lỗi NG.
const props = withDefaults(defineProps<{ conditions: TrialCondition[]; mode?: 'basic' | 'ng' }>(), { mode: 'ng' })
const emit = defineEmits<{
  'toggle-resolved': [payload: { conditionId: number; resolved: boolean; resolvedAt: string | null }]
}>()

const isNg = computed(() => props.mode === 'ng')

/** Ngày hôm nay dạng yyyy-MM-dd theo giờ local — mặc định khi tick giải quyết mà chưa chọn ngày. */
function today(): string {
  const d = new Date()
  const p = (n: number) => String(n).padStart(2, '0')
  return `${d.getFullYear()}-${p(d.getMonth() + 1)}-${p(d.getDate())}`
}
</script>

<template>
  <div v-if="conditions.length" class="mt-2 overflow-x-auto rounded-md border border-line">
    <table class="w-full min-w-[640px] border-collapse text-[12px]">
      <thead>
        <tr class="border-b border-line bg-surface">
          <th class="px-2 py-1.5 text-left text-[11px] font-semibold text-ink-soft">STT</th>
          <th class="px-2 py-1.5 text-left text-[11px] font-semibold text-ink-soft">Hạng mục</th>
          <th class="px-2 py-1.5 text-left text-[11px] font-semibold text-ink-soft">Mô tả thực tế</th>
          <th class="px-2 py-1.5 text-left text-[11px] font-semibold text-ink-soft">Hình ảnh</th>
          <th v-if="isNg" class="px-2 py-1.5 text-left text-[11px] font-semibold text-ink-soft">Mã lỗi</th>
          <th v-if="isNg" class="px-2 py-1.5 text-left text-[11px] font-semibold text-ink-soft">Nguyên nhân</th>
          <th v-if="isNg" class="px-2 py-1.5 text-left text-[11px] font-semibold text-ink-soft">Tình hình giải quyết</th>
        </tr>
      </thead>
      <tbody>
        <tr v-for="(c, i) in conditions" :key="c.id" class="border-b border-line-soft last:border-0">
          <td class="px-2 py-1.5 text-ink-soft">{{ i + 1 }}</td>
          <td class="px-2 py-1.5 text-ink">{{ c.category }}</td>
          <td class="px-2 py-1.5 text-ink-soft">{{ c.description }}</td>
          <td class="px-2 py-1.5">
            <div v-if="c.files.length" class="flex flex-wrap gap-1.5">
              <TrialCondFileThumb v-for="f in c.files" :key="f.fileId" :file="f" />
            </div>
          </td>
          <td v-if="isNg" class="px-2 py-1.5 text-ink-soft">{{ c.errorCode }}</td>
          <td v-if="isNg" class="px-2 py-1.5 text-ink-soft">{{ c.cause }}</td>
          <td v-if="isNg" class="px-2 py-1.5">
            <div class="flex flex-col gap-1">
              <AppCheckbox
                :model-value="c.resolved"
                :label="c.resolved ? 'Đã giải quyết' : 'Chưa'"
                @update:model-value="(v) => emit('toggle-resolved', { conditionId: c.id, resolved: v, resolvedAt: v ? (c.resolvedAt ?? today()) : null })"
              />
              <AppInput
                v-if="c.resolved"
                type="date"
                :model-value="c.resolvedAt ?? today()"
                @update:model-value="(d) => emit('toggle-resolved', { conditionId: c.id, resolved: true, resolvedAt: (d as string) || today() })"
              />
            </div>
          </td>
        </tr>
      </tbody>
    </table>
  </div>
</template>
