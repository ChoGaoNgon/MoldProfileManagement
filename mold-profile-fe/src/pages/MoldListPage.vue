<script setup lang="ts">
import { ref } from 'vue'
import { useMoldList, MoldListTable } from '@/features/mold-list'
import { DEFAULT_PAGE_SIZE } from '@/shared/constants/pagination'

const pageNum = ref(1)
const { molds, page, isLoading, isFetching, isError, refetch } = useMoldList(pageNum)
</script>

<template>
  <div class="mx-auto flex min-h-screen max-w-5xl flex-col gap-4 p-6">
    <div class="flex items-center justify-between">
      <h1 class="text-xl font-bold">Danh sách khuôn</h1>
      <UButton
        icon="i-lucide-refresh-cw"
        color="neutral"
        variant="ghost"
        :loading="isFetching"
        @click="() => refetch()"
      >
        Tải lại
      </UButton>
    </div>

    <UAlert
      v-if="isError"
      color="error"
      variant="subtle"
      icon="i-lucide-triangle-alert"
      title="Không tải được danh sách khuôn"
      description="Backend chưa có API /admin/molds hoặc không kết nối được. Đặt VITE_USE_MOCK=true để xem dữ liệu mẫu."
    >
      <template #actions>
        <UButton color="error" variant="outline" size="sm" @click="() => refetch()">Thử lại</UButton>
      </template>
    </UAlert>

    <template v-else>
      <MoldListTable :rows="molds" :loading="isLoading" />

      <div v-if="page" class="flex items-center justify-between">
        <span class="text-sm text-muted">Tổng {{ page.total }} khuôn</span>
        <UPagination v-model:page="pageNum" :total="page.total" :items-per-page="DEFAULT_PAGE_SIZE" />
      </div>
    </template>
  </div>
</template>
