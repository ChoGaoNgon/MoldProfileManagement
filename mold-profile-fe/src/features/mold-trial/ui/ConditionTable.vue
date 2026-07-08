<script setup lang="ts">
import type { TrialCondition } from '@/entities/trial'
import AppCheckbox from '@/shared/components/AppCheckbox.vue'
import TrialCondFileThumb from './TrialCondFileThumb.vue'

defineProps<{ conditions: TrialCondition[] }>()
const emit = defineEmits<{ 'toggle-resolved': [payload: { conditionId: number; resolved: boolean }] }>()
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
          <th class="px-2 py-1.5 text-left text-[11px] font-semibold text-ink-soft">Mã lỗi</th>
          <th class="px-2 py-1.5 text-left text-[11px] font-semibold text-ink-soft">Nguyên nhân</th>
          <th class="px-2 py-1.5 text-left text-[11px] font-semibold text-ink-soft">Tình hình giải quyết</th>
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
          <td class="px-2 py-1.5 text-ink-soft">{{ c.errorCode }}</td>
          <td class="px-2 py-1.5 text-ink-soft">{{ c.cause }}</td>
          <td class="px-2 py-1.5">
            <AppCheckbox
              :model-value="c.resolved"
              :label="c.resolved ? 'Đã giải quyết' : 'Chưa'"
              @update:model-value="(v) => emit('toggle-resolved', { conditionId: c.id, resolved: v })"
            />
          </td>
        </tr>
      </tbody>
    </table>
  </div>
</template>
