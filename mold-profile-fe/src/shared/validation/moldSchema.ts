import { z } from 'zod'

/** Field text optional: '' -> undefined (không gửi field rỗng xuống BE). */
const optText = z
  .string()
  .trim()
  .transform((v) => v || undefined)
  .optional()

/** Số optional: '' -> undefined; còn lại coerce sang number. */
const optNum = z.preprocess(
  (v) => (v === '' || v === null || v === undefined ? undefined : v),
  z.coerce.number().optional(),
)

/**
 * Schema form Thêm/Sửa khuôn (khớp validate BE §15 + đủ field NMD §8.1/§8.2 trừ field vòng đời).
 * Input là state dạng chuỗi (mọi <input> trả string); zod coerce/transform ra giá trị gửi đi.
 */
export const moldFormSchema = z.object({
  // Định danh
  code: z.string().trim().min(1, 'Mã khuôn bắt buộc').max(100, 'Tối đa 100 ký tự'),
  name: z.string().trim().min(1, 'Tên khuôn bắt buộc').max(255, 'Tối đa 255 ký tự'),
  customer: z.string().trim().min(1, 'Khách hàng bắt buộc'),
  model: optText,
  hiCode: optText,
  dieNo: optText,
  // Thông số khuôn
  type: optText,
  cavity: optNum,
  gateType: optText,
  hotRunner: optNum,
  waterScrew: optText,
  oilValve: optNum,
  weight: optNum,
  sprueDia: optText,
  locatingRing: optNum,
  size: optText,
  surface: optText,
  // Cơ cấu & date code
  insertSets: optNum,
  lifters: optNum,
  sliders: optNum,
  datePins: optNum,
  connectors: optNum,
  gasCoils: optNum,
  dateYear: optNum,
  dateMonth: optNum,
  dateDay: optNum,
  // Vật liệu & nhựa
  moldTemp: optText,
  plasticColor: optText,
  plasticProp: optText,
  coreMaterial: optText,
  // Tiếp nhận & vị trí
  receiveDate: optText,
  hskClass: optText,
  hskPos: optText,
  moldPos: optText,
  // `condition` (mô tả hiện trạng tự do) đã gỡ khỏi form — trùng nghĩa "Trạng thái"/"Giai đoạn"
  // gây nhầm. Cột DB giữ nguyên; update selective (bỏ qua null) không ghi đè giá trị cũ.
  status: optText,
  runnerType: optText,
  // Bảo trì & bảo hành
  warrantyShots: optNum,
  // Chỉ dùng khi TẠO khuôn (ghi 1 lần) — modal Sửa ẩn field này, BE MoldUpdateRequest
  // không nhận giá trị này (xem useMoldForm.ts loại field trước khi gọi updateMold).
  initialShots: z.coerce
    .number()
    .int('Số shot phải là số nguyên')
    .nonnegative('Số shot không được âm'),
  maintShotThreshold: z.coerce
    .number()
    .int('Ngưỡng shot phải là số nguyên')
    .positive('Ngưỡng shot phải > 0'),
  maxMaintDays: z.coerce
    .number()
    .int('TG bảo trì phải là số nguyên')
    .min(1, 'TG bảo trì tối đa phải từ 1–730 ngày')
    .max(730, 'TG bảo trì tối đa phải từ 1–730 ngày'),
  // Ghi chú
  specialNote: optText,
  maintNote: optText,
  note: optText,
})

export type MoldFormValues = z.infer<typeof moldFormSchema>

/** State thô của form (mọi field là chuỗi để bind v-model). */
export type MoldFormState = Record<keyof MoldFormValues, string>

export function emptyMoldForm(): MoldFormState {
  const keys: (keyof MoldFormValues)[] = [
    'code', 'name', 'customer', 'model', 'hiCode', 'dieNo',
    'type', 'cavity', 'gateType', 'hotRunner', 'waterScrew', 'oilValve', 'weight',
    'sprueDia', 'locatingRing', 'size', 'surface',
    'insertSets', 'lifters', 'sliders', 'datePins', 'connectors', 'gasCoils',
    'dateYear', 'dateMonth', 'dateDay',
    'moldTemp', 'plasticColor', 'plasticProp', 'coreMaterial',
    'receiveDate', 'hskClass', 'hskPos', 'moldPos', 'status', 'runnerType',
    'warrantyShots', 'initialShots', 'maintShotThreshold', 'maxMaintDays',
    'specialNote', 'maintNote', 'note',
  ]
  const s = {} as MoldFormState
  for (const k of keys) s[k] = ''
  s.initialShots = '0'
  s.maintShotThreshold = '100000'
  s.maxMaintDays = '240'
  return s
}

/** Map lỗi zod -> { field: message } (lấy lỗi đầu mỗi field). */
export function mapZodErrors(err: z.ZodError): Record<string, string> {
  const out: Record<string, string> = {}
  for (const issue of err.issues) {
    const key = String(issue.path[0] ?? '')
    if (key && !out[key]) out[key] = issue.message
  }
  return out
}
