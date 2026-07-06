<script setup lang="ts">
import { ref, computed } from 'vue'
import { useMoldList, MoldListTable, MOLD_PAGE_SIZE } from '@/features/mold-list'

const pageNum = ref(1)
const keyword = ref('')
// Vị trí hiển thị mọi khuôn (không lọc stage) — dùng chung API list.
const { molds, page, isLoading, isFetching } = useMoldList(pageNum, keyword, () => '')
const startIndex = computed(() => (pageNum.value - 1) * MOLD_PAGE_SIZE)
</script>

<template>
  <section class="flex flex-col gap-4">
    <h1 class="text-[15px] font-bold text-ink">Vị trí khuôn</h1>
    <MoldListTable
      :rows="molds"
      :loading="isLoading || isFetching"
      :start-index="startIndex"
      variant="location"
      :page="pageNum"
      :page-size="MOLD_PAGE_SIZE"
      :total="page?.total ?? 0"
      @update:page="(p: number) => (pageNum = p)"
    />
  </section>
</template>
