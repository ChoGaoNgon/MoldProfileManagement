/** 1 mốc từ BE (GET). */
export interface Milestone {
  id: number
  code: string
  label: string | null
  seq: number
  planDate: string | null
  actualDate: string | null
  trialId: number | null
  late: boolean
}

/** 1 dòng editor gửi lên (PUT). */
export interface MilestoneInput {
  code: string
  label?: string
  planDate?: string
}
