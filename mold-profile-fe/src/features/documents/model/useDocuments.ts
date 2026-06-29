import { computed } from 'vue'
import { useQuery, useQueryClient } from '@tanstack/vue-query'
import { listDocuments } from '../api/documentApi'
import type { DocItem } from '../api/documentApi'

/**
 * Server-state cho danh sách tài liệu.
 * - Không truyền moldId → thư viện chung (`/documents`).
 * - Truyền moldId → tài liệu khuôn (`/molds/{moldId}/documents`).
 * Dùng TanStack Query — KHÔNG lưu vào Pinia.
 */
export function useDocuments(moldId?: number) {
  const qc = useQueryClient()
  // Query key phân biệt toàn cục ('global') và từng khuôn (moldId số).
  const queryKey = ['documents', moldId ?? 'global'] as const

  const query = useQuery({
    queryKey,
    queryFn: () => listDocuments(moldId),
  })

  /** Kích hoạt re-fetch sau mọi mutation (create/update/delete doc hoặc version). */
  function invalidate(): void {
    qc.invalidateQueries({ queryKey })
  }

  return {
    documents: computed<DocItem[]>(() => query.data.value ?? []),
    isLoading: query.isLoading,
    isError: query.isError,
    invalidate,
  }
}
