/** Lifecycle stage keys — mirror the STAGE token table in shared/config/tokens.ts. */
export type StageKey = 'develop' | 'handover' | 'production' | 'maintenance' | 'storage'

/** Maintenance status keys — mirror the MAINT token table. */
export type MaintKey = 'ok' | 'near' | 'due' | 'over' | 'na'

/** Owning department keys — mirror the DEPT token table. */
export type DeptKey = 'NMD' | 'MOLD' | 'FACTORY' | 'PROD' | 'PC'

/**
 * Row shape used by the shell's mock mold list. Intentionally a flat,
 * display-oriented partial of the real domain model (built in a later phase).
 */
export interface MoldRow {
  id: string
  code: string
  name: string
  dept: DeptKey
  stage: StageKey
  stageLabel: string
  maint: MaintKey
  maintLabel: string
  shotCurrent: number
  shotLimit: number
}
