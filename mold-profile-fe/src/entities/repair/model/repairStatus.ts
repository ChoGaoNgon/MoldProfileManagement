import type { RepairStatus } from './repair'

export const REPAIR_STATUS_LABEL: Record<RepairStatus, string> = {
  open: 'Mở',
  in_progress: 'Đang sửa',
  done: 'Hoàn thành',
}

/** Options cho AppSelect trạng thái (filter danh sách, form Task 6). */
export const REPAIR_STATUS_OPTIONS: { value: RepairStatus; label: string }[] = (
  Object.keys(REPAIR_STATUS_LABEL) as RepairStatus[]
).map((value) => ({ value, label: REPAIR_STATUS_LABEL[value] }))

type BadgeCode = 'ok' | 'warn' | 'danger'

/**
 * Map trạng thái → key badge design-system (`shared/config/tokens.ts` BADGE.status) — CHỦ Ý dùng
 * đúng vocabulary 'ok'/'warn'/'danger' của bảng màu thật (không phải 'success'/'warning' generic)
 * để `StatusBadge kind="status" :code="..."` lên đúng màu, khớp mẫu `moldStatus.ts`.
 * open = đỏ (lỗi mới, cần xử lý) · in_progress = cam (đang xử lý) · done = xanh (hoàn thành).
 */
export function repairStatusToBadgeCode(status: RepairStatus): BadgeCode {
  switch (status) {
    case 'open':
      return 'danger'
    case 'in_progress':
      return 'warn'
    case 'done':
      return 'ok'
  }
}

/** Icon Material Symbols (ligature name, dùng với AppIcon) theo trạng thái — "màu + icon + nhãn". */
export function repairStatusIcon(status: RepairStatus): string {
  switch (status) {
    case 'open':
      return 'warning'
    case 'in_progress':
      return 'build'
    case 'done':
      return 'check_circle'
  }
}
