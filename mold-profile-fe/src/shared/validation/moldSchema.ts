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
 * Schema form Thêm/Sửa khuôn (khớp validate BE §15). Input là state dạng chuỗi
 * (mọi <input> trả string); zod coerce/transform ra giá trị gửi đi.
 */
export const moldFormSchema = z.object({
  code: z.string().trim().min(1, 'Mã khuôn bắt buộc').max(100, 'Tối đa 100 ký tự'),
  name: z.string().trim().min(1, 'Tên khuôn bắt buộc').max(255, 'Tối đa 255 ký tự'),
  customer: z.string().trim().min(1, 'Khách hàng bắt buộc'),
  model: optText,
  dieNo: optText,
  type: optText,
  gateType: optText,
  surface: optText,
  size: optText,
  moldTemp: optText,
  plasticColor: optText,
  plasticProp: optText,
  coreMaterial: optText,
  hskClass: optText,
  moldPos: optText,
  hskPos: optText,
  specialNote: optText,
  cavity: optNum,
  weight: optNum,
  maintShotThreshold: z.coerce.number().int().positive('Ngưỡng shot phải > 0'),
  maxMaintDays: z.coerce.number().int().min(1).max(730, 'TG bảo trì 1–730 ngày'),
})

export type MoldFormValues = z.infer<typeof moldFormSchema>

/** State thô của form (mọi field là chuỗi để bind v-model). */
export interface MoldFormState {
  code: string
  name: string
  customer: string
  model: string
  dieNo: string
  type: string
  gateType: string
  surface: string
  size: string
  moldTemp: string
  plasticColor: string
  plasticProp: string
  coreMaterial: string
  hskClass: string
  moldPos: string
  hskPos: string
  specialNote: string
  cavity: string
  weight: string
  maintShotThreshold: string
  maxMaintDays: string
}

export function emptyMoldForm(): MoldFormState {
  return {
    code: '', name: '', customer: '', model: '', dieNo: '', type: '', gateType: '',
    surface: '', size: '', moldTemp: '', plasticColor: '', plasticProp: '', coreMaterial: '',
    hskClass: '', moldPos: '', hskPos: '', specialNote: '', cavity: '', weight: '',
    maintShotThreshold: '100000', maxMaintDays: '240',
  }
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
