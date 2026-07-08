import { describe, it, expect, vi } from 'vitest'
vi.mock('@/shared/api/httpClient', () => ({
  httpClient: { get: vi.fn().mockResolvedValue({ data: { data: [{ id:1, code:'T0', seq:0, planDate:'2026-08-01', late:false }] } }),
                put: vi.fn().mockResolvedValue({ data: { data: [] } }) },
}))
import { fetchMilestones } from './moldMilestoneApi'
describe('fetchMilestones', () => {
  it('unwrap .data.data', async () => { const m = await fetchMilestones(1); expect(m[0].code).toBe('T0') })
})
