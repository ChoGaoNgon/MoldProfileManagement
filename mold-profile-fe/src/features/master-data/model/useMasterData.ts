import { computed, toValue, type MaybeRefOrGetter } from 'vue'
import { useQuery, useMutation, useQueryClient } from '@tanstack/vue-query'
import { createLogger } from '@/shared/utils/logger'
import {
  listMasterData,
  createMasterData,
  updateMasterData,
  deleteMasterData,
} from '../api/masterDataApi'
import type {
  MasterDataItem,
  CreateMasterDataBody,
  UpdateMasterDataBody,
} from '../api/masterDataApi'

const log = createLogger('master-data')

/**
 * Server-state cho danh sách item của một categoryCode.
 *
 * Query key: `['master-data', categoryCode]`.
 * Cả ba mutation (create/update/remove) đều invalidate cùng key sau khi thành công.
 *
 * @param categoryCode - có thể là ref, computed, hoặc getter (MaybeRefOrGetter).
 */
export function useMasterData(categoryCode: MaybeRefOrGetter<string>) {
  const qc = useQueryClient()
  const codeRef = computed(() => toValue(categoryCode))

  const query = useQuery({
    queryKey: ['master-data', codeRef] as const,
    queryFn: () => listMasterData(codeRef.value),
  })

  function invalidate(): void {
    qc.invalidateQueries({ queryKey: ['master-data', codeRef.value] })
  }

  const createMutation = useMutation({
    mutationFn: (body: CreateMasterDataBody) => createMasterData(codeRef.value, body),
    onSuccess: (_data, body) => {
      log.info('create:ok', { categoryCode: codeRef.value, label: body.label })
      invalidate()
    },
    onError: (err) => {
      log.warn('create:failed', { categoryCode: codeRef.value, err })
    },
  })

  const updateMutation = useMutation({
    mutationFn: ({ id, body }: { id: number; body: UpdateMasterDataBody }) =>
      updateMasterData(codeRef.value, id, body),
    onSuccess: (_data, { id }) => {
      log.info('update:ok', { categoryCode: codeRef.value, id })
      invalidate()
    },
    onError: (err) => {
      log.warn('update:failed', { categoryCode: codeRef.value, err })
    },
  })

  const removeMutation = useMutation({
    mutationFn: (id: number) => deleteMasterData(codeRef.value, id),
    onSuccess: (_data, id) => {
      log.info('remove:ok', { categoryCode: codeRef.value, id })
      invalidate()
    },
    onError: (err) => {
      log.warn('remove:failed', { categoryCode: codeRef.value, err })
    },
  })

  return {
    items: computed<MasterDataItem[]>(() => query.data.value ?? []),
    isLoading: query.isLoading,
    isError: query.isError,
    /** Tạo item mới — ném lỗi nếu thất bại (caller dùng try/catch). */
    create: (body: CreateMasterDataBody): Promise<MasterDataItem> =>
      createMutation.mutateAsync(body),
    /** Cập nhật item — ném lỗi nếu thất bại. */
    update: (id: number, body: UpdateMasterDataBody): Promise<void> =>
      updateMutation.mutateAsync({ id, body }),
    /** Xóa item — ném lỗi nếu thất bại. */
    remove: (id: number): Promise<void> => removeMutation.mutateAsync(id),
    isCreating: createMutation.isPending,
    isUpdating: updateMutation.isPending,
    isRemoving: removeMutation.isPending,
    isMutating: computed<boolean>(
      () =>
        createMutation.isPending.value ||
        updateMutation.isPending.value ||
        removeMutation.isPending.value,
    ),
  }
}
