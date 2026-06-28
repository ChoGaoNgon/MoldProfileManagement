/** Giai đoạn vòng đời khuôn — khớp DB-code BE (EMoldStage / CONTEXT §6). */
export type MoldStage = 'develop' | 'handover' | 'production' | 'maintenance' | 'storage'

export const STAGE_LABEL: Record<MoldStage, string> = {
  develop: 'Đang phát triển',
  handover: 'Chờ bàn giao',
  production: 'Đang sản xuất',
  maintenance: 'Đang bảo trì',
  storage: 'Lưu kho',
}

/** Options cho dropdown lọc giai đoạn. */
export const STAGE_OPTIONS: { value: MoldStage; label: string }[] = (
  Object.keys(STAGE_LABEL) as MoldStage[]
).map((value) => ({ value, label: STAGE_LABEL[value] }))
