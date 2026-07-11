import { describe, it, expect } from 'vitest'
import { REPAIR_STATUS_LABEL, REPAIR_STATUS_OPTIONS, repairStatusToBadgeCode, repairStatusIcon } from './repairStatus'

describe('repairStatus', () => {
  it('map 3 trạng thái sang label đúng', () => {
    expect(REPAIR_STATUS_LABEL.open).toBe('Mở')
    expect(REPAIR_STATUS_LABEL.in_progress).toBe('Đang sửa')
    expect(REPAIR_STATUS_LABEL.done).toBe('Hoàn thành')
  })

  it('options sinh từ label, đủ 3 mục', () => {
    expect(REPAIR_STATUS_OPTIONS).toHaveLength(3)
    expect(REPAIR_STATUS_OPTIONS[0]).toEqual({ value: 'open', label: 'Mở' })
  })

  it('map 3 trạng thái sang badge code (khớp bảng màu BADGE.status ở shared/config/tokens.ts)', () => {
    expect(repairStatusToBadgeCode('open')).toBe('danger')
    expect(repairStatusToBadgeCode('in_progress')).toBe('warn')
    expect(repairStatusToBadgeCode('done')).toBe('ok')
  })

  it('map 3 trạng thái sang icon Material Symbols', () => {
    expect(repairStatusIcon('open')).toBe('warning')
    expect(repairStatusIcon('in_progress')).toBe('build')
    expect(repairStatusIcon('done')).toBe('check_circle')
  })
})
