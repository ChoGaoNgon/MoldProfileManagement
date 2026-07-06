import { describe, it, expect } from 'vitest'
import { moldStatusToBadgeCode, MOLD_STATUS_LABEL, MOLD_STATUS_OPTIONS } from './moldStatus'

describe('moldStatusToBadgeCode', () => {
  it('maps 4 mã trạng thái sang badge code', () => {
    expect(moldStatusToBadgeCode('active')).toBe('ok')
    expect(moldStatusToBadgeCode('maintenance')).toBe('warn')
    expect(moldStatusToBadgeCode('repair')).toBe('danger')
    expect(moldStatusToBadgeCode('stopped')).toBe('neutral')
  })
  it('fallback neutral cho giá trị lạ/null', () => {
    expect(moldStatusToBadgeCode('xxx')).toBe('neutral')
    expect(moldStatusToBadgeCode(null)).toBe('neutral')
  })
  it('label + options khớp', () => {
    expect(MOLD_STATUS_LABEL.active).toBe('Hoạt động')
    expect(MOLD_STATUS_OPTIONS).toHaveLength(4)
    expect(MOLD_STATUS_OPTIONS[0]).toEqual({ value: 'active', label: 'Hoạt động' })
  })
})
