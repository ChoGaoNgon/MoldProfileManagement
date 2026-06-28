<script setup lang="ts">
import { ref, computed } from 'vue'
import ModalShell from '@/shared/components/ModalShell.vue'
import { useMoldActivities } from '../model/useMoldActivities'
import type { MoldActivityAction } from '../api/moldActivityApi'
import ActivityDetail from './ActivityDetail.vue'

const props = defineProps<{
  moldId: number
  open: boolean
}>()

const emit = defineEmits<{
  close: []
}>()

// Chỉ fetch khi modal đang mở — tránh request thừa khi chưa cần.
const enabledRef = computed(() => props.open)

const { activities, isLoading, isError } = useMoldActivities(
  computed(() => props.moldId),
  enabledRef,
)

/** Set ID các mục đang mở chi tiết (toggle expand/collapse). */
const expandedIds = ref(new Set<number>())

function toggleDetail(id: number): void {
  if (expandedIds.value.has(id)) {
    expandedIds.value.delete(id)
  } else {
    expandedIds.value.add(id)
  }
  // Trigger reactivity: tạo Set mới để Vue nhận diện thay đổi.
  expandedIds.value = new Set(expandedIds.value)
}

function pad(n: number): string {
  return String(n).padStart(2, '0')
}

/** Định dạng ISO datetime → "yyyy-MM-dd HH:mm" theo giờ địa phương. */
function fmtDateTime(value: string): string {
  const d = new Date(value)
  if (Number.isNaN(d.getTime())) return value
  return (
    `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}` +
    ` ${pad(d.getHours())}:${pad(d.getMinutes())}`
  )
}

type BadgeColor = 'success' | 'primary' | 'error'

function actionBadgeColor(action: MoldActivityAction): BadgeColor {
  if (action === 'CREATE') return 'success'
  if (action === 'DELETE') return 'error'
  return 'primary'
}

function actionLabel(action: MoldActivityAction): string {
  if (action === 'CREATE') return 'Tạo mới'
  if (action === 'DELETE') return 'Xóa'
  return 'Cập nhật'
}
</script>

<template>
  <ModalShell
    :open="open"
    title="Lịch sử hoạt động"
    :width="640"
    @close="emit('close')"
  >
    <!-- Loading -->
    <div v-if="isLoading" class="flex items-center justify-center py-10 text-muted">
      <UIcon name="i-lucide-loader-circle" class="mr-2 animate-spin" />
      Đang tải…
    </div>

    <!-- Error -->
    <UAlert
      v-else-if="isError"
      color="error"
      variant="subtle"
      icon="i-lucide-triangle-alert"
      title="Không tải được lịch sử hoạt động"
      description="Vui lòng thử lại hoặc kiểm tra kết nối API."
    />

    <!-- Empty -->
    <div
      v-else-if="activities.length === 0"
      class="py-10 text-center text-sm text-muted"
    >
      Chưa có hoạt động nào.
    </div>

    <!-- Timeline -->
    <ol v-else class="relative border-l border-line pl-6">
      <li
        v-for="item in activities"
        :key="item.id"
        class="mb-6 last:mb-0"
      >
        <!-- Dot trên timeline -->
        <span
          class="absolute -left-1.5 mt-1.5 size-3 rounded-full border border-white"
          :class="{
            'bg-success': item.action === 'CREATE',
            'bg-primary': item.action === 'UPDATE',
            'bg-error': item.action === 'DELETE',
          }"
          aria-hidden="true"
        />

        <!-- Header mục: timestamp + badge -->
        <div class="flex flex-wrap items-center gap-2">
          <time class="font-mono text-xs text-muted" :datetime="item.createdAt">
            {{ fmtDateTime(item.createdAt) }}
          </time>
          <UBadge
            :color="actionBadgeColor(item.action)"
            variant="subtle"
            size="sm"
          >
            {{ actionLabel(item.action) }}
          </UBadge>
          <span v-if="item.code" class="font-mono text-xs text-muted">{{ item.code }}</span>
        </div>

        <!-- Summary -->
        <p class="mt-1 text-sm font-medium text-ink">{{ item.summary }}</p>

        <!-- Người thao tác -->
        <p class="mt-0.5 text-xs text-muted">
          <UIcon name="i-lucide-user" class="mr-0.5 inline size-3" aria-hidden="true" />
          {{ item.createdBy }}
        </p>

        <!-- Nút "Xem chi tiết" — CHỈ hiện khi detail != null -->
        <UButton
          v-if="item.detail !== null"
          size="xs"
          variant="ghost"
          color="neutral"
          :icon="expandedIds.has(item.id) ? 'i-lucide-chevron-up' : 'i-lucide-chevron-down'"
          class="mt-1"
          @click="toggleDetail(item.id)"
        >
          {{ expandedIds.has(item.id) ? 'Ẩn chi tiết' : 'Xem chi tiết' }}
        </UButton>

        <!-- Panel chi tiết (expand/collapse) -->
        <div
          v-if="item.detail !== null && expandedIds.has(item.id)"
          class="mt-2 rounded-md border border-line bg-default p-3"
        >
          <ActivityDetail :action="item.action" :detail="item.detail" />
        </div>
      </li>
    </ol>
  </ModalShell>
</template>
