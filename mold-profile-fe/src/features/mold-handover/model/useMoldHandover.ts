import { computed, toValue, type MaybeRefOrGetter } from 'vue'
import { useQuery, useMutation, useQueryClient } from '@tanstack/vue-query'
import { fetchHandover, postHandover } from '../api/moldHandoverApi'

/** Server-state hồ sơ bàn giao khuôn + ghi nhận bàn giao mới. Query key ['mold-handover', moldId]. */
export function useMoldHandover(moldId: MaybeRefOrGetter<number>) {
  const qc = useQueryClient()
  const idRef = computed(() => toValue(moldId))

  const query = useQuery({
    queryKey: ['mold-handover', idRef] as const,
    queryFn: () => fetchHandover(idRef.value),
    enabled: computed(() => idRef.value > 0),
  })

  const record = useMutation({
    mutationFn: (form: FormData) => postHandover(idRef.value, form),
    onSuccess: () => {
      qc.invalidateQueries({ queryKey: ['mold-handover', idRef.value] })
      // Bàn giao đổi stage khuôn (develop → production) ở BE — invalidate danh sách khuôn để phản ánh ngay.
      qc.invalidateQueries({ queryKey: ['molds'] })
      // Hồ sơ bàn giao hiện cùng lịch sử thử khuôn (tab NMD) — refresh để không lệch dữ liệu.
      qc.invalidateQueries({ queryKey: ['mold-trials', idRef.value] })
    },
  })

  return {
    handover: computed(() => query.data.value ?? null),
    hasHandover: computed(() => !!query.data.value),
    isLoading: query.isLoading,
    submit: (form: FormData) => record.mutateAsync(form),
    isSubmitting: record.isPending,
    submitError: record.error,
  }
}
