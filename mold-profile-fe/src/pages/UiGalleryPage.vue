<script setup lang="ts">
import { ref } from 'vue'
import AppButton from '@/shared/components/AppButton.vue'
import AppInput from '@/shared/components/AppInput.vue'
import AppSelect from '@/shared/components/AppSelect.vue'
import AppCheckbox from '@/shared/components/AppCheckbox.vue'
import AppIcon from '@/shared/components/AppIcon.vue'
import StatusBadge from '@/shared/components/StatusBadge.vue'
import StatCard from '@/shared/components/StatCard.vue'
import SectionCard from '@/shared/components/SectionCard.vue'
import WarningBox from '@/shared/components/WarningBox.vue'
import BarChart from '@/shared/components/BarChart.vue'
import GaugeBar from '@/shared/components/GaugeBar.vue'
import DataTable, { type DataTableColumn } from '@/shared/components/DataTable.vue'
import ModalShell from '@/shared/components/ModalShell.vue'

const text = ref('')
const sel = ref<string | null>(null)
const checked = ref(false)
const modalOpen = ref(false)
const selItems = [
  { label: 'Hoạt động', value: 'active' },
  { label: 'Bảo dưỡng', value: 'maint' },
  { label: 'Dừng', value: 'stopped' },
]
const cols: DataTableColumn[] = [
  { key: 'code', label: 'Mã khuôn', mono: true },
  { key: 'name', label: 'Tên' },
  { key: 'status', label: 'Tình trạng' },
]
const rows = [
  { code: 'K-001', name: 'Khuôn A', status: 'ok' },
  { code: 'K-002', name: 'Khuôn B', status: 'danger' },
]
const bars = [
  { label: 'Kẹt SP', value: 12 },
  { label: 'Bavia', value: 8 },
  { label: 'Thiếu nhựa', value: 5 },
]
</script>

<template>
  <div class="flex flex-col gap-6 p-6">
    <h1 class="text-[18px] font-bold text-ink">UI Gallery — QA cạnh prototype</h1>

    <SectionCard title="Buttons">
      <div class="flex flex-wrap items-center gap-3">
        <AppButton>Primary</AppButton>
        <AppButton variant="secondary">Secondary</AppButton>
        <AppButton icon="add">Thêm mới</AppButton>
        <AppButton :loading="true">Đang lưu</AppButton>
        <AppButton :disabled="true">Disabled</AppButton>
        <AppButton size="sm">Small</AppButton>
      </div>
    </SectionCard>

    <SectionCard title="Badges & Icons">
      <div class="flex flex-wrap items-center gap-3">
        <StatusBadge kind="status" code="ok" label="Hoạt động" dot />
        <StatusBadge kind="status" code="warn" label="Bảo dưỡng" dot />
        <StatusBadge kind="status" code="danger" label="Sửa chữa" dot />
        <StatusBadge kind="status" code="neutral" label="Dừng" />
        <AppIcon name="settings" :size="22" />
        <AppIcon name="build" :size="22" color="#6b6fbf" />
      </div>
    </SectionCard>

    <SectionCard title="Form">
      <div class="flex max-w-md flex-col gap-3">
        <AppInput v-model="text" placeholder="Nhập mã khuôn…" />
        <AppSelect v-model="sel" :items="selItems" placeholder="Chọn tình trạng…" />
        <AppCheckbox v-model="checked" label="Đạt" />
        <AppButton @click="modalOpen = true">Mở modal</AppButton>
      </div>
    </SectionCard>

    <div class="grid grid-cols-3 gap-3">
      <StatCard label="Tổng số khuôn" :value="248" big />
      <StatCard label="Khuôn NG" :value="23" value-color="#c0392b" />
      <StatCard label="Tỉ lệ NG" value="9.3%" value-color="#c0392b" />
    </div>

    <SectionCard title="Charts & Gauge">
      <div class="flex flex-col gap-4">
        <BarChart :data="bars" color="#7a9e6e" />
        <GaugeBar title="Số shot từ lần bảo dưỡng" :current="85000" :limit="100000" />
      </div>
    </SectionCard>

    <SectionCard title="Table"><DataTable :columns="cols" :rows="rows">
      <template #cell-status="{ value }">
        <StatusBadge kind="status" :code="String(value)" :label="String(value)" dot />
      </template>
    </DataTable></SectionCard>

    <WarningBox title="Lưu ý đặc biệt">Khuôn này cần kiểm tra vòng ring trước khi chạy.</WarningBox>

    <ModalShell :open="modalOpen" title="Modal mẫu" @close="modalOpen = false">
      <p class="text-[13px] text-ink-soft">Nội dung modal khớp prototype (radius 10, shadow, fadeIn).</p>
      <template #footer>
        <AppButton variant="secondary" @click="modalOpen = false">Hủy</AppButton>
        <AppButton @click="modalOpen = false">Lưu</AppButton>
      </template>
    </ModalShell>
  </div>
</template>
