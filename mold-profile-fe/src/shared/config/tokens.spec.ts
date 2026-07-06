import { describe, it, expect } from 'vitest'
import { badgeStyle, BADGE, TAB_GROUPS } from './tokens'

describe('badgeStyle', () => {
  it('maps a known stage key to its prototype colors', () => {
    expect(badgeStyle('stage', 'production')).toEqual({ c: '#15803d', bg: '#dcfce7' })
  })

  it('falls back to a neutral style for an unknown key', () => {
    expect(badgeStyle('severity', 'NG-9')).toEqual({ c: '#475569', bg: '#f1f5f9' })
  })

  it('exposes the maint dot color used by gauges/dots', () => {
    expect(badgeStyle('maint', 'over').dot).toBe('#ef4444')
  })
})

describe('BADGE maps', () => {
  it('defines all four semantic kinds', () => {
    expect(Object.keys(BADGE)).toEqual(['dept', 'stage', 'maint', 'severity'])
  })
})

describe('TAB_GROUPS', () => {
  it('lists 2 groups with 7 items total, in order', () => {
    const routes = TAB_GROUPS.flatMap((g) => g.items.map((i) => i.route))
    expect(routes).toEqual([
      'dashboard',
      'mold-list',
      'maintenance',
      'repair',
      'location',
      'dev-molds',
      'dev-problems',
    ])
  })

  it('highlights only the "Khuôn mới" group', () => {
    expect(TAB_GROUPS.map((g) => [g.label, Boolean(g.highlight)])).toEqual([
      ['Khuôn MP', false],
      ['Khuôn mới', true],
    ])
  })
})
