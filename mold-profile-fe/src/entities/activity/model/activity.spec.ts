import { describe, it, expect } from 'vitest'
import { parseActivityDetail } from './activity'

describe('parseActivityDetail', () => {
  it('trả về {} khi detail null', () => {
    expect(parseActivityDetail(null)).toEqual({})
  })

  it('parse object hợp lệ', () => {
    expect(parseActivityDetail(JSON.stringify({ code: 'K1' }))).toEqual({ code: 'K1' })
  })

  it('trả về {} khi JSON parse ra literal null (không throw)', () => {
    expect(parseActivityDetail('null')).toEqual({})
  })

  it('trả về {} khi JSON parse ra mảng (không throw)', () => {
    expect(parseActivityDetail('[1,2]')).toEqual({})
  })

  it('trả về {} khi JSON không hợp lệ', () => {
    expect(parseActivityDetail('{invalid')).toEqual({})
  })
})
