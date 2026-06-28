<script setup lang="ts">
import type { MoldDetail } from '@/entities/mold'
import ProductChips from '@/features/mold-products/ui/ProductChips.vue'
import CadFileSection from '@/features/mold-cad/ui/CadFileSection.vue'

const props = defineProps<{ mold: MoldDetail }>()

type Field = [keyof MoldDetail, string]

/** Nhóm "Thông tin khuôn" (read-only, CONTEXT §3.3). */
const MOLD_INFO_GROUPS: { title: string; fields: Field[] }[] = [
  {
    title: 'Định danh khuôn',
    fields: [
      ['customer', 'Khách hàng'],
      ['model', 'Model'],
      ['code', 'Mã khuôn'],
      ['hiCode', 'Mã HI'],
      ['name', 'Tên khuôn'],
      ['dieNo', 'Die no'],
    ],
  },
  {
    title: 'Thông số khuôn',
    fields: [
      ['type', 'Loại khuôn'],
      ['cavity', 'Số cavity'],
      ['gateType', 'Loại gate'],
      ['hotRunner', 'Hot runner'],
      ['waterScrew', 'Ốc nước'],
      ['oilValve', 'Van dầu'],
      ['weight', 'Trọng lượng (kg)'],
      ['sprueDia', 'Đường kính bạc phun'],
      ['locatingRing', 'Vòng định vị'],
      ['size', 'Kích thước (R×C×D)'],
      ['surface', 'Loại bề mặt'],
    ],
  },
  {
    title: 'Cơ cấu & date code',
    fields: [
      ['insertSets', 'Insert sets'],
      ['lifters', 'Lifter'],
      ['sliders', 'Slider'],
      ['datePins', 'Chốt date'],
      ['connectors', 'Connector'],
      ['gasCoils', 'Cuộn cắt khí'],
      ['dateYear', 'Date year'],
      ['dateMonth', 'Date month'],
      ['dateDay', 'Date day'],
    ],
  },
  {
    title: 'Vật liệu & nhựa',
    fields: [
      ['moldTemp', 'Nhiệt độ khuôn'],
      ['plasticColor', 'Màu nhựa'],
      ['plasticProp', 'Tính chất nhựa'],
      ['coreMaterial', 'Vật liệu lõi khuôn'],
    ],
  },
  {
    title: 'Tiếp nhận & vị trí',
    fields: [
      ['receiveDate', 'Ngày nhận'],
      ['hskClass', 'Phân loại HSK'],
      ['hskPos', 'Vị trí HSK'],
      ['moldPos', 'Vị trí khuôn'],
      ['condition', 'Tình trạng'],
      ['status', 'Trạng thái'],
    ],
  },
]

/** Nhóm "Thông tin bảo dưỡng" — tách xuống dưới cùng để phân biệt với thông tin khuôn. */
const MAINTENANCE_GROUPS: { title: string; fields: Field[] }[] = [
  {
    title: 'Sản xuất & bảo dưỡng',
    fields: [
      ['warrantyShots', 'Shot bảo hành'],
      ['totalShots', 'Tổng shot'],
      ['lastProdDate', 'Ngày SX cuối'],
      ['lastMaintDate', 'Ngày BD gần nhất'],
      ['shotsAtLastMaint', 'Shot lúc BD'],
      ['shotsAfterMaint', 'Shot sau BD'],
      ['maintShotThreshold', 'Ngưỡng shot bảo trì'],
      ['maxMaintDays', 'TG bảo trì tối đa (ngày)'],
    ],
  },
  {
    title: 'Lưu ý & ghi chú',
    fields: [
      ['specialNote', 'Điểm chú ý đặc biệt'],
      ['maintNote', 'Điểm chú ý bảo trì'],
      ['note', 'Ghi chú'],
    ],
  },
]

/** Field ngày-thuần (DATE) → yyyy-MM-dd; field timestamp → yyyy-MM-dd HH:mm. Theo giờ địa phương. */
const DATE_ONLY_KEYS = new Set<keyof MoldDetail>(['receiveDate', 'lastProdDate', 'lastMaintDate'])
const DATETIME_KEYS = new Set<keyof MoldDetail>(['createdAt', 'updatedAt'])

function pad(n: number): string {
  return String(n).padStart(2, '0')
}

function fmtDate(value: unknown): string {
  const d = new Date(String(value))
  if (Number.isNaN(d.getTime())) return String(value)
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}`
}

function fmtDateTime(value: unknown): string {
  const d = new Date(String(value))
  if (Number.isNaN(d.getTime())) return String(value)
  return `${fmtDate(value)} ${pad(d.getHours())}:${pad(d.getMinutes())}`
}

function display(key: keyof MoldDetail, value: MoldDetail[keyof MoldDetail]): string {
  if (value === null || value === undefined || value === '') return '—'
  if (DATE_ONLY_KEYS.has(key)) return fmtDate(value)
  if (DATETIME_KEYS.has(key)) return fmtDateTime(value)
  if (typeof value === 'number') return value.toLocaleString('vi-VN')
  return String(value)
}
</script>

<template>
  <div class="flex flex-col gap-8 pt-4">
    <!-- ===== Khối 1: THÔNG TIN KHUÔN ===== -->
    <div class="flex flex-col gap-6">
      <h2 class="border-b-2 border-primary/40 pb-1.5 text-base font-bold text-ink">
        Thông tin khuôn
      </h2>

      <section v-for="group in MOLD_INFO_GROUPS" :key="group.title">
        <h3 class="mb-2 text-sm font-bold text-ink">{{ group.title }}</h3>
        <dl class="grid grid-cols-1 gap-x-8 gap-y-2 sm:grid-cols-2 lg:grid-cols-3">
          <div v-for="f in group.fields" :key="f[0]" class="flex justify-between gap-3 border-b border-line py-1">
            <dt class="text-sm text-muted">{{ f[1] }}</dt>
            <dd class="text-sm font-medium text-ink">{{ display(f[0], props.mold[f[0]]) }}</dd>
          </div>
        </dl>
      </section>

      <!-- Section Sản phẩm (Issue #29) -->
      <section>
        <h3 class="mb-2 text-sm font-bold text-ink">Danh sách sản phẩm</h3>
        <ProductChips :mold-id="props.mold.moldId" />
      </section>

      <!-- Section File CAD / 3D (Issue #30) -->
      <section>
        <h3 class="mb-2 text-sm font-bold text-ink">File khuôn 3D / CAD</h3>
        <CadFileSection :mold-id="props.mold.moldId" />
      </section>
    </div>

    <!-- ===== Khối 2: THÔNG TIN BẢO DƯỠNG (ngăn cách rõ với thông tin khuôn) ===== -->
    <div class="flex flex-col gap-6 border-t-4 border-line pt-6">
      <h2 class="border-b-2 border-primary/40 pb-1.5 text-base font-bold text-ink">
        Thông tin bảo dưỡng
      </h2>

      <section v-for="group in MAINTENANCE_GROUPS" :key="group.title">
        <h3 class="mb-2 text-sm font-bold text-ink">{{ group.title }}</h3>
        <dl class="grid grid-cols-1 gap-x-8 gap-y-2 sm:grid-cols-2 lg:grid-cols-3">
          <div v-for="f in group.fields" :key="f[0]" class="flex justify-between gap-3 border-b border-line py-1">
            <dt class="text-sm text-muted">{{ f[1] }}</dt>
            <dd class="text-sm font-medium text-ink">{{ display(f[0], props.mold[f[0]]) }}</dd>
          </div>
        </dl>
      </section>
    </div>
  </div>
</template>
