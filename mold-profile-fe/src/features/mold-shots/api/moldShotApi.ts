import { httpClient } from '@/shared/api/httpClient'

/** Payload ghi nhận shot — khớp BE RecordShotRequest. shots cho phép ÂM để điều chỉnh giảm. */
export interface RecordShotBody {
  shotDate: string
  shots: number
  note?: string
}

/** Trạng thái shot khuôn sau khi cộng dồn — khớp BE ShotRecordResponse.ShotData. */
export interface ShotRecordResult {
  moldId: number
  totalShots: number
  shotsAfterMaint: number
  maintShotThreshold: number
  dueByShot: boolean
}

/** Ghi nhận shot khuôn (cộng dồn total_shots/shots_after_maint). POST /molds/{id}/shots. */
export async function recordShot(moldId: number, body: RecordShotBody): Promise<ShotRecordResult> {
  const { data } = await httpClient.post<{ data: ShotRecordResult }>(`/molds/${moldId}/shots`, body)
  return data.data
}
