import { computed, toValue, type MaybeRefOrGetter } from 'vue'
import { useQuery } from '@tanstack/vue-query'
import { fetchMoldActivities } from '../api/moldHistoryApi'

/** Server-state nhật ký khuôn. Query key ['mold-activities', moldId]. */
export function useMoldActivities(moldId: MaybeRefOrGetter<number>, enabled: MaybeRefOrGetter<boolean> = true) {
  const idRef = computed(() => toValue(moldId))
  const query = useQuery({
    queryKey: ['mold-activities', idRef] as const,
    queryFn: () => fetchMoldActivities(idRef.value),
    enabled: computed(() => Boolean(toValue(enabled)) && idRef.value > 0),
  })
  return {
    activities: computed(() => query.data.value ?? []),
    isLoading: query.isLoading,
    isError: query.isError,
  }
}
