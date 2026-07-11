import { reactive, ref } from 'vue'
import { useMutation, useQueryClient } from '@tanstack/vue-query'
import { createLogger } from '@/shared/utils/logger'
import {
  moldFormSchema,
  mapZodErrors,
  emptyMoldForm,
  type MoldFormState,
} from '@/shared/validation/moldSchema'
import type { MoldDetail } from '@/entities/mold'
import { createMold, updateMold } from '../api/moldFormApi'

const log = createLogger('mold-form')

export interface UseMoldFormOptions {
  mode: 'create' | 'edit'
  moldId?: number
  initial?: Partial<MoldFormState>
  /**
   * Callback sau khi save thành công. Có thể async — được await trước khi mutation kết thúc.
   * Dùng để thực hiện thao tác hậu-create (vd thêm SP) trước khi điều hướng.
   */
  onSaved?: (saved: MoldDetail) => void | Promise<void>
}

/**
 * Form Thêm/Sửa khuôn: state chuỗi + validate bằng Zod (schema tái dùng) + submit qua
 * TanStack useMutation, invalidate cache list/detail. Không dùng @vee-validate/zod
 * (adapter chưa hỗ trợ zod v4) — validate trực tiếp trong composable, không ở component.
 */
export function useMoldForm(opts: UseMoldFormOptions) {
  const qc = useQueryClient()
  const values = reactive<MoldFormState>({ ...emptyMoldForm(), ...opts.initial })
  const errors = ref<Record<string, string>>({})

  const mutation = useMutation({
    mutationFn: (v: MoldFormState) => {
      const parsed = moldFormSchema.parse(v) // đã validate trước đó ở submit()
      if (opts.mode === 'edit' && opts.moldId) {
        // initialShots chỉ có ý nghĩa lúc TẠO khuôn — loại khỏi payload Sửa (xem moldFormApi.updateMold).
        const { initialShots: _initialShots, ...updateValues } = parsed
        return updateMold(opts.moldId, updateValues)
      }
      return createMold(parsed)
    },
    onSuccess: async (saved) => {
      log.info('saved', { mode: opts.mode, moldId: saved.moldId, code: saved.code })
      qc.invalidateQueries({ queryKey: ['molds'] })
      if (opts.moldId) qc.invalidateQueries({ queryKey: ['mold', opts.moldId] })
      if (opts.moldId) qc.invalidateQueries({ queryKey: ['mold-activities', opts.moldId] })
      // await để đảm bảo thao tác hậu-save (vd thêm SP trong create flow) hoàn tất trước khi mutation kết thúc.
      await opts.onSaved?.(saved)
    },
  })

  function submit(): void {
    const parsed = moldFormSchema.safeParse(values)
    if (!parsed.success) {
      errors.value = mapZodErrors(parsed.error)
      return
    }
    errors.value = {}
    mutation.mutate({ ...values })
  }

  return {
    values,
    errors,
    submit,
    isSaving: mutation.isPending,
    saveError: mutation.error,
  }
}
