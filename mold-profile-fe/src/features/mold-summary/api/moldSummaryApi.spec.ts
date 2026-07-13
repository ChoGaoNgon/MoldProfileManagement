import { describe, it, expect, vi } from 'vitest'

const { mockGet } = vi.hoisted(() => ({ mockGet: vi.fn() }))
vi.mock('@/shared/api/httpClient', () => ({
  httpClient: { get: mockGet },
}))

import { fetchMoldSummary, fetchNgKpi } from './moldSummaryApi'

describe('fetchMoldSummary', () => {
  it('unwrap envelope .data.data', async () => {
    mockGet.mockResolvedValueOnce({
      data: { data: { total: 5, byStage: { production: 3, develop: 2 }, byStatus: { active: 5 } } },
    })
    const s = await fetchMoldSummary()
    expect(s.total).toBe(5)
    expect(s.byStage.production).toBe(3)
    expect(s.byStatus.active).toBe(5)
  })
})

describe('fetchNgKpi', () => {
  it('unwrap envelope .data.data', async () => {
    mockGet.mockResolvedValueOnce({
      data: {
        data: {
          total: 187,
          ngMolds: 23,
          ngRate: 12.3,
          canRun: 8,
          cannotRun: 15,
          topDefects: [{ label: 'Kẹt SP', count: 6 }],
          topMolds: [{ moldId: 1, code: 'K_A', name: 'A', count: 4 }],
        },
      },
    })
    const k = await fetchNgKpi()
    expect(k.ngMolds).toBe(23)
    expect(k.ngRate).toBe(12.3)
    expect(k.topDefects[0]?.label).toBe('Kẹt SP')
    expect(k.topMolds[0]?.code).toBe('K_A')
  })
})
