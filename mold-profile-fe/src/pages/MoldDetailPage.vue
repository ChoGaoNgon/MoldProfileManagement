<script setup lang="ts">
import { computed, ref } from 'vue'
import { useRouter } from 'vue-router'
import { useMoldDetail, OverviewTab, DocsTab } from '@/features/mold-detail'
import { MoldFormModal, mapMoldToForm } from '@/features/mold-form'
import { ActivityTimelineModal } from '@/features/mold-activity'
import { STAGE_LABEL } from '@/entities/mold'
import StatusBadge from '@/shared/components/StatusBadge.vue'
import PageTabs from '@/shared/components/PageTabs.vue'
import { useAuthSession } from '@/features/auth/composables/useAuthSession'

const props = defineProps<{ id: string }>()
const router = useRouter()
const { hasPermission } = useAuthSession()
const moldId = computed(() => Number(props.id))
const { mold, isLoading, isError } = useMoldDetail(moldId)

const activeTab = ref('overview')
const showEdit = ref(false)
const showActivity = ref(false)
const tabs = [
  { key: 'overview', label: 'Tổng quan' },
  { key: 'trial', label: 'Thử khuôn' },
  { key: 'handover', label: 'Bàn giao' },
  { key: 'incidents', label: 'Khuôn sự cố' },
  { key: 'maintenance', label: 'Bảo trì' },
  { key: 'docs', label: 'Tài liệu' },
]
</script>

<template>
  <div class="mx-auto max-w-6xl p-6">
    <UButton
      variant="ghost"
      color="neutral"
      icon="i-lucide-chevron-left"
      @click="router.push({ name: 'mold-list' })"
    >
      Danh sách khuôn
    </UButton>

    <div v-if="isLoading" class="py-10 text-center text-muted">Đang tải…</div>

    <UAlert
      v-else-if="isError || !mold"
      class="mt-3"
      color="error"
      variant="subtle"
      icon="i-lucide-triangle-alert"
      title="Không tải được chi tiết khuôn"
      description="Khuôn không tồn tại hoặc không kết nối được API."
    />

    <template v-else>
      <div class="mt-3 flex flex-wrap items-start justify-between gap-2">
        <div>
          <div class="flex items-center gap-2">
            <h1 class="text-xl font-bold text-ink">{{ mold.name }}</h1>
            <StatusBadge kind="stage" :code="mold.stage" :label="STAGE_LABEL[mold.stage]" />
          </div>
          <p class="mt-1 text-sm text-muted">
            <span class="font-mono">{{ mold.code }}</span>
            · {{ mold.customer ?? '—' }} · {{ mold.model ?? '—' }} · {{ mold.moldPos ?? '—' }}
          </p>
        </div>
        <div class="flex items-center gap-2">
          <UButton
            variant="ghost"
            color="neutral"
            icon="i-lucide-history"
            @click="showActivity = true"
          >
            Lịch sử hoạt động
          </UButton>
          <UButton v-if="hasPermission('mold.edit')" icon="i-lucide-pencil" @click="showEdit = true">Sửa</UButton>
        </div>
      </div>

      <PageTabs v-model="activeTab" :tabs="tabs" class="mt-4" />

      <OverviewTab v-if="activeTab === 'overview'" :mold="mold" />
      <DocsTab v-else-if="activeTab === 'docs'" :mold-id="mold.moldId" />
      <div v-else class="p-10 text-center text-muted">Tab này sẽ được build ở phase sau.</div>

      <MoldFormModal
        v-if="showEdit"
        :open="showEdit"
        mode="edit"
        :mold-id="mold.moldId"
        :initial="mapMoldToForm(mold)"
        @close="showEdit = false"
        @saved="showEdit = false"
      />

      <ActivityTimelineModal
        :mold-id="moldId"
        :open="showActivity"
        @close="showActivity = false"
      />
    </template>
  </div>
</template>
