import { describe, it, expect } from 'vitest'
import { moldFormSchema, emptyMoldForm } from './moldSchema'

describe('moldFormSchema runner/status', () => {
  it('chấp nhận runnerType + status; bỏ field rỗng', () => {
    const base = { ...emptyMoldForm(), code: 'K1', name: 'N', customer: 'C', runnerType: 'Hot', status: 'active' }
    const parsed = moldFormSchema.parse(base)
    expect(parsed.runnerType).toBe('Hot')
    expect(parsed.status).toBe('active')
    const empty = moldFormSchema.parse({ ...emptyMoldForm(), code: 'K1', name: 'N', customer: 'C' })
    expect(empty.runnerType).toBeUndefined()
  })
  it('emptyMoldForm có runnerType/status rỗng', () => {
    expect(emptyMoldForm().runnerType).toBe('')
    expect(emptyMoldForm().status).toBe('')
  })
})
