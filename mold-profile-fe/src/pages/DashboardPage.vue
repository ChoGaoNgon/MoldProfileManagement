<script setup lang="ts">
import { useMoldSummary, useNewMoldKpi, NgTrialBarList, DelayListLink } from '@/features/mold-summary'
import ChartPlaceholder from '@/features/mold-summary/ui/ChartPlaceholder.vue'
import StatCard from '@/shared/components/StatCard.vue'
import WarningBox from '@/shared/components/WarningBox.vue'

const { summary, isLoading, isError } = useMoldSummary()
const { kpi } = useNewMoldKpi()

/** Số đếm theo stage; "…" khi đang tải; "—" khi lỗi (tránh đọc nhầm "0 khuôn"); 0 khi thiếu key. */
function stageCount(stage: string): string {
  if (isLoading.value) return '…'
  if (isError.value) return '—'
  return String(summary.value?.byStage?.[stage] ?? 0)
}

/** "—" khi KPI chưa có (đang tải/lỗi) — tránh đọc nhầm "0 khuôn". */
function kpiVal(v: number | undefined): string {
  return v === undefined ? '—' : String(v)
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
        <StatCard label="Tổng số" sub="Total tooling" :value="kpiVal(kpi?.total)" big />
        <StatCard label="Đúng kế hoạch" sub="One time" :value="kpiVal(kpi?.onTime)" />
        <StatCard label="Bị chậm" sub="Delay" :value="kpiVal(kpi?.delayed)" />
      </div>
      <div class="grid grid-cols-1 gap-3 lg:grid-cols-2">
        <NgTrialBarList :items="kpi?.topNgTrials ?? []" />
        <DelayListLink :count="kpi?.delayed ?? 0" />
      </div>
    </section>
  </div>
</template>
