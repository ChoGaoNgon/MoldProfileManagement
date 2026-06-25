import { computed, toValue, type MaybeRefOrGetter } from 'vue'
import { useQuery, keepPreviousData } from '@tanstack/vue-query'
import { DEFAULT_PAGE_SIZE } from '@/shared/constants/pagination'
import { fetchMoldList } from '../api/moldListApi'

/**
 * Composable danh sách khuôn (server-state qua TanStack Query).
 * Adaptable: nhận pageNum/pageSize dạng plain value, ref, hoặc getter (MaybeRefOrGetter).
 */
export function useMoldList(
  pageNum: MaybeRefOrGetter<number>,
  pageSize: MaybeRefOrGetter<number> = DEFAULT_PAGE_SIZE,
) {
  const params = computed(() => ({
    pageNum: toValue(pageNum),
    pageSize: toValue(pageSize),
  }))

  const query = useQuery({
    queryKey: ['molds', params],
    queryFn: () => fetchMoldList(params.value),
    placeholderData: keepPreviousData, // giữ data trang trước khi đổi trang (tránh nháy)
  })

  return {
    molds: computed(() => query.data.value?.data ?? []),
    page: computed(() => query.data.value?.page),
    isLoading: query.isLoading,
    isFetching: query.isFetching,
    isError: query.isError,
    error: query.error,
    refetch: query.refetch,
  }
}
