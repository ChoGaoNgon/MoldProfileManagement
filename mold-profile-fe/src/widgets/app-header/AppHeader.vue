<script setup lang="ts">
import { useRoute, RouterLink } from 'vue-router'
import { TAB_GROUPS } from '@/shared/config/tokens'

const route = useRoute()

function isActive(name: string): boolean {
  return route.name === name
}
</script>

<template>
  <header class="sticky top-0 z-10 flex h-14 flex-none items-center gap-6 border-b-2 border-line bg-card px-6">
    <div class="flex items-center gap-2.5">
      <div class="flex size-8 items-center justify-center rounded-md bg-brand-500 text-[13px] font-extrabold text-white">
        HT
      </div>
      <div class="leading-tight">
        <div class="text-[14px] font-bold text-ink">ToolingHub</div>
        <div class="text-[11px] text-muted">Quản lý khuôn HTMP</div>
      </div>
    </div>

    <nav class="flex min-w-0 flex-1 items-center gap-5 overflow-x-auto">
      <div v-for="group in TAB_GROUPS" :key="group.label"
        class="flex flex-none items-center gap-0.5 rounded-md px-1.5"
        :class="group.highlight ? 'ml-auto bg-warn py-1' : ''">
        <span class="px-1.5 text-[11px] font-bold uppercase tracking-wide"
          :class="group.highlight ? 'text-warn-ink' : 'text-muted'">{{ group.label }}</span>
        <RouterLink v-for="item in group.items" :key="item.key" :to="{ name: item.route }"
          class="-mb-0.5 border-b-2 px-2.5 py-1.5 text-[13px] font-semibold transition-colors"
          :class="isActive(item.route)
            ? 'border-brand-500 text-ink'
            : 'border-transparent text-ink-soft hover:text-ink'">
          {{ item.label }}
        </RouterLink>
      </div>
    </nav>
  </header>
</template>
