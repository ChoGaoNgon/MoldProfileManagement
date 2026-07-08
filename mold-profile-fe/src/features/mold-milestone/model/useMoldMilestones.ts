import { computed, toValue, type MaybeRefOrGetter } from 'vue'
import { useQuery, useMutation, useQueryClient } from '@tanstack/vue-query'
import type { MilestoneInput } from '@/entities/milestone'
import { fetchMilestones, saveMilestones } from '../api/moldMilestoneApi'

/**
 * Server-state cho kế hoạch mốc (milestone) của một khuôn.
 * Query key: `['mold-milestones', moldId]`. Mutation save (PUT bulk) invalidate cùng key.
 *
 * @param moldId - moldId có thể là ref, computed, hoặc getter function (MaybeRefOrGetter).
 */
export function useMoldMilestones(moldId: MaybeRefOrGetter<number>) {
  const qc = useQueryClient()
  const idRef = computed(() => toValue(moldId))

  const query = useQuery({
    queryKey: ['mold-milestones', idRef] as const,
    queryFn: () => fetchMilestones(idRef.value),
    enabled: computed(() => idRef.value > 0),
  })

  const saveM = useMutation({
    mutationFn: (list: MilestoneInput[]) => saveMilestones(idRef.value, list),
    onSuccess: () => qc.invalidateQueries({ queryKey: ['mold-milestones', idRef.value] }),
  })

  return {
    milestones: computed(() => query.data.value ?? []),
    isLoading: query.isLoading,
    /** Lưu (PUT bulk) — trả Promise để caller await; throws nếu thất bại, `saveError` cũng được set. */
    save: (list: MilestoneInput[]) => saveM.mutateAsync(list),
    isSaving: saveM.isPending,
    saveError: saveM.error,
  }
}
