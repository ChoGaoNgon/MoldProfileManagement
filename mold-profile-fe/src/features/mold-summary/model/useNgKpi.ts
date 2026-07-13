import { computed } from 'vue'
import { useQuery } from '@tanstack/vue-query'
import type { NgKpi } from '@/entities/mold'
import { fetchNgKpi } from '../api/moldSummaryApi'

/** Server-state KPI NG khuôn MP. Query key ['ng-kpi'] (staleTime 30s toàn cục). */
export function useNgKpi() {
  const query = useQuery({ queryKey: ['ng-kpi'], queryFn: fetchNgKpi })
  return {
    ngKpi: computed<NgKpi | null>(() => query.data.value ?? null),
    isLoading: query.isLoading,
    isError: query.isError,
  }
}
