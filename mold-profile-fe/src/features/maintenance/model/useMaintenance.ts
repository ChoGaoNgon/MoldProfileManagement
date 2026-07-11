import { computed, toValue, type MaybeRefOrGetter } from 'vue'
import { useQuery, useMutation, useQueryClient } from '@tanstack/vue-query'
import { fetchMoldMaintenance, startMaintenance, completeMaintenance, type CompleteMaintenancePayload } from '../api/maintenanceApi'

/**
 * Server-state bản ghi bảo dưỡng hiện tại của 1 khuôn + bắt đầu/hoàn tất. Query key ['mold-maintenance', moldId].
 * `record = null` khi khuôn chưa từng bảo dưỡng.
 */
export function useMaintenance(moldId: MaybeRefOrGetter<number>) {
  const qc = useQueryClient()
  const idRef = computed(() => toValue(moldId))

  const query = useQuery({
    queryKey: ['mold-maintenance', idRef] as const,
    queryFn: () => fetchMoldMaintenance(idRef.value),
    enabled: computed(() => idRef.value > 0),
  })

  // Start/complete đều đổi cả danh sách "đến hạn" (khuôn vào/ra khỏi danh sách, đổi inProgress)
  // lẫn bản ghi hiện tại của khuôn — invalidate cả 2 key mỗi lần mutate thành công.
  function invalidateAfterMutate(): void {
    qc.invalidateQueries({ queryKey: ['maintenance-due'] })
    qc.invalidateQueries({ queryKey: ['mold-maintenance', idRef.value] })
  }

  const startMutation = useMutation({
    mutationFn: () => startMaintenance(idRef.value),
    onSuccess: invalidateAfterMutate,
  })

  const completeMutation = useMutation({
    mutationFn: (body: CompleteMaintenancePayload) => {
      const recordId = query.data.value?.id
      // Hoàn tất luôn cần recordId của bản ghi in_progress hiện tại — không nên tự ý gọi khi chưa start.
      if (!recordId) throw new Error('Chưa có bản ghi bảo dưỡng đang thực hiện')
      return completeMaintenance(recordId, body)
    },
    onSuccess: invalidateAfterMutate,
  })

  return {
    record: computed(() => query.data.value ?? null),
    isLoading: query.isLoading,
    start: () => startMutation.mutateAsync(),
    isStarting: startMutation.isPending,
    complete: (body: CompleteMaintenancePayload) => completeMutation.mutateAsync(body),
    isCompleting: completeMutation.isPending,
  }
}
