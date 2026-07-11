import { computed, toValue, type MaybeRefOrGetter } from 'vue'
import { useQuery, useMutation, useQueryClient } from '@tanstack/vue-query'
import {
  fetchRepair,
  createRepair,
  updateRepair,
  startRepair,
  completeRepair,
  type UpdateRepairBody,
} from '../api/repairApi'

/**
 * Server-state chi tiết 1 phiếu sửa chữa (`id` optional — chỉ fetch khi có, vd mở DetailModal)
 * + 4 mutation tạo/sửa/bắt đầu/hoàn tất phiếu. Query key ['repair', id].
 *
 * `createRepair` tạo phiếu MỚI cho 1 khuôn bất kỳ (độc lập với `id` truyền vào composable — dùng
 * từ RepairListPage lúc chưa có phiếu nào đang xem), trong khi `updateRepair`/`startRepair`/
 * `completeRepair` thao tác đúng phiếu `id`.
 */
export function useRepair(id: MaybeRefOrGetter<number | undefined>) {
  const qc = useQueryClient()
  const idRef = computed(() => toValue(id))

  const query = useQuery({
    queryKey: ['repair', idRef] as const,
    queryFn: () => fetchRepair(idRef.value!),
    enabled: computed(() => !!idRef.value && idRef.value > 0),
  })

  // Mọi mutation đều đổi danh sách phiếu + có thể đổi molds.status → invalidate cả 2 key dùng chung.
  function invalidateCommon(): void {
    qc.invalidateQueries({ queryKey: ['repairs'] })
    qc.invalidateQueries({ queryKey: ['molds'] })
  }

  // Sửa/bắt đầu/hoàn tất thao tác đúng phiếu id hiện tại — invalidate thêm chi tiết phiếu đó
  // và nhật ký hoạt động của khuôn sở hữu phiếu (đọc từ data đã fetch, KHÔNG cần tham số thêm).
  function invalidateAfterDetailMutate(): void {
    invalidateCommon()
    const repairId = idRef.value
    if (repairId) qc.invalidateQueries({ queryKey: ['repair', repairId] })
    const moldId = query.data.value?.moldId
    if (moldId) qc.invalidateQueries({ queryKey: ['mold-activities', moldId] })
  }

  const createMutation = useMutation({
    mutationFn: ({ moldId, form }: { moldId: number; form: FormData }) => createRepair(moldId, form),
    onSuccess: (_result, variables) => {
      invalidateCommon()
      qc.invalidateQueries({ queryKey: ['mold-activities', variables.moldId] })
    },
  })

  const updateMutation = useMutation({
    mutationFn: (body: UpdateRepairBody) => updateRepair(idRef.value!, body),
    onSuccess: invalidateAfterDetailMutate,
  })

  const startMutation = useMutation({
    mutationFn: (body: { startDate?: string } = {}) => startRepair(idRef.value!, body),
    onSuccess: invalidateAfterDetailMutate,
  })

  const completeMutation = useMutation({
    mutationFn: (body: { endDate?: string; trialResult: string }) => completeRepair(idRef.value!, body),
    onSuccess: invalidateAfterDetailMutate,
  })

  return {
    detail: computed(() => query.data.value ?? null),
    isLoading: query.isLoading,

    createRepair: (moldId: number, form: FormData) => createMutation.mutateAsync({ moldId, form }),
    isCreating: createMutation.isPending,

    updateRepair: (body: UpdateRepairBody) => updateMutation.mutateAsync(body),
    isUpdating: updateMutation.isPending,

    startRepair: (body: { startDate?: string } = {}) => startMutation.mutateAsync(body),
    isStarting: startMutation.isPending,

    completeRepair: (body: { endDate?: string; trialResult: string }) => completeMutation.mutateAsync(body),
    isCompleting: completeMutation.isPending,
  }
}
