<script setup lang="ts">
/**
 * Dev-only (`/_design`) gallery rendering every shell component with mock data,
 * next to token swatches — used to eyeball parity against design/mold-profile.html.
 * Registered only when import.meta.env.DEV (see app/router).
 */
import { ref } from 'vue'
import { BADGE, type BadgeKind } from '@/shared/config/tokens'
import StatusBadge from '@/shared/components/StatusBadge.vue'
import GaugeBar from '@/shared/components/GaugeBar.vue'
import KpiCard from '@/shared/components/KpiCard.vue'
import DataTable, { type DataTableColumn } from '@/shared/components/DataTable.vue'
import ModalShell from '@/shared/components/ModalShell.vue'
import PageTabs, { type PageTab } from '@/shared/components/PageTabs.vue'
import FileChip from '@/shared/components/FileChip.vue'
import TimelineItem from '@/shared/components/TimelineItem.vue'
import { MOCK_MOLDS } from '@/shared/mocks/molds.mock'
import { MOCK_ACTIVITY } from '@/shared/mocks/activity.mock'
import { MOCK_DOCUMENTS } from '@/shared/mocks/documents.mock'

const badgeKinds = Object.keys(BADGE) as BadgeKind[]

const moldColumns: DataTableColumn[] = [
  { key: 'code', label: 'Mã khuôn', mono: true },
  { key: 'name', label: 'Tên khuôn' },
  { key: 'dept', label: 'Bộ phận' },
  { key: 'stage', label: 'Giai đoạn' },
  { key: 'maint', label: 'Bảo trì' },
  { key: 'shot', label: 'Tiến độ shot' },
]

const page = ref(1)
const modalOpen = ref(false)

const tabs: PageTab[] = [
  { key: 'overview', label: 'Tổng quan' },
  { key: 'maintenance', label: 'Bảo trì' },
  { key: 'documents', label: 'Tài liệu' },
]
const activeTab = ref('overview')
</script>

<template>
  <div class="flex flex-col gap-8">
    <header>
      <h2 class="text-xl font-bold text-ink">Design Reference</h2>
      <p class="text-sm text-muted">Tất cả component shell render bằng mock — soi parity với prototype.</p>
    </header>

    <!-- Token swatches -->
    <section class="flex flex-col gap-3">
      <h3 class="text-sm font-bold text-ink-soft">Bảng badge ngữ nghĩa</h3>
      <div v-for="kind in badgeKinds" :key="kind" class="flex flex-wrap items-center gap-2">
        <span class="w-20 text-xs font-semibold uppercase text-muted">{{ kind }}</span>
        <StatusBadge
          v-for="(_, code) in BADGE[kind]"
          :key="code"
          :kind="kind"
          :code="code"
          :label="code"
          :dot="kind === 'maint'"
        />
      </div>
    </section>

    <!-- KPI cards -->
    <section class="grid grid-cols-4 gap-4">
      <KpiCard label="Tổng khuôn" :value="128" accent="#1d4ed8" />
      <KpiCard label="Đang sản xuất" :value="74" accent="#15803d" />
      <KpiCard label="Sắp tới hạn" :value="9" accent="#b45309" :to="{ name: 'maintenance' }" />
      <KpiCard label="Quá hạn" :value="3" accent="#b91c1c" :to="{ name: 'maintenance' }" />
    </section>

    <!-- Gauges -->
    <section class="grid max-w-xl grid-cols-1 gap-4">
      <h3 class="text-sm font-bold text-ink-soft">GaugeBar (ok / near / over)</h3>
      <GaugeBar title="Shot — bình thường" :current="40000" :limit="100000" />
      <GaugeBar title="Shot — sắp tới hạn" :current="90000" :limit="100000" />
      <GaugeBar title="Shot — quá hạn" :current="104800" :limit="100000" />
    </section>

    <!-- DataTable -->
    <section class="flex flex-col gap-3">
      <h3 class="text-sm font-bold text-ink-soft">DataTable + phân trang</h3>
      <DataTable
        :columns="moldColumns"
        :rows="MOCK_MOLDS"
        :page="page"
        :page-size="3"
        :total="MOCK_MOLDS.length"
        @update:page="(p) => (page = p)"
      >
        <template #cell-dept="{ row }">
          <StatusBadge kind="dept" :code="row.dept" :label="row.dept" />
        </template>
        <template #cell-stage="{ row }">
          <StatusBadge kind="stage" :code="row.stage" :label="row.stageLabel" />
        </template>
        <template #cell-maint="{ row }">
          <StatusBadge kind="maint" :code="row.maint" :label="row.maintLabel" dot />
        </template>
        <template #cell-shot="{ row }">
          <GaugeBar title="" :current="row.shotCurrent" :limit="row.shotLimit" />
        </template>
      </DataTable>
    </section>

    <!-- Tabs + Modal -->
    <section class="flex flex-col gap-3">
      <h3 class="text-sm font-bold text-ink-soft">PageTabs + ModalShell</h3>
      <PageTabs v-model="activeTab" :tabs="tabs" />
      <p class="text-sm text-ink-soft">Tab đang chọn: <span class="font-mono">{{ activeTab }}</span></p>
      <div>
        <UButton color="primary" @click="modalOpen = true">Mở modal</UButton>
      </div>
      <ModalShell :open="modalOpen" title="Xác nhận bàn giao" @close="modalOpen = false">
        <p class="text-sm text-ink-soft">Khuôn chỉ được bàn giao một lần. Tiếp tục?</p>
        <template #footer>
          <UButton color="neutral" variant="ghost" @click="modalOpen = false">Hủy</UButton>
          <UButton color="primary" @click="modalOpen = false">Xác nhận</UButton>
        </template>
      </ModalShell>
    </section>

    <!-- File chips -->
    <section class="flex flex-col gap-3">
      <h3 class="text-sm font-bold text-ink-soft">FileChip</h3>
      <div class="flex flex-wrap gap-2">
        <FileChip
          v-for="doc in MOCK_DOCUMENTS"
          :key="doc.id"
          :name="doc.name"
          :size="doc.size"
          removable
        />
      </div>
    </section>

    <!-- Timeline -->
    <section class="flex max-w-xl flex-col gap-3">
      <h3 class="text-sm font-bold text-ink-soft">TimelineItem</h3>
      <div>
        <TimelineItem
          v-for="event in MOCK_ACTIVITY"
          :key="event.id"
          :title="event.title"
          :date="event.date"
          :dept="event.dept"
          :status="event.status"
          :status-code="event.statusCode"
          :desc="event.desc"
          :issues="event.issues"
        />
      </div>
    </section>
  </div>
</template>
