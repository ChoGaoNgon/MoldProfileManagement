import type { PaginatedResponse } from '@/shared/api/pagination'
import type { MoldListItem, MoldStage } from '@/entities/mold'
import type { MoldListParams } from './moldListApi'

const STAGES: MoldStage[] = ['develop', 'handover', 'production', 'maintenance', 'storage']
const MOCK_DELAY_MS = 300

/** Fixture 25 khuôn dùng cho dev mock (deterministic, không random). */
export const MOLD_FIXTURE: MoldListItem[] = Array.from({ length: 25 }, (_, i) => {
  const n = i + 1
  return {
    moldId: n,
    code: `MD-${String(n).padStart(4, '0')}`,
    name: `Khuôn mẫu ${n}`,
    customer: ['Denso', 'Panasonic', 'Stanley', 'Sumitomo'][i % 4],
    model: `V${100 + n}`,
    stage: STAGES[i % STAGES.length],
    condition: 'Bình thường',
    totalShots: (n * 1373) % 50000,
    shotsAfterMaint: (n * 977) % 110000,
    maintShotThreshold: 100000,
    lastMaintDate: `2026-05-${String((i % 28) + 1).padStart(2, '0')}`,
    maxMaintDays: 240,
    status: (['active', 'maintenance', 'repair', 'stopped'] as const)[i % 4],
    productCodes: [`SP-${String(n).padStart(3, '0')}`],
    coreMaterial: ['SKD61', 'NAK80', 'S136', 'STAVAX'][i % 4],
    cavity: (i % 8) + 1,
    runnerType: i % 2 === 0 ? 'Hot' : 'Cold',
    locatingRing: (i % 6) + 1,
    size: `${300 + n}×${400 + n}`,
    moldPos: ['Kho A – Kệ 3', 'Máy IM-015', 'Xưởng sửa – Bàn 4', 'Kho B – Kệ 1'][i % 4],
  }
})

/** Mô phỏng phân trang + lọc trên fixture (không gọi mạng). */
export function mockMoldList(params: MoldListParams): Promise<PaginatedResponse<MoldListItem>> {
  const { pageNum, pageSize, keyword, stage } = params
  let rows = MOLD_FIXTURE
  if (stage) rows = rows.filter((m) => m.stage === stage)
  if (keyword) {
    const kw = keyword.toLowerCase()
    rows = rows.filter(
      (m) =>
        m.code.toLowerCase().includes(kw) ||
        m.name.toLowerCase().includes(kw) ||
        (m.model ?? '').toLowerCase().includes(kw) ||
        (m.customer ?? '').toLowerCase().includes(kw),
    )
  }
  const start = (pageNum - 1) * pageSize
  const result: PaginatedResponse<MoldListItem> = {
    data: rows.slice(start, start + pageSize),
    page: { total: rows.length, pageNum, pageSize, pages: Math.ceil(rows.length / pageSize) },
  }
  return new Promise((resolve) => setTimeout(() => resolve(result), MOCK_DELAY_MS))
}
