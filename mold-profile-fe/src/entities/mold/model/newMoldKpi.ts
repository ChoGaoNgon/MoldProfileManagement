/** Một khuôn mới có NG (thử khuôn không đạt) — top danh sách trong `NewMoldKpi`. */
export interface NgTrialItem {
  moldId: number
  code: string
  name: string
  ngCount: number
}

/** KPI khuôn mới cho Dashboard (khớp BE NewMoldKpiResponse). */
export interface NewMoldKpi {
  total: number
  onTime: number
  delayed: number
  topNgTrials: NgTrialItem[]
}
