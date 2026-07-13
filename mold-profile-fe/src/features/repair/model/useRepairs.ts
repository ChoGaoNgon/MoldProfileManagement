import { computed, toValue, type MaybeRefOrGetter } from 'vue'
import { useQuery, keepPreviousData } from '@tanstack/vue-query'
import type { RepairStatus } from '@/entities/repair'
import { fetchRepairs } from '../api/repairApi'

/** Danh sách phiếu sửa chữa hiển thị 10/trang (khớp quy ước MOLD_PAGE_SIZE). */
export const REPAIR_PAGE_SIZE = 10

export interface RepairFilters {
  status: MaybeRefOrGetter<RepairStatus | ''>
  keyword: MaybeRefOrGetter<string>
  page: MaybeRefOrGetter<number>
}

/**
 * Composable danh sách phiếu sửa chữa (server-state qua TanStack Query).
 * Adaptable: từng field filter nhận plain value, ref, hoặc getter.
 */
export function useRepairs(filters: RepairFilters) {
  const params = computed(() => ({
    pageNum: toValue(filters.page),
    pageSize: REPAIR_PAGE_SIZE,
    status: (toValue(filters.status) || undefined) as RepairStatus | undefined,
    keyword: toValue(filters.keyword) || undefined,
  }))

  const query = useQuery({
    queryKey: ['repairs', params],
    queryFn: () => fetchRepairs(params.value),
    placeholderData: keepPreviousData, // giữ data trang trước khi đổi trang (tránh nháy)
  })

  return {
    repairs: computed(() => query.data.value?.data ?? []),
    page: computed(() => query.data.value?.page),
    isLoading: query.isLoading,
    isFetching: query.isFetching,
    isError: query.isError,
    refetch: query.refetch,
  }
}
