import type { TrialFile } from '@/entities/trial'

/** Hồ sơ bàn giao khuôn mới (NMD) → MP — khớp BE HandoverResponse.HandoverData. */
export interface MoldHandover {
  id: number
  handoverDate: string
  receiver: string | null
  note: string | null
  files: TrialFile[]
}
