import { describe, it, expect } from 'vitest'
import { badgeStyle, BADGE, NAV_ITEMS } from './tokens'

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

describe('NAV_ITEMS', () => {
  it('lists the 8 sidebar screens in order', () => {
    expect(NAV_ITEMS.map((i) => i.route)).toEqual([
      'dashboard',
      'mold-list',
      'maintenance',
      'documents',
      'activity',
      'permissions',
      'master',
      'batch',
    ])
  })
})
