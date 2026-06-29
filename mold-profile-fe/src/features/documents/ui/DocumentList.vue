<script setup lang="ts">
import { computed } from 'vue'
import type { DocItem } from '../api/documentApi'
import DocumentRow from './DocumentRow.vue'

const props = defineProps<{
  documents: DocItem[]
  /** Ngữ cảnh khuôn: truyền để DocumentRow dùng đúng endpoint + quyền mold.document.*. */
  moldId?: number
}>()

/**
 * Nhóm tài liệu theo category.
 * - category null → nhóm "Khác" (đứng cuối danh sách).
 * - Các category không null → sắp xếp theo alphabet tiếng Việt.
 */
const grouped = computed<[string, DocItem[]][]>(() => {
  const map = new Map<string, DocItem[]>()
  for (const doc of props.documents) {
    const key = doc.category ?? 'Khác'
    const group = map.get(key) ?? []
    group.push(doc)
    map.set(key, group)
  }
  return [...map.entries()].sort(([a], [b]) => {
    if (a === 'Khác') return 1
    if (b === 'Khác') return -1
    return a.localeCompare(b, 'vi')
  })
})
</script>

<template>
  <div class="flex flex-col gap-6">
    <section v-for="[category, items] in grouped" :key="category">
      <!-- Heading danh mục -->
      <h2 class="mb-3 text-sm font-bold text-ink-soft">
        {{ category }}
        <span class="ml-1 font-normal text-muted">({{ items.length }})</span>
      </h2>
      <!-- Danh sách tài liệu trong nhóm -->
      <div class="flex flex-col gap-2">
        <DocumentRow
          v-for="doc in items"
          :key="doc.documentId"
          :item="doc"
          :mold-id="props.moldId"
        />
      </div>
    </section>
  </div>
</template>
