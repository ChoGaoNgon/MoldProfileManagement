import { computed } from 'vue'
import { useQuery } from '@tanstack/vue-query'
import type { DefectType } from '@/entities/repair'
import { fetchDefectTypes } from '../api/repairApi'

/**
 * Server-state danh mục lỗi (master_data category defectType) — dùng chung mọi form ghi nhận/sửa
 * phiếu, gần như không đổi nên `staleTime` dài. Query key ['defect-types'].
 */
export function useDefectTypes() {
  const query = useQuery({
    queryKey: ['defect-types'],
    queryFn: fetchDefectTypes,
    staleTime: 30 * 60 * 1000,
  })

  return {
    defectTypes: computed<DefectType[]>(() => query.data.value ?? []),
    isLoading: query.isLoading,
  }
}
