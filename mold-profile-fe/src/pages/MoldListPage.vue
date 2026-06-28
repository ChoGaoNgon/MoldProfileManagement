<script setup lang="ts">
import { ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import { useMoldList, MoldListTable, MOLD_PAGE_SIZE } from '@/features/mold-list'
import { MoldFormModal } from '@/features/mold-form'
import { STAGE_OPTIONS, type MoldDetail } from '@/entities/mold'
import { useAuthSession } from '@/features/auth/composables/useAuthSession'

const router = useRouter()
const { hasPermission } = useAuthSession()

const pageNum = ref(1)
const keyword = ref('')
const stage = ref('')
const showCreate = ref(false)

// Tìm/lọc luôn reset về trang 1 (CONTEXT §3.2).
watch([keyword, stage], () => {
  pageNum.value = 1
})

const { molds, page, isLoading, isFetching, isError, refetch } = useMoldList(pageNum, keyword, stage)
const stageItems = [{ label: 'Tất cả giai đoạn', value: '' }, ...STAGE_OPTIONS]

function onCreated(m: MoldDetail): void {
  showCreate.value = false
  router.push({ name: 'mold-detail', params: { id: m.moldId } })
}
</script>

<template>
  <div class="mx-auto flex min-h-screen max-w-6xl flex-col gap-4 p-6">
    <div class="flex flex-wrap items-center justify-between gap-2">
      <h1 class="text-xl font-bold">Danh sách khuôn</h1>
      <div class="flex items-center gap-2">
        <UButton
          icon="i-lucide-refresh-cw"
          color="neutral"
          variant="ghost"
          :loading="isFetching"
          @click="() => refetch()"
        >
          Tải lại
        </UButton>
        <UButton v-if="hasPermission('mold.create')" icon="i-lucide-plus" @click="showCreate = true">
          Thêm khuôn
        </UButton>
      </div>
    </div>

    <div class="flex flex-wrap items-center gap-2">
      <UInput v-model="keyword" icon="i-lucide-search" placeholder="Tìm mã / tên / model / khách hàng" class="w-72" />
      <USelect v-model="stage" :items="stageItems" class="w-48" />
      <span class="text-sm text-muted">{{ page?.total ?? 0 }} khuôn</span>
    </div>

    <UAlert
      v-if="isError"
      color="error"
      variant="subtle"
      icon="i-lucide-triangle-alert"
      title="Không tải được danh sách khuôn"
      description="Không kết nối được API /molds. Đặt VITE_USE_MOCK=true để xem dữ liệu mẫu."
    >
      <template #actions>
        <UButton color="error" variant="outline" size="sm" @click="() => refetch()">Thử lại</UButton>
      </template>
    </UAlert>

    <template v-else>
      <MoldListTable :rows="molds" :loading="isLoading" />

      <div v-if="page" class="flex items-center justify-end">
        <UPagination v-model:page="pageNum" :total="page.total" :items-per-page="MOLD_PAGE_SIZE" />
      </div>
    </template>

    <MoldFormModal
      v-if="showCreate"
      :open="showCreate"
      mode="create"
      @close="showCreate = false"
      @saved="onCreated"
    />
  </div>
</template>
