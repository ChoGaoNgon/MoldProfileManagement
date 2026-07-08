import { computed, toValue, type MaybeRefOrGetter } from 'vue'
import { useQuery, keepPreviousData } from '@tanstack/vue-query'
import { fetchMoldList } from '../api/moldListApi'

/** Danh sách khuôn hiển thị 10/trang (CONTEXT §3.2). */
export const MOLD_PAGE_SIZE = 10

/**
 * Composable danh sách khuôn (server-state qua TanStack Query).
 * Adaptable: pageNum/keyword/stage nhận plain value, ref, hoặc getter.
 */
export function useMoldList(
  pageNum: MaybeRefOrGetter<number>,
  keyword: MaybeRefOrGetter<string>,
  stage: MaybeRefOrGetter<string>,
  delayed: MaybeRefOrGetter<boolean> = false,
) {
  const params = computed(() => ({
    pageNum: toValue(pageNum),
    pageSize: MOLD_PAGE_SIZE,
    keyword: toValue(keyword) || undefined,
    stage: toValue(stage) || undefined,
    delayed: toValue(delayed) || undefined,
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
    refetch: query.refetch,
  }
}
