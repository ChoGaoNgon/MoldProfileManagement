<script setup lang="ts">
import type { MoldHandover } from '@/entities/handover'
import StatusBadge from '@/shared/components/StatusBadge.vue'
import HandoverFileThumb from './HandoverFileThumb.vue'

defineProps<{ handover: MoldHandover }>()

function fmt(d: string): string {
  const dt = new Date(d)
  if (Number.isNaN(dt.getTime())) return d
  const p = (n: number) => String(n).padStart(2, '0')
  return `${p(dt.getDate())}/${p(dt.getMonth() + 1)}/${dt.getFullYear()}`
}
</script>

<template>
  <section class="rounded-lg border border-line bg-card p-5">
    <header class="mb-3 flex items-center gap-2">
      <StatusBadge kind="status" code="ok" label="Đã bàn giao" />
    </header>
    <dl class="flex flex-col gap-1.5 text-[13px]">
      <div class="flex gap-1.5">
        <dt class="font-semibold text-ink-soft">Ngày bàn giao:</dt>
        <dd class="text-ink">{{ fmt(handover.handoverDate) }}</dd>
      </div>
      <div v-if="handover.receiver" class="flex gap-1.5">
        <dt class="font-semibold text-ink-soft">Người nhận:</dt>
        <dd class="text-ink">{{ handover.receiver }}</dd>
      </div>
      <div v-if="handover.note" class="flex gap-1.5">
        <dt class="font-semibold text-ink-soft">Ghi chú:</dt>
        <dd class="text-ink">{{ handover.note }}</dd>
      </div>
    </dl>
    <div v-if="handover.files.length" class="mt-3 flex flex-wrap gap-2">
      <HandoverFileThumb v-for="f in handover.files" :key="f.fileId" :file="f" />
    </div>
  </section>
</template>
