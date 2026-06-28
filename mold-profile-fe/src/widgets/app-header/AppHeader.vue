<script setup lang="ts">
import { computed, ref } from 'vue'
import { useRoute } from 'vue-router'

const emit = defineEmits<{ toggle: [] }>()

const route = useRoute()
const title = computed<string>(() => route.meta.title ?? 'HTMP')

interface DeptOption {
  label: string
  value: string
}

// "Department viewpoint" filter from the prototype. Mock-only for the shell —
// it does not emit/filter anything yet (wired in a later feature phase).
const deptOptions: DeptOption[] = [
  { label: 'Tất cả bộ phận', value: 'all' },
  { label: 'NMD (New Model)', value: 'NMD' },
  { label: 'Bộ phận khuôn', value: 'MOLD' },
  { label: 'Sản xuất', value: 'PROD' },
  { label: 'Phòng PC', value: 'PC' },
]
const dept = ref<string>('all')
</script>

<template>
  <header
    class="sticky top-0 z-10 flex h-16 flex-none items-center gap-4 border-b border-line bg-white px-7"
  >
    <UButton
      icon="i-lucide-panel-left"
      color="neutral"
      variant="ghost"
      aria-label="Đóng/mở menu"
      @click="emit('toggle')"
    />
    <h1 class="text-[17px] font-bold leading-tight text-ink">{{ title }}</h1>
    <div class="flex-1" />
    <div class="flex items-center gap-2 text-xs text-ink-soft">
      <span class="text-muted">Góc nhìn bộ phận</span>
      <USelect v-model="dept" :items="deptOptions" class="w-44" />
    </div>
  </header>
</template>
