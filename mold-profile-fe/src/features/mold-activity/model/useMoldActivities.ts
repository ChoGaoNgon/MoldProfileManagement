import { computed, toValue, type ComputedRef, type MaybeRefOrGetter } from 'vue'
import { useQuery } from '@tanstack/vue-query'
import { createLogger } from '@/shared/utils/logger'
import { fetchActivities, type ActivityItem } from '../api/moldActivityApi'

export type { ActivityItem } from '../api/moldActivityApi'
export type { MoldActivityAction, MoldActivityEntityType } from '../api/moldActivityApi'

const log = createLogger('mold-activity')

/**
 * Server-state cho lịch sử hoạt động của một khuôn.
 * Query key: `['mold-activities', moldId]`.
 * Chỉ fetch khi `enabled = true` — truyền ref mở modal để tránh fetch sớm.
 *
 * @param moldId - ID khuôn (ref, computed, hoặc getter).
 * @param enabled - Chỉ fetch khi true (vd: khi modal đang mở).
 */
export function useMoldActivities(
  moldId: MaybeRefOrGetter<number>,
  enabled: MaybeRefOrGetter<boolean>,
): {
  activities: ComputedRef<ActivityItem[]>
  isLoading: ComputedRef<boolean>
  isError: ComputedRef<boolean>
} {
  const idRef = computed(() => toValue(moldId))
  const enabledRef = computed(() => toValue(enabled))

  const query = useQuery({
    queryKey: ['mold-activities', idRef] as const,
    queryFn: () => {
      log.debug('fetchActivities', { moldId: idRef.value })
      return fetchActivities(idRef.value)
    },
    enabled: enabledRef,
  })

  return {
    activities: computed<ActivityItem[]>(() => query.data.value ?? []),
    isLoading: computed(() => query.isLoading.value),
    isError: computed(() => query.isError.value),
  }
}
