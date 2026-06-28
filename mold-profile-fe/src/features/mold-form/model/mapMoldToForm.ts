import type { MoldDetail } from '@/entities/mold'
import type { MoldFormState } from '@/shared/validation/moldSchema'

const s = (v: unknown): string => (v === null || v === undefined ? '' : String(v))

/** MoldDetail (BE) -> state form (chuỗi) để preload khi Sửa. */
export function mapMoldToForm(m: MoldDetail): Partial<MoldFormState> {
  return {
    code: s(m.code),
    name: s(m.name),
    customer: s(m.customer),
    model: s(m.model),
    dieNo: s(m.dieNo),
    type: s(m.type),
    gateType: s(m.gateType),
    surface: s(m.surface),
    size: s(m.size),
    moldTemp: s(m.moldTemp),
    plasticColor: s(m.plasticColor),
    plasticProp: s(m.plasticProp),
    coreMaterial: s(m.coreMaterial),
    hskClass: s(m.hskClass),
    moldPos: s(m.moldPos),
    hskPos: s(m.hskPos),
    specialNote: s(m.specialNote),
    cavity: s(m.cavity),
    weight: s(m.weight),
    maintShotThreshold: s(m.maintShotThreshold ?? 100000),
    maxMaintDays: s(m.maxMaintDays ?? 240),
  }
}
