<script setup lang="ts">
import { computed } from 'vue'
import type { MoldActivity } from '@/entities/activity'
import { ACTIVITY_ACTION_LABEL, parseActivityDetail, isChange } from '@/entities/activity'
import AppIcon from '@/shared/components/AppIcon.vue'

const props = defineProps<{ activities: MoldActivity[]; loading: boolean }>()

/** Định dạng thời điểm theo giờ địa phương. */
function fmt(iso: string): string {
  const d = new Date(iso)
  if (Number.isNaN(d.getTime())) return iso
  const p = (n: number) => String(n).padStart(2, '0')
  return `${p(d.getDate())}/${p(d.getMonth() + 1)}/${d.getFullYear()} ${p(d.getHours())}:${p(d.getMinutes())}`
}

/**
 * Ngày dd/MM theo giờ địa phương. BE trả ISO UTC (vd `2026-07-11T00:00:00.000+00:00`) — dùng getter
 * local (KHÔNG cắt chuỗi) để tránh lệch ngày, cùng lý do với `mapMoldToForm.toDateInput`.
 */
function fmtDayMonth(v: string): string {
  const d = new Date(v)
  if (Number.isNaN(d.getTime())) return ''
  const p = (n: number) => String(n).padStart(2, '0')
  return `${p(d.getDate())}/${p(d.getMonth() + 1)}`
}

/** Số kiểu VN (dấu chấm phân cách hàng nghìn); số âm tự có dấu trừ. */
function fmtNum(n: number): string {
  return n.toLocaleString('vi-VN')
}

/**
 * Detail JSON của event ghi nhận shot — khớp `MoldServiceImpl.recordShot` (BE):
 * `{shotDate, shots, totalShots:{before,after}, shotsAfterMaint:{before,after}, note}`.
 * Cấu trúc khác hẳn field:value/field:{from,to} của CREATE/UPDATE thường nên render riêng.
 */
interface ShotDetail {
  shotDate?: string
  shots: number
  totalShots?: { before: number; after: number }
  shotsAfterMaint?: { before: number; after: number }
  note?: string | null
}

/** Nhận diện event shot qua key `shots` (number) — field này không tồn tại trong diff khuôn thường (xem MoldDiff.TRACKED). */
function isShotDetail(d: Record<string, unknown>): d is ShotDetail & Record<string, unknown> {
  return typeof d.shots === 'number'
}

/** Các dòng thay đổi để render (UPDATE: field: from → to; CREATE: field: value) — dùng cho event KHÔNG PHẢI shot. */
function lines(a: MoldActivity): { field: string; text: string }[] {
  const detail = parseActivityDetail(a.detail)
  return Object.entries(detail).map(([field, v]) => {
    if (isChange(v)) return { field, text: `${String(v.from ?? '—')} → ${String(v.to ?? '—')}` }
    return { field, text: String(v ?? '—') }
  })
}

/** Mới nhất lên đầu (đảo mảng cũ→mới của BE), kèm sẵn shot detail (nếu có) để template không parse lặp lại. */
const rows = computed(() =>
  [...props.activities].reverse().map((a) => {
    const detail = parseActivityDetail(a.detail)
    return { a, shot: isShotDetail(detail) ? detail : null }
  }),
)
</script>

<template>
  <div class="flex flex-col">
    <p v-if="loading" class="text-sm text-muted">Đang tải…</p>
    <p v-else-if="!activities.length" class="text-sm text-muted">Chưa có lịch sử thay đổi.</p>
    <div
      v-for="{ a, shot } in rows"
      :key="a.id"
      class="relative flex gap-3 border-l border-line pb-4 pl-4 last:pb-0"
    >
      <!-- MOLD_REPAIR: chấm marker thay bằng icon riêng (khác dot trơn của event khuôn thường). -->
      <span
        v-if="a.entityType === 'MOLD_REPAIR'"
        class="absolute -left-[7.5px] top-0.5 flex size-4 items-center justify-center rounded-full bg-white ring-2 ring-[#6b6fbf]"
      >
        <AppIcon name="build" :size="11" color="#6b6fbf" />
      </span>
      <span v-else class="absolute -left-[4.5px] top-1.5 size-2 rounded-full bg-brand-500" />
      <div class="min-w-0 flex-1">
        <div class="flex flex-wrap items-center gap-2">
          <span class="text-[13px] font-semibold text-ink">{{ a.summary }}</span>
          <span class="text-[11px] text-muted">{{ ACTIVITY_ACTION_LABEL[a.action] }} · {{ a.createdBy }} · {{ fmt(a.createdAt) }}</span>
        </div>

        <!-- Event ghi nhận shot: dòng riêng (số + trước→sau) thay vì liệt kê field-by-field như UPDATE thường -->
        <ul v-if="shot" class="mt-1 flex flex-col gap-0.5">
          <li class="text-[12px] text-ink-soft">
            Ghi nhận shot: {{ shot.shots > 0 ? '+' : '' }}{{ fmtNum(shot.shots) }}<template v-if="shot.shotDate"
              > (ngày {{ fmtDayMonth(shot.shotDate) }})</template
            >
          </li>
          <li v-if="shot.totalShots" class="text-[12px] text-ink-soft">
            Tổng: {{ fmtNum(shot.totalShots.before) }} → {{ fmtNum(shot.totalShots.after) }}
          </li>
          <li v-if="shot.shotsAfterMaint" class="text-[12px] text-ink-soft">
            Sau BD: {{ fmtNum(shot.shotsAfterMaint.before) }} → {{ fmtNum(shot.shotsAfterMaint.after) }}
          </li>
          <li v-if="shot.note" class="text-[12px] text-ink-soft">Ghi chú: {{ shot.note }}</li>
        </ul>
        <!-- MOLD_REPAIR: chỉ icon + summary (summary BE đã đủ mô tả nghiệp vụ) — detail JSON của
             phiếu sửa chữa không phải dạng diff nên KHÔNG liệt kê field-by-field như UPDATE khuôn thường. -->
        <ul v-else-if="a.entityType !== 'MOLD_REPAIR' && lines(a).length" class="mt-1 flex flex-col gap-0.5">
          <li v-for="l in lines(a)" :key="l.field" class="text-[12px] text-ink-soft">
            <span class="font-medium">{{ l.field }}</span>: {{ l.text }}
          </li>
        </ul>
      </div>
    </div>
  </div>
</template>
