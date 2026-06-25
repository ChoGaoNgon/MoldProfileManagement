/** Màu badge hợp lệ của Nuxt UI v3 (semantic colors). */
type BadgeColor = 'primary' | 'secondary' | 'success' | 'info' | 'warning' | 'error' | 'neutral'

/** Trạng thái vòng đời khuôn (theo CONTEXT.md). */
export type MoldStatus = 'NEW' | 'TESTING' | 'HANDOVER' | 'PRODUCTION' | 'MAINTENANCE' | 'STORAGE'

/** Domain model khuôn. */
export interface Mold {
  moldId: number
  moldCode: string
  moldName: string
  status: MoldStatus
  currentShot: number
  /** ISO datetime string */
  updatedAt: string
}

/** Nhãn tiếng Việt + màu badge cho từng trạng thái. */
export const MOLD_STATUS_META: Record<MoldStatus, { label: string; color: BadgeColor }> = {
  NEW: { label: 'Khuôn mới', color: 'info' },
  TESTING: { label: 'Đang thử', color: 'warning' },
  HANDOVER: { label: 'Bàn giao', color: 'primary' },
  PRODUCTION: { label: 'Sản xuất', color: 'success' },
  MAINTENANCE: { label: 'Bảo trì', color: 'error' },
  STORAGE: { label: 'Lưu kho', color: 'neutral' },
}
