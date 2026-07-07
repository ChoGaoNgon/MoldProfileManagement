import type { MoldStage } from './moldStage'

/** Hàng danh sách khuôn (khớp BE MoldListResponse.MoldListData). */
export interface MoldListItem {
  moldId: number
  code: string
  name: string
  customer: string | null
  model: string | null
  stage: MoldStage
  condition: string | null
  totalShots: number | null
  shotsAfterMaint: number | null
  maintShotThreshold: number | null
  lastMaintDate: string | null
  maxMaintDays: number | null
  status: string | null
  productCodes: string[]
  coreMaterial: string | null
  cavity: number | null
  runnerType: string | null
  locatingRing: number | null
  size: string | null
  moldPos: string | null
}

/** Chi tiết khuôn đầy đủ (khớp BE MoldResponse.MoldData). */
export interface MoldDetail {
  moldId: number
  code: string
  name: string
  stage: MoldStage
  customer?: string | null
  model?: string | null
  hiCode?: string | null
  dieNo?: string | null
  type?: string | null
  cavity?: number | null
  gateType?: string | null
  hotRunner?: number | null
  waterScrew?: string | null
  oilValve?: number | null
  weight?: number | null
  sprueDia?: string | null
  locatingRing?: number | null
  size?: string | null
  surface?: string | null
  insertSets?: number | null
  lifters?: number | null
  sliders?: number | null
  datePins?: number | null
  connectors?: number | null
  gasCoils?: number | null
  dateYear?: number | null
  dateMonth?: number | null
  dateDay?: number | null
  moldTemp?: string | null
  plasticColor?: string | null
  plasticProp?: string | null
  coreMaterial?: string | null
  specialNote?: string | null
  receiveDate?: string | null
  hskClass?: string | null
  hskPos?: string | null
  moldPos?: string | null
  condition?: string | null
  status?: string | null
  runnerType?: string | null
  warrantyShots?: number | null
  totalShots?: number | null
  lastProdDate?: string | null
  lastMaintDate?: string | null
  shotsAtLastMaint?: number | null
  shotsAfterMaint?: number | null
  maintShotThreshold?: number | null
  maxMaintDays?: number | null
  maintNote?: string | null
  note?: string | null
  planInspectDate?: string | null
  planMpDate?: string | null
  createdAt?: string | null
  updatedAt?: string | null
}
