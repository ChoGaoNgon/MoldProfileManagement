<script setup lang="ts">
import { useMoldSummary, useNewMoldKpi, useNgKpi, NgTrialBarList, DelayListLink } from '@/features/mold-summary'
import NgBarChart from '@/features/mold-summary/ui/NgBarChart.vue'
import StatCard from '@/shared/components/StatCard.vue'
import WarningBox from '@/shared/components/WarningBox.vue'
import AppIcon from '@/shared/components/AppIcon.vue'

const { isError } = useMoldSummary()
const { kpi } = useNewMoldKpi()
const { ngKpi, isLoading: isNgLoading, isError: isNgError } = useNgKpi()

/** "—" khi KPI chưa có (đang tải/lỗi) — tránh đọc nhầm "0 khuôn". */
function kpiVal(v: number | undefined): string {
  return v === undefined ? '—' : String(v)
}

/** Số KPI NG khuôn MP; "…" khi đang tải; "—" khi lỗi/chưa có (tránh đọc nhầm "0 khuôn"). */
function ngStat(v: number | undefined): string {
  if (isNgLoading.value) return '…'
  if (isNgError.value) return '—'
  return v === undefined ? '—' : String(v)
}
</script>

<template>
  <div class="flex flex-col gap-5">
    <WarningBox v-if="isError || isNgError" title="Không tải được thống kê">
      Vui lòng thử lại sau.
    </WarningBox>

    <!-- Khối 1: Khuôn MP -->
    <section class="rounded-lg border border-line bg-white p-5">
      <h2 class="mb-4 text-[14px] font-bold text-ink">Khuôn MP – Mass production tooling</h2>
      <div class="mb-4 grid grid-cols-1 gap-3 sm:grid-cols-3">
        <StatCard label="Tổng số khuôn" sub="Total tooling" :value="ngStat(ngKpi?.total)" big />

        <!-- Bọc router-link sang danh sách sửa chữa lỗi mở (Task 3 đọc query status=open). -->
        <router-link
          :to="{ name: 'repair', query: { status: 'open' } }"
          class="block cursor-pointer"
          :aria-label="`Khuôn NG ${ngStat(ngKpi?.ngMolds)}, tỉ lệ ${ngStat(ngKpi?.ngRate)}% khuôn MP — xem danh sách sửa chữa`"
        >
          <StatCard label="Khuôn NG" sub="NG tooling" :value="ngStat(ngKpi?.ngMolds)" value-color="#c0392b" />
          <div class="mt-1 text-center text-[11px] text-muted">{{ ngStat(ngKpi?.ngRate) }}% khuôn MP</div>
        </router-link>

        <div class="flex flex-col">
          <span class="text-[12px] text-ink-soft">NG chạy được / không chạy được</span>
          <span class="text-[11px] text-[#888888]">NG can / cannot run</span>
          <div
            class="mt-1.5 flex min-h-[90px] items-center justify-center gap-5 rounded-md border border-[#c8ccbe] bg-[#e8ecdf] p-3.5"
          >
            <div class="flex items-center gap-1.5">
              <AppIcon name="check_circle" color="#27ae60" />
              <div class="flex flex-col items-start">
                <span data-testid="ng-can-run" class="text-[20px] font-bold tabular-nums" style="color: #27ae60">{{
                  ngStat(ngKpi?.canRun)
                }}</span>
                <span class="text-[10px] text-ink-soft">Chạy được</span>
              </div>
            </div>
            <div class="flex items-center gap-1.5">
              <AppIcon name="cancel" color="#c0392b" />
              <div class="flex flex-col items-start">
                <span data-testid="ng-cannot-run" class="text-[20px] font-bold tabular-nums" style="color: #c0392b">{{
                  ngStat(ngKpi?.cannotRun)
                }}</span>
                <span class="text-[10px] text-ink-soft">Không chạy được</span>
              </div>
            </div>
          </div>
        </div>
      </div>
      <div class="grid grid-cols-1 gap-3 lg:grid-cols-2">
        <NgBarChart
          title="Danh mục 10 lỗi hay xảy ra"
          sub="Top 10 NG by category"
          :items="(ngKpi?.topDefects ?? []).map((d) => ({ label: d.label, value: d.count }))"
        />
        <NgBarChart
          title="Danh mục 10 khuôn hay lỗi"
          sub="Top 10 NG by tooling"
          :items="(ngKpi?.topMolds ?? []).map((m) => ({ label: m.code, value: m.count }))"
        />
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
