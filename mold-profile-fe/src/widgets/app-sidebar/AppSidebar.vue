<script setup lang="ts">
import { useRoute, RouterLink } from 'vue-router'
import { NAV_ITEMS } from '@/shared/config/tokens'

defineProps<{ collapsed?: boolean }>()

const route = useRoute()

// Active highlight is keyed by route name (not URL prefix) so the index route
// '/' doesn't match everything. The mold-detail screen keeps "Danh sách khuôn"
// lit since it's reached from that list.
function isActive(name: string): boolean {
  if (name === 'mold-list' && route.name === 'mold-detail') return true
  return route.name === name
}

const today = new Date().toLocaleDateString('vi-VN', {
  weekday: 'long',
  day: '2-digit',
  month: '2-digit',
  year: 'numeric',
})
</script>

<template>
  <aside
    class="flex flex-none flex-col overflow-hidden whitespace-nowrap bg-sidebar text-slate-300 transition-[width] duration-200"
    :class="collapsed ? 'w-0' : 'w-[248px]'"
  >
    <div class="flex items-center gap-3 border-b border-slate-800 px-5 pb-4 pt-5">
      <div
        class="flex size-9 items-center justify-center rounded-lg bg-primary text-sm font-extrabold text-white"
      >
        HT
      </div>
      <div>
        <div class="text-sm font-bold leading-tight text-slate-50">HTMP · Hồ sơ khuôn</div>
        <div class="mt-0.5 text-[11px] text-slate-500">Mold Record System</div>
      </div>
    </div>

    <nav class="flex flex-1 flex-col gap-1 p-3">
      <RouterLink
        v-for="item in NAV_ITEMS"
        :key="item.key"
        :to="{ name: item.route }"
        class="flex items-center gap-2.5 rounded-lg border-l-[3px] px-3 py-2.5 text-[13.5px] font-semibold transition-colors"
        :class="
          isActive(item.route)
            ? 'border-primary bg-slate-800 text-white'
            : 'border-transparent text-slate-300 hover:bg-slate-800/60'
        "
      >
        <span
          class="size-1.5 flex-none rounded-sm"
          :class="isActive(item.route) ? 'bg-primary' : 'bg-slate-500'"
        />
        {{ item.label }}
      </RouterLink>
    </nav>

    <div class="border-t border-slate-800 px-5 py-3.5 text-[11px] leading-relaxed text-slate-500">
      <div class="font-semibold text-slate-400">Hôm nay</div>
      <div class="font-mono">{{ today }}</div>
    </div>
  </aside>
</template>
