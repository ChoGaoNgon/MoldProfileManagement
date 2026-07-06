import { describe, it, expect, vi } from 'vitest'

vi.mock('@/shared/api/httpClient', () => ({
  httpClient: {
    get: vi.fn().mockResolvedValue({
      data: { data: { total: 5, byStage: { production: 3, develop: 2 }, byStatus: { active: 5 } } },
    }),
  },
}))

import { fetchMoldSummary } from './moldSummaryApi'

describe('fetchMoldSummary', () => {
  it('unwrap envelope .data.data', async () => {
    const s = await fetchMoldSummary()
    expect(s.total).toBe(5)
    expect(s.byStage.production).toBe(3)
    expect(s.byStatus.active).toBe(5)
  })
})
