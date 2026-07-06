<script setup lang="ts">
import { useRoute, RouterLink } from 'vue-router'
import { TAB_GROUPS } from '@/shared/config/tokens'

const route = useRoute()

function isActive(name: string): boolean {
  return route.name === name
}
</script>

<template>
  <header
    class="sticky top-0 z-10 flex h-16 flex-none items-center gap-6 border-b border-line bg-white px-6"
  >
    <div class="flex items-center gap-2.5">
      <div
        class="flex size-9 items-center justify-center rounded-lg bg-primary text-sm font-extrabold text-white"
      >
        HT
      </div>
      <div class="leading-tight">
        <div class="text-sm font-bold text-ink">ToolingHub</div>
        <div class="text-[11px] text-muted">Quản lý khuôn HTMP</div>
      </div>
    </div>

    <nav class="flex min-w-0 flex-1 items-center gap-6 overflow-x-auto">
      <div
        v-for="group in TAB_GROUPS"
        :key="group.label"
        class="flex flex-none items-center gap-1 rounded-lg px-2 py-1"
        :class="group.highlight ? 'ml-auto bg-amber-50 ring-1 ring-amber-200' : ''"
      >
        <span
          class="px-1.5 text-[11px] font-bold uppercase tracking-wide"
          :class="group.highlight ? 'text-amber-700' : 'text-muted'"
        >
          {{ group.label }}
        </span>
        <RouterLink
          v-for="item in group.items"
          :key="item.key"
          :to="{ name: item.route }"
          class="rounded-md px-3 py-1.5 text-[13px] font-semibold transition-colors"
          :class="
            isActive(item.route)
              ? 'bg-primary text-white'
              : 'text-ink-soft hover:bg-surface hover:text-ink'
          "
        >
          {{ item.label }}
        </RouterLink>
      </div>
    </nav>
  </header>
</template>
