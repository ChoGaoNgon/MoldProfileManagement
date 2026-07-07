<script setup lang="ts">
import { useMoldSummary } from '@/features/mold-summary'
import ChartPlaceholder from '@/features/mold-summary/ui/ChartPlaceholder.vue'
import StatCard from '@/shared/components/StatCard.vue'
import WarningBox from '@/shared/components/WarningBox.vue'

const { summary, isLoading, isError } = useMoldSummary()

/** Số đếm theo stage; "…" khi đang tải; "—" khi lỗi (tránh đọc nhầm "0 khuôn"); 0 khi thiếu key. */
function stageCount(stage: string): string {
  if (isLoading.value) return '…'
  if (isError.value) return '—'
  return String(summary.value?.byStage?.[stage] ?? 0)
}
</script>

<template>
  <div class="flex flex-col gap-5">
    <WarningBox v-if="isError" title="Không tải được thống kê">
      Vui lòng thử lại sau.
    </WarningBox>

    <!-- Khối 1: Khuôn MP -->
    <section class="rounded-lg border border-line bg-white p-5">
      <h2 class="mb-4 text-[14px] font-bold text-ink">Khuôn MP – Mass production tooling</h2>
      <div class="mb-4 grid grid-cols-1 gap-3 sm:grid-cols-3">
        <StatCard label="Tổng số khuôn" sub="Total tooling" :value="stageCount('production')" big />
        <StatCard label="Khuôn NG" sub="NG tooling" value="—" value-color="#999999" />
        <StatCard label="NG chạy được / không chạy được" sub="NG can / cannot run" value="—" value-color="#999999" />
      </div>
      <div class="grid grid-cols-1 gap-3 lg:grid-cols-2">
        <ChartPlaceholder title="Danh mục 10 lỗi hay xảy ra" sub="Top 10 NG by category" />
        <ChartPlaceholder title="Danh mục 10 khuôn hay lỗi" sub="Top 10 NG by tooling" />
      </div>
    </section>

    <!-- Khối 2: Khuôn mới -->
    <section class="rounded-lg border border-line bg-white p-5">
      <h2 class="mb-4 text-[14px] font-bold text-ink">Khuôn mới – Development tooling</h2>
      <div class="mb-4 grid grid-cols-1 gap-3 sm:grid-cols-3">
        <StatCard label="Tổng số" sub="Total tooling" :value="stageCount('develop')" big />
        <StatCard label="Đúng kế hoạch" sub="One time" value="—" value-color="#999999" />
        <StatCard label="Bị chậm" sub="Delay" value="—" value-color="#999999" />
      </div>
      <div class="grid grid-cols-1 gap-3 lg:grid-cols-2">
        <ChartPlaceholder title="Thử nhiều lần nhất" sub="Top 10 NG trial time" />
        <ChartPlaceholder title="Danh mục khuôn bị chậm" sub="Delay tooling list" />
      </div>
    </section>
  </div>
</template>
