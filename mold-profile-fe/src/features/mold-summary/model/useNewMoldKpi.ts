import { computed } from 'vue'
import { useQuery } from '@tanstack/vue-query'
import type { NewMoldKpi } from '@/entities/mold'
import { fetchNewMoldKpi } from '../api/newMoldKpiApi'

/** Server-state KPI khuôn mới. Query key ['new-mold-kpi'] (staleTime 30s toàn cục). */
export function useNewMoldKpi() {
  const query = useQuery({ queryKey: ['new-mold-kpi'], queryFn: fetchNewMoldKpi })
  return {
    kpi: computed<NewMoldKpi | null>(() => query.data.value ?? null),
    isLoading: query.isLoading,
    isError: query.isError,
  }
}
