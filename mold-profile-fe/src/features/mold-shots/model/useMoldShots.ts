import { computed, toValue, type MaybeRefOrGetter } from 'vue'
import { useMutation, useQueryClient } from '@tanstack/vue-query'
import { recordShot, type RecordShotBody } from '../api/moldShotApi'

/**
 * Ghi nhận shot khuôn — mutation cộng dồn total_shots/shots_after_maint (BE cho phép âm).
 * Adaptable: moldId nhận plain value, ref, hoặc getter.
 */
export function useMoldShots(moldId: MaybeRefOrGetter<number>) {
  const qc = useQueryClient()
  const idRef = computed(() => toValue(moldId))

  const mutation = useMutation({
    mutationFn: (body: RecordShotBody) => recordShot(idRef.value, body),
    onSuccess: () => {
      // Danh sách khuôn + màn Bảo dưỡng đọc totalShots/shotsAfterMaint — refresh ngay để phản ánh.
      qc.invalidateQueries({ queryKey: ['molds'] })
      qc.invalidateQueries({ queryKey: ['maintenance-due'] })
      // Ghi nhận shot cũng publish MoldActivityEvent (BE) — refresh nhật ký thay đổi trong modal Sửa.
      qc.invalidateQueries({ queryKey: ['mold-activities', idRef.value] })
    },
  })

  return {
    record: (body: RecordShotBody) => mutation.mutateAsync(body),
    isRecording: mutation.isPending,
    recordError: mutation.error,
  }
}
