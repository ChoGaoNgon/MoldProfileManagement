import { describe, it, expect } from 'vitest'
import { BADGE, badgeStyle, NEUTRAL_BADGE, TAB_GROUPS } from './tokens'

describe('badgeStyle', () => {
  it('trả màu trạng thái theo prototype', () => {
    expect(badgeStyle('status', 'ok')).toEqual({ c: '#27ae60', bg: '#eafaf1' })
    expect(badgeStyle('status', 'warn')).toEqual({ c: '#e67e22', bg: '#fef5e7' })
    expect(badgeStyle('status', 'danger')).toEqual({ c: '#c0392b', bg: '#fdecea' })
    expect(badgeStyle('status', 'neutral')).toEqual({ c: '#555555', bg: '#f0f1ec' })
  })
  it('maint có dot cho gauge', () => {
    expect(badgeStyle('maint', 'over').dot).toBe('#c0392b')
    expect(badgeStyle('maint', 'ok').dot).toBe('#27ae60')
  })
  it('key lạ trả NEUTRAL_BADGE', () => {
    expect(badgeStyle('status', 'khong-ton-tai')).toEqual(NEUTRAL_BADGE)
  })
})

describe('BADGE maps', () => {
  it('defines both semantic kinds', () => {
    expect(Object.keys(BADGE)).toEqual(['status', 'maint'])
  })
})

describe('TAB_GROUPS', () => {
  it('7 route đúng thứ tự, chỉ nhóm Khuôn mới highlight', () => {
    const routes = TAB_GROUPS.flatMap((g) => g.items.map((i) => i.route))
    expect(routes).toEqual([
      'dashboard', 'mold-list', 'maintenance', 'repair', 'location', 'dev-molds', 'dev-problems',
    ])
    expect(TAB_GROUPS.filter((g) => g.highlight).map((g) => g.label)).toEqual([
      'Khuôn mới – New tooling',
    ])
  })
  it('mỗi tab có nhãn tiếng Anh', () => {
    const allHaveEn = TAB_GROUPS.every((g) => g.items.every((i) => i.en.length > 0))
    expect(allHaveEn).toBe(true)
    expect(TAB_GROUPS[0]!.items[0]).toMatchObject({ label: 'Màn hình tổng', en: 'Dashboard' })
  })
})
