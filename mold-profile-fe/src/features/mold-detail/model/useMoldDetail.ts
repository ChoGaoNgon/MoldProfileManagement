import { computed, toValue, type MaybeRefOrGetter } from 'vue'
import { useQuery } from '@tanstack/vue-query'
import { fetchMoldDetail } from '../api/moldDetailApi'

/** Chi tiết khuôn (server-state qua TanStack Query). */
export function useMoldDetail(id: MaybeRefOrGetter<number>) {
  const query = useQuery({
    queryKey: ['mold', computed(() => toValue(id))],
    queryFn: () => fetchMoldDetail(toValue(id)),
  })

  return {
    mold: computed(() => query.data.value),
    isLoading: query.isLoading,
    isError: query.isError,
    refetch: query.refetch,
  }
}
