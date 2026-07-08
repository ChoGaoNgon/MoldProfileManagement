/** Loại sự kiện thử khuôn — khớp BE EMoldTrialType. */
export type TrialType = 'receive' | 'trial' | 'send' | 'fixed'
export type TrialResult = 'OK' | 'NG'

/** File đính kèm 1 sự kiện thử khuôn (ảnh/tài liệu). */
export interface TrialFile {
  fileId: number
  originalName: string
  contentType: string | null
  isImage: boolean
}

/** 1 dòng "hiện trạng" ghi nhận theo trial — khớp BE MoldTrialListResponse.ConditionData. */
export interface TrialCondition {
  id: number
  seq: number
  category: string | null
  description: string | null
  errorCode: string | null
  cause: string | null
  resolved: boolean
  resolvedAt: string | null
  files: TrialFile[]
}

/** Sự kiện thử khuôn — khớp BE MoldTrialListResponse.MoldTrialItemData. */
export interface MoldTrial {
  id: number
  seq: number
  type: TrialType
  result?: TrialResult | null
  trialNo?: number | null
  defects?: string | null
  place?: string | null
  note?: string | null
  eventDate: string
  createdBy: string | null
  files: TrialFile[]
  conditions?: TrialCondition[]
}

export const TRIAL_TYPE_LABEL: Record<TrialType, string> = {
  receive: 'Nhận bàn giao từ nhà máy',
  trial: 'Ghi nhận thử khuôn',
  send: 'Gửi nhà máy sửa',
  fixed: 'Nhà máy sửa xong',
}

/** Map kết quả thử khuôn → mã màu badge dùng chung (design-system). */
export function trialResultToBadgeCode(result: string | null | undefined): 'ok' | 'danger' | 'neutral' {
  if (result === 'OK') return 'ok'
  if (result === 'NG') return 'danger'
  return 'neutral'
}
