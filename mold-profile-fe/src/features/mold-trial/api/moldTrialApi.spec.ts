import { describe, it, expect, vi } from 'vitest'

vi.mock('@/shared/api/httpClient', () => ({
  httpClient: { get: vi.fn().mockResolvedValue({ data: { data: [{ id: 1, seq: 1, type: 'trial', trialNo: 1, files: [] }] } }) },
}))

import { fetchTrials } from './moldTrialApi'

describe('fetchTrials', () => {
  it('unwrap .data.data', async () => {
    const t = await fetchTrials(1)
    expect(t[0].trialNo).toBe(1)
  })
})
