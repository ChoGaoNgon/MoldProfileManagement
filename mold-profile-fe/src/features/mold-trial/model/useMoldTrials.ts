import { computed, toValue, type MaybeRefOrGetter } from 'vue'
import { useQuery, useMutation, useQueryClient } from '@tanstack/vue-query'
import { fetchTrials, recordTrial } from '../api/moldTrialApi'

/** Server-state danh sách thử khuôn + ghi nhận mới. Query key ['mold-trials', moldId]. */
export function useMoldTrials(moldId: MaybeRefOrGetter<number>) {
  const qc = useQueryClient()
  const idRef = computed(() => toValue(moldId))

  const query = useQuery({
    queryKey: ['mold-trials', idRef] as const,
    queryFn: () => fetchTrials(idRef.value),
    enabled: computed(() => idRef.value > 0),
  })

  const record = useMutation({
    mutationFn: (form: FormData) => recordTrial(idRef.value, form),
    onSuccess: () => {
      // Ghi nhận thử khuôn cũng sinh activity log — invalidate luôn tab lịch sử.
      qc.invalidateQueries({ queryKey: ['mold-trials', idRef.value] })
      qc.invalidateQueries({ queryKey: ['mold-activities', idRef.value] })
    },
  })

  return {
    trials: computed(() => query.data.value ?? []),
    isLoading: query.isLoading,
    isError: query.isError,
    record: (form: FormData) => record.mutateAsync(form),
    isRecording: record.isPending,
    recordError: record.error,
  }
}
