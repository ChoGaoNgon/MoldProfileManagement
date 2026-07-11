import { computed } from 'vue'
import { useQuery } from '@tanstack/vue-query'
import type { MaintenanceReferences } from '@/entities/maintenance'
import { fetchReferences } from '../api/maintenanceApi'

const EMPTY: MaintenanceReferences = { guides: [], notes: [], checkItems: [] }

/**
 * Server-state tài liệu tham khảo bảo dưỡng (hướng dẫn/lưu ý/check sheet) — dùng chung cho mọi khuôn,
 * không phụ thuộc moldId nên chỉ 1 query key cố định. Query key ['maintenance-references'].
 */
export function useMaintenanceReferences() {
  const query = useQuery({ queryKey: ['maintenance-references'], queryFn: fetchReferences })

  return {
    // Default rỗng thay vì null — tránh v-if guard lặp lại ở mọi nơi template đọc guides/notes/checkItems.
    references: computed<MaintenanceReferences>(() => query.data.value ?? EMPTY),
    isLoading: query.isLoading,
  }
}
