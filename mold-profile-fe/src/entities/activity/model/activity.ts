/** Nhật ký hoạt động khuôn — khớp BE MoldActivityListResponse.ActivityItemData. */
export type ActivityAction = 'CREATE' | 'UPDATE' | 'DELETE'

export interface MoldActivity {
  id: number
  action: ActivityAction
  entityType: 'MOLD' | 'MOLD_PRODUCT' | 'MOLD_TRIAL' | 'MOLD_REPAIR'
  code: string | null
  summary: string
  /** JSON thô: CREATE = {field: value}; UPDATE = {field: {from, to}}; DELETE = null. */
  detail: string | null
  createdBy: string
  createdAt: string
}

export const ACTIVITY_ACTION_LABEL: Record<ActivityAction, string> = {
  CREATE: 'Tạo',
  UPDATE: 'Sửa',
  DELETE: 'Xóa',
}

/** 1 field đổi trong UPDATE. */
export interface ActivityChange {
  from: unknown
  to: unknown
}

/** Parse detail JSON an toàn → object (rỗng nếu null/lỗi). */
export function parseActivityDetail(detail: string | null): Record<string, unknown> {
  if (!detail) return {}
  try {
    const parsed: unknown = JSON.parse(detail)
    // JSON hợp lệ nhưng không phải object (vd literal "null", mảng, số) — tránh Object.entries throw ở nơi gọi.
    if (typeof parsed !== 'object' || parsed === null || Array.isArray(parsed)) return {}
    return parsed as Record<string, unknown>
  } catch {
    return {}
  }
}

/** true nếu value là dạng diff {from, to} (UPDATE). */
export function isChange(v: unknown): v is ActivityChange {
  return typeof v === 'object' && v !== null && 'from' in v && 'to' in v
}
