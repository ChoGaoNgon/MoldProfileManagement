import { computed, toValue, type MaybeRefOrGetter } from 'vue'
import { useQuery } from '@tanstack/vue-query'
import type { MoldListItem } from '@/entities/mold'
import { fetchMoldList } from '@/features/mold-list'

/**
 * Danh sách khuôn MP (`stage='production'`) cho dropdown chọn khuôn khi ghi nhận lỗi từ màn
 * `/repair` (không có sẵn `moldId` từ ngữ cảnh dòng bảng, khác lúc mở từ `MoldListTable`). Lấy 1
 * trang lớn (BE `MAX_PAGE_SIZE=100`) — đủ dùng cho dropdown, KHÔNG phân trang lại trong modal.
 * `enabled` cho phép tắt query khi form đã có `moldId` cố định (tránh gọi API thừa).
 */
export function useMoldOptions(enabled: MaybeRefOrGetter<boolean> = true) {
  const query = useQuery({
    queryKey: ['molds-for-repair-select'],
    queryFn: () => fetchMoldList({ pageNum: 1, pageSize: 100, stage: 'production' }),
    enabled: computed(() => toValue(enabled)),
    staleTime: 60 * 1000,
  })

  return {
    molds: computed<MoldListItem[]>(() => query.data.value?.data ?? []),
    isLoading: query.isLoading,
  }
}
