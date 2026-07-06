<script setup lang="ts">
import { useRoute, RouterLink } from 'vue-router'
import { TAB_GROUPS } from '@/shared/config/tokens'

const route = useRoute()
function isActive(name: string): boolean {
  return route.name === name
}
</script>

<template>
  <!-- Header nền chàm theo prototype: hàng 1 = tên 2 nhóm, hàng 2 = tab. KHÔNG có logo/branding. -->
  <header class="flex-none bg-brand-500">
    <!-- Hàng 1: tên nhóm -->
    <div class="flex px-6 pt-3">
      <div class="flex-1">
        <span class="block py-2.5 text-[15px] font-bold text-white">
          {{ TAB_GROUPS[0]!.label }}
        </span>
      </div>
      <div class="flex">
        <span
          class="rounded-t-md bg-[rgba(255,200,0,0.25)] px-5 py-2.5 text-[15px] font-bold text-white/90"
        >
          {{ TAB_GROUPS[1]!.label }}
        </span>
      </div>
    </div>

    <!-- Hàng 2: tab (2 dòng vi/en). <nav> = landmark a11y; overflow-x-auto tránh đẩy body scroll ngang khi viewport hẹp. -->
    <nav class="flex gap-6 overflow-x-auto px-6" aria-label="Điều hướng chính">
      <div class="flex flex-1 gap-1">
        <RouterLink
          v-for="item in TAB_GROUPS[0]!.items"
          :key="item.key"
          :to="{ name: item.route }"
          class="whitespace-nowrap rounded-t-md px-[18px] py-2.5 text-[13px] font-semibold transition-[filter] hover:brightness-95"
          :class="isActive(item.route)
            ? 'bg-white text-[#2d2d2d]'
            : 'bg-white/15 text-white/90'"
        >
          <span class="block">{{ item.label }}</span>
          <span class="mt-px block text-[11px] font-normal opacity-75">{{ item.en }}</span>
        </RouterLink>
      </div>
      <div class="flex gap-1">
        <RouterLink
          v-for="item in TAB_GROUPS[1]!.items"
          :key="item.key"
          :to="{ name: item.route }"
          class="whitespace-nowrap rounded-t-md px-[18px] py-2.5 text-[13px] font-semibold transition-[filter] hover:brightness-95"
          :class="isActive(item.route)
            ? 'bg-white text-[#2d2d2d]'
            : 'bg-white/15 text-white/90'"
        >
          <span class="block">{{ item.label }}</span>
          <span class="mt-px block text-[11px] font-normal opacity-75">{{ item.en }}</span>
        </RouterLink>
      </div>
    </nav>
  </header>
</template>
