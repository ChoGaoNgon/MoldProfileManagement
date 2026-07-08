import { describe, it, expect, vi } from 'vitest'

vi.mock('@/shared/api/httpClient', () => ({
  httpClient: {
    get: vi.fn().mockResolvedValue({
      data: {
        data: {
          total: 12,
          onTime: 9,
          delayed: 3,
          topNgTrials: [{ moldId: 5, code: 'K_A', name: 'X', ngCount: 4 }],
        },
      },
    }),
  },
}))

import { fetchNewMoldKpi } from './newMoldKpiApi'

describe('fetchNewMoldKpi', () => {
  it('unwrap .data.data', async () => {
    const k = await fetchNewMoldKpi()
    expect(k.delayed).toBe(3)
    expect(k.topNgTrials[0].ngCount).toBe(4)
  })
})
