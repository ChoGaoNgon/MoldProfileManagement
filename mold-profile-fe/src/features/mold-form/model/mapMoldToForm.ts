import type { MoldDetail } from '@/entities/mold'
import type { MoldFormState } from '@/shared/validation/moldSchema'

const s = (v: unknown): string => (v === null || v === undefined ? '' : String(v))

/** MoldDetail (BE) -> state form (chuỗi) để preload khi Sửa. receiveDate cắt còn YYYY-MM-DD. */
export function mapMoldToForm(m: MoldDetail): Partial<MoldFormState> {
  return {
    code: s(m.code), name: s(m.name), customer: s(m.customer), model: s(m.model),
    hiCode: s(m.hiCode), dieNo: s(m.dieNo),
    type: s(m.type), cavity: s(m.cavity), gateType: s(m.gateType), hotRunner: s(m.hotRunner),
    waterScrew: s(m.waterScrew), oilValve: s(m.oilValve), weight: s(m.weight),
    sprueDia: s(m.sprueDia), locatingRing: s(m.locatingRing), size: s(m.size), surface: s(m.surface),
    insertSets: s(m.insertSets), lifters: s(m.lifters), sliders: s(m.sliders), datePins: s(m.datePins),
    connectors: s(m.connectors), gasCoils: s(m.gasCoils),
    dateYear: s(m.dateYear), dateMonth: s(m.dateMonth), dateDay: s(m.dateDay),
    moldTemp: s(m.moldTemp), plasticColor: s(m.plasticColor), plasticProp: s(m.plasticProp),
    coreMaterial: s(m.coreMaterial),
    receiveDate: m.receiveDate ? String(m.receiveDate).slice(0, 10) : '',
    hskClass: s(m.hskClass), hskPos: s(m.hskPos), moldPos: s(m.moldPos),
    condition: s(m.condition), status: s(m.status),
    warrantyShots: s(m.warrantyShots),
    maintShotThreshold: s(m.maintShotThreshold ?? 100000),
    maxMaintDays: s(m.maxMaintDays ?? 240),
    specialNote: s(m.specialNote), maintNote: s(m.maintNote), note: s(m.note),
  }
}
