import { computed } from 'vue'
import { useQuery } from '@tanstack/vue-query'
import type { DueMold } from '@/entities/maintenance'
import { fetchDue } from '../api/maintenanceApi'

/** Server-state danh sách khuôn đến hạn bảo dưỡng. Query key ['maintenance-due']. */
export function useMaintenanceDue() {
  const query = useQuery({ queryKey: ['maintenance-due'], queryFn: fetchDue })

  return {
    due: computed<DueMold[]>(() => query.data.value?.due ?? []),
    count: computed<number>(() => query.data.value?.count ?? 0),
    isLoading: query.isLoading,
  }
}
