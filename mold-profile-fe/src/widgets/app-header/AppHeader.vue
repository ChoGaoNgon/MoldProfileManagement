<script setup lang="ts">
import { ref, computed } from 'vue'
import { useRoute, RouterLink } from 'vue-router'
import { TAB_GROUPS } from '@/shared/config/tokens'
import AppIcon from '@/shared/components/AppIcon.vue'

const route = useRoute()
function isActive(name: string): boolean {
  return route.name === name
}

// Menu mobile (dưới lg). Đóng khi chọn mục hoặc bấm nền.
const menuOpen = ref(false)
const currentTitle = computed(() => route.meta.title ?? '')
</script>

<template>
  <header class="flex-none bg-brand-500">
    <!-- ===== Desktop (≥lg): 2 hàng tab — GIỮ NGUYÊN prototype ===== -->
    <div class="hidden lg:block">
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

      <!-- Hàng 2: tab (2 dòng vi/en). -->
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
    </div>

    <!-- ===== Mobile (<lg): tiêu đề màn + hamburger + dropdown ===== -->
    <div class="relative lg:hidden">
      <div class="flex items-center justify-between px-4 py-3">
        <span class="truncate text-[15px] font-bold text-white">{{ currentTitle }}</span>
        <button
          type="button"
          data-testid="mobile-menu-toggle"
          class="flex-none text-white"
          :aria-label="menuOpen ? 'Đóng menu điều hướng' : 'Mở menu điều hướng'"
          :aria-expanded="menuOpen"
          @click="menuOpen = !menuOpen"
        >
          <AppIcon :name="menuOpen ? 'close' : 'menu'" :size="24" />
        </button>
      </div>

      <!-- Nền chặn: bấm ngoài để đóng -->
      <div v-if="menuOpen" class="fixed inset-0 z-40" @click="menuOpen = false" />

      <!-- Dropdown xổ dưới header -->
      <nav
        v-if="menuOpen"
        data-testid="mobile-nav"
        class="absolute left-0 right-0 top-full z-50 max-h-[70vh] overflow-y-auto bg-white shadow-lg"
        aria-label="Điều hướng chính"
      >
        <template v-for="group in TAB_GROUPS" :key="group.label">
          <div class="bg-[#f0f1ec] px-4 py-2 text-[12px] font-semibold text-ink-soft">
            {{ group.label }}
          </div>
          <RouterLink
            v-for="item in group.items"
            :key="item.key"
            :to="{ name: item.route }"
            class="flex flex-col border-b border-line-soft px-4 py-2.5"
            :class="isActive(item.route) ? 'bg-brand-50 font-semibold text-brand-600' : 'text-ink'"
            @click="menuOpen = false"
          >
            <span class="text-[14px]">{{ item.label }}</span>
            <span class="text-[11px] text-muted">{{ item.en }}</span>
          </RouterLink>
        </template>
      </nav>
    </div>
  </header>
</template>
