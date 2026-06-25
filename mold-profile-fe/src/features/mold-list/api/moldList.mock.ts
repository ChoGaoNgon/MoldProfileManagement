import type { Mold, MoldStatus } from '@/entities/mold'

const STATUSES: MoldStatus[] = ['NEW', 'TESTING', 'HANDOVER', 'PRODUCTION', 'MAINTENANCE', 'STORAGE']

/** Fixture 25 khuôn dùng cho dev mock (deterministic, không random). */
export const MOLD_FIXTURE: Mold[] = Array.from({ length: 25 }, (_, i) => {
  const n = i + 1
  return {
    moldId: n,
    moldCode: `MD-${String(n).padStart(4, '0')}`,
    moldName: `Khuôn mẫu ${n}`,
    status: STATUSES[i % STATUSES.length],
    currentShot: (n * 1373) % 50000,
    updatedAt: `2026-06-${String((i % 28) + 1).padStart(2, '0')}T08:30:00Z`,
  }
})
