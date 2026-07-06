<script setup lang="ts">
/**
 * KPI dashboard theo prototype: nhãn (ngoài) + hộp giá trị nền olive với số lớn.
 * `big` = số 36px (dùng cho KPI chính "Tổng số khuôn"); mặc định 28px.
 * `valueColor` = màu số (mặc định #2d2d2d; đỏ #c0392b, xanh #27ae60...).
 */
withDefaults(
  defineProps<{ label: string; value: string | number; valueColor?: string; big?: boolean }>(),
  { valueColor: '#2d2d2d', big: false },
)
</script>

<template>
  <div class="flex flex-col">
    <span class="mb-1.5 text-[12px] text-ink-soft">{{ label }}</span>
    <div
      class="flex min-h-[90px] items-center justify-center rounded-md border border-[#c8ccbe] bg-[#e8ecdf] p-3.5"
    >
      <span
        class="font-bold tabular-nums"
        :class="big ? 'text-[36px]' : 'text-[28px]'"
        :style="{ color: valueColor }"
      >
        {{ value }}
      </span>
    </div>
  </div>
</template>
