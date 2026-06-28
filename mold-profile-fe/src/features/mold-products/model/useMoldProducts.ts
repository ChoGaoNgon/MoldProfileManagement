import { computed, toValue, type MaybeRefOrGetter } from 'vue'
import { useQuery, useMutation, useQueryClient } from '@tanstack/vue-query'
import { createLogger } from '@/shared/utils/logger'
import { fetchProducts, addProduct, removeProduct } from '../api/moldProductApi'

const log = createLogger('mold-products')

/**
 * Server-state cho danh sách sản phẩm của một khuôn.
 * Query key: `['mold-products', moldId]`. Cả hai mutation add/remove đều invalidate cùng key.
 *
 * @param moldId - moldId có thể là ref, computed, hoặc getter function (MaybeRefOrGetter).
 */
export function useMoldProducts(moldId: MaybeRefOrGetter<number>) {
  const qc = useQueryClient()
  const idRef = computed(() => toValue(moldId))

  const query = useQuery({
    queryKey: ['mold-products', idRef] as const,
    queryFn: () => fetchProducts(idRef.value),
  })

  function invalidate(): void {
    qc.invalidateQueries({ queryKey: ['mold-products', idRef.value] })
  }

  const addMutation = useMutation({
    mutationFn: (code: string) => addProduct(idRef.value, code),
    onSuccess: (_data, code) => {
      log.info('addProduct', { moldId: idRef.value, code })
      invalidate()
    },
  })

  const removeMutation = useMutation({
    mutationFn: (code: string) => removeProduct(idRef.value, code),
    onSuccess: (_data, code) => {
      log.info('removeProduct', { moldId: idRef.value, code })
      invalidate()
    },
    onError: (err, code) => {
      log.warn('removeProductFailed', { moldId: idRef.value, code, err })
    },
  })

  return {
    products: computed<string[]>(() => query.data.value ?? []),
    isLoading: query.isLoading,
    isError: query.isError,
    /**
     * Thêm SP — trả Promise để caller có thể await (vd clear input sau khi thành công).
     * Throws nếu mutation thất bại; `addError` cũng được set.
     */
    add: (code: string): Promise<void> => addMutation.mutateAsync(code),
    /** Xóa SP — trả Promise để caller await (vd đóng popup xác nhận sau khi xong). Throws nếu thất bại; `removeError` cũng được set. */
    remove: (code: string): Promise<void> => removeMutation.mutateAsync(code),
    /** true khi bất kỳ mutation nào đang chạy — dùng để disable tương tác. */
    isMutating: computed<boolean>(
      () => addMutation.isPending.value || removeMutation.isPending.value,
    ),
    /** true chỉ khi đang thêm SP — dùng cho loading state nút "Thêm SP". */
    isAdding: addMutation.isPending,
    /** Lỗi từ mutation thêm SP (reset khi mutation thành công hoặc chạy lại). */
    addError: addMutation.error,
    /** Lỗi từ mutation xóa SP (reset khi mutation thành công hoặc chạy lại). */
    removeError: removeMutation.error,
  }
}
