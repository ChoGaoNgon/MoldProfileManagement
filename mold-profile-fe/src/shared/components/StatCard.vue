<script setup lang="ts">
/**
 * KPI dashboard theo prototype: nhãn (ngoài) + hộp giá trị nền olive với số lớn.
 * `sub` = nhãn tiếng Anh nhỏ dưới nhãn chính (vd "Total tooling").
 * `big` = số 36px (KPI chính); mặc định 28px. `valueColor` = màu số (mặc định #2d2d2d).
 */
withDefaults(
  defineProps<{ label: string; value: string | number; valueColor?: string; big?: boolean; sub?: string }>(),
  { valueColor: '#2d2d2d', big: false },
)
</script>

<template>
  <div class="flex flex-col">
    <span class="text-[12px] text-ink-soft">{{ label }}</span>
    <span v-if="sub" class="text-[11px] text-[#888888]">{{ sub }}</span>
    <div
      class="mt-1.5 flex min-h-[90px] items-center justify-center rounded-md border border-[#c8ccbe] bg-[#e8ecdf] p-3.5"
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
