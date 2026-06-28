<script setup lang="ts">
import { computed } from 'vue'
import type { MoldActivityAction } from '../api/moldActivityApi'

const props = defineProps<{
  action: MoldActivityAction
  /** JSON thô từ BE. UPDATE: {field:{from,to}}; CREATE: {field:value}. */
  detail: string
}>()

/** Nhãn tiếng Việt cho từng field khuôn — đồng bộ với GROUPS ở OverviewTab.vue. */
const FIELD_LABELS: Record<string, string> = {
  customer: 'Khách hàng',
  model: 'Model',
  code: 'Mã khuôn',
  hiCode: 'Mã HI',
  name: 'Tên khuôn',
  dieNo: 'Die no',
  type: 'Loại khuôn',
  cavity: 'Số cavity',
  gateType: 'Loại gate',
  hotRunner: 'Hot runner',
  waterScrew: 'Ốc nước',
  oilValve: 'Van dầu',
  weight: 'Trọng lượng (kg)',
  sprueDia: 'Đường kính bạc phun',
  locatingRing: 'Vòng định vị',
  size: 'Kích thước (R×C×D)',
  surface: 'Loại bề mặt',
  insertSets: 'Insert sets',
  lifters: 'Lifter',
  sliders: 'Slider',
  datePins: 'Chốt date',
  connectors: 'Connector',
  gasCoils: 'Cuộn cắt khí',
  dateYear: 'Date year',
  dateMonth: 'Date month',
  dateDay: 'Date day',
  moldTemp: 'Nhiệt độ khuôn',
  plasticColor: 'Màu nhựa',
  plasticProp: 'Tính chất nhựa',
  coreMaterial: 'Vật liệu lõi khuôn',
  receiveDate: 'Ngày nhận',
  hskClass: 'Phân loại HSK',
  hskPos: 'Vị trí HSK',
  moldPos: 'Vị trí khuôn',
  condition: 'Tình trạng',
  status: 'Trạng thái',
  stage: 'Giai đoạn',
  warrantyShots: 'Shot bảo hành',
  totalShots: 'Tổng shot',
  lastProdDate: 'Ngày SX cuối',
  lastMaintDate: 'Ngày BD gần nhất',
  shotsAtLastMaint: 'Shot lúc BD',
  shotsAfterMaint: 'Shot sau BD',
  maintShotThreshold: 'Ngưỡng shot bảo trì',
  maxMaintDays: 'TG bảo trì tối đa (ngày)',
  specialNote: 'Điểm chú ý đặc biệt',
  maintNote: 'Điểm chú ý bảo trì',
  note: 'Ghi chú',
}

interface DiffEntry {
  from: unknown
  to: unknown
}

type ParsedDetail =
  | { ok: true; data: Record<string, unknown> }
  | { ok: false; error: string }

function isDiffEntry(value: unknown): value is DiffEntry {
  return (
    typeof value === 'object' &&
    value !== null &&
    'from' in value &&
    'to' in value
  )
}

function displayValue(val: unknown): string {
  if (val === null || val === undefined || val === '') return '—'
  if (typeof val === 'boolean') return val ? 'Có' : 'Không'
  return String(val)
}

function fieldLabel(key: string): string {
  return FIELD_LABELS[key] ?? key
}

const parsed = computed<ParsedDetail>(() => {
  try {
    const raw: unknown = JSON.parse(props.detail)
    if (typeof raw !== 'object' || raw === null || Array.isArray(raw)) {
      return { ok: false, error: 'Dữ liệu chi tiết không đúng định dạng.' }
    }
    return { ok: true, data: raw as Record<string, unknown> }
  } catch {
    return { ok: false, error: 'Không thể đọc dữ liệu chi tiết.' }
  }
})

/** Với UPDATE: danh sách các field thay đổi {key, from, to}. */
const diffRows = computed(() => {
  if (!parsed.value.ok || props.action !== 'UPDATE') return []
  return Object.entries(parsed.value.data)
    .filter(([, val]) => isDiffEntry(val))
    .map(([key, val]) => {
      const diff = val as DiffEntry
      return { key, label: fieldLabel(key), from: displayValue(diff.from), to: displayValue(diff.to) }
    })
})

/** Với CREATE: danh sách snapshot field {key, value}. */
const snapshotRows = computed(() => {
  if (!parsed.value.ok || props.action !== 'CREATE') return []
  return Object.entries(parsed.value.data).map(([key, val]) => ({
    key,
    label: fieldLabel(key),
    value: displayValue(val),
  }))
})
</script>

<template>
  <!-- Lỗi parse JSON -->
  <p v-if="!parsed.ok" class="text-xs text-error">{{ parsed.error }}</p>

  <!-- UPDATE: bảng diff from → to -->
  <template v-else-if="action === 'UPDATE'">
    <table v-if="diffRows.length" class="w-full text-xs">
      <thead>
        <tr class="text-left text-muted">
          <th class="py-0.5 pr-2 font-medium">Trường</th>
          <th class="py-0.5 pr-2 font-medium">Trước</th>
          <th class="py-0.5 font-medium">Sau</th>
        </tr>
      </thead>
      <tbody>
        <tr v-for="row in diffRows" :key="row.key" class="border-t border-line">
          <td class="py-0.5 pr-2 text-muted">{{ row.label }}</td>
          <td class="py-0.5 pr-2 line-through opacity-60">{{ row.from }}</td>
          <td class="py-0.5 font-medium text-ink">{{ row.to }}</td>
        </tr>
      </tbody>
    </table>
    <p v-else class="text-xs text-muted">Không có thay đổi chi tiết.</p>
  </template>

  <!-- CREATE: danh sách snapshot -->
  <template v-else-if="action === 'CREATE'">
    <dl v-if="snapshotRows.length" class="grid grid-cols-2 gap-x-4 gap-y-0.5">
      <template v-for="row in snapshotRows" :key="row.key">
        <dt class="text-xs text-muted">{{ row.label }}</dt>
        <dd class="text-xs font-medium text-ink">{{ row.value }}</dd>
      </template>
    </dl>
    <p v-else class="text-xs text-muted">Không có dữ liệu snapshot.</p>
  </template>

  <!-- DELETE hoặc entity type khác: không có detail -->
  <p v-else class="text-xs text-muted">Không có thông tin chi tiết.</p>
</template>
