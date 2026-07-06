/** Trạng thái vận hành khuôn — khớp DB-code BE (EMoldStatus). */
export type MoldStatus = 'active' | 'maintenance' | 'repair' | 'stopped'

export const MOLD_STATUS_LABEL: Record<MoldStatus, string> = {
  active: 'Hoạt động',
  maintenance: 'Bảo dưỡng',
  repair: 'Sửa chữa',
  stopped: 'Dừng',
}

/** Options cho AppSelect trạng thái (form Thêm/Sửa). */
export const MOLD_STATUS_OPTIONS: { value: MoldStatus; label: string }[] = (
  Object.keys(MOLD_STATUS_LABEL) as MoldStatus[]
).map((value) => ({ value, label: MOLD_STATUS_LABEL[value] }))

type BadgeCode = 'ok' | 'warn' | 'danger' | 'neutral'

/** Map trạng thái → key badge design-system (khớp prototype). Giá trị lạ/null → neutral. */
export function moldStatusToBadgeCode(status: string | null | undefined): BadgeCode {
  switch (status) {
    case 'active':
      return 'ok'
    case 'maintenance':
      return 'warn'
    case 'repair':
      return 'danger'
    case 'stopped':
      return 'neutral'
    default:
      return 'neutral'
  }
}
