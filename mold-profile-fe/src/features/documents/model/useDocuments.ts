import { computed } from 'vue'
import { useQuery, useQueryClient } from '@tanstack/vue-query'
import { listDocuments } from '../api/documentApi'
import type { DocItem } from '../api/documentApi'

/**
 * Server-state cho danh sách tài liệu.
 * Dùng TanStack Query — KHÔNG lưu vào Pinia.
 */
export function useDocuments() {
  const qc = useQueryClient()

  const query = useQuery({
    queryKey: ['documents'] as const,
    queryFn: listDocuments,
  })

  /** Kích hoạt re-fetch sau mọi mutation (create/update/delete doc hoặc version). */
  function invalidate(): void {
    qc.invalidateQueries({ queryKey: ['documents'] })
  }

  return {
    documents: computed<DocItem[]>(() => query.data.value ?? []),
    isLoading: query.isLoading,
    isError: query.isError,
    invalidate,
  }
}
