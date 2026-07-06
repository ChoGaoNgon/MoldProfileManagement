/** Thống kê đếm khuôn (khớp BE MoldSummaryResponse.SummaryData). */
export interface MoldSummary {
  total: number
  /** Đếm theo stage — key = mã EMoldStage (develop/handover/production/maintenance/storage). */
  byStage: Record<string, number>
  /** Đếm theo status — key = mã EMoldStatus (active/maintenance/repair/stopped). */
  byStatus: Record<string, number>
}
