import { computed } from 'vue'
import { useQuery } from '@tanstack/vue-query'
import type { MoldSummary } from '@/entities/mold'
import { fetchMoldSummary } from '../api/moldSummaryApi'

/** Server-state thống kê khuôn. Query key ['mold-summary'] (staleTime 30s toàn cục). */
export function useMoldSummary() {
  const query = useQuery({ queryKey: ['mold-summary'], queryFn: fetchMoldSummary })
  return {
    summary: computed<MoldSummary | null>(() => query.data.value ?? null),
    isLoading: query.isLoading,
    isError: query.isError,
  }
}
