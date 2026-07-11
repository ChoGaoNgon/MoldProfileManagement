import type { MoldDetail } from '@/entities/mold'
import type { MoldFormState } from '@/shared/validation/moldSchema'

const s = (v: unknown): string => (v === null || v === undefined ? '' : String(v))

/**
 * Định dạng giá trị ngày của BE về `YYYY-MM-DD` theo **giờ địa phương** cho <input type=date>.
 *
 * BE trả Date dạng ISO UTC (vd `2026-06-26T17:00:00.000+00:00`); KHÔNG cắt 10 ký tự đầu vì đó là
 * ngày theo UTC — lệch 1 ngày so với ngày thực (giờ VN) mà màn chi tiết hiển thị. Lệch này khiến mỗi
 * lần lưu đẩy receiveDate lùi 1 ngày → nhật ký báo "thay đổi" dù người dùng không sửa.
 */
export const toDateInput = (v: unknown): string => {
  if (v === null || v === undefined || v === '') return ''
  const d = new Date(String(v))
  if (Number.isNaN(d.getTime())) return ''
  const p = (n: number): string => String(n).padStart(2, '0')
  return `${d.getFullYear()}-${p(d.getMonth() + 1)}-${p(d.getDate())}`
}

/** MoldDetail (BE) -> state form (chuỗi) để preload khi Sửa. receiveDate format theo giờ địa phương. */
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
    receiveDate: toDateInput(m.receiveDate),
    hskClass: s(m.hskClass), hskPos: s(m.hskPos), moldPos: s(m.moldPos),
    status: s(m.status),
    runnerType: s(m.runnerType),
    warrantyShots: s(m.warrantyShots),
    // Field chỉ dùng khi TẠO khuôn — modal Sửa không hiện field này, giữ mặc định '0' vô hại.
    initialShots: '0',
    maintShotThreshold: s(m.maintShotThreshold ?? 100000),
    maxMaintDays: s(m.maxMaintDays ?? 240),
    specialNote: s(m.specialNote), maintNote: s(m.maintNote), note: s(m.note),
  }
}
