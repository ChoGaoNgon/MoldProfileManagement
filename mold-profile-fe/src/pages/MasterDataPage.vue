<script setup lang="ts">
import { ref, computed } from 'vue'
import { useAuthSession } from '@/features/auth/composables/useAuthSession'
import MasterDataManager from '@/features/master-data/ui/MasterDataManager.vue'

/** Định nghĩa một danh mục quản lý trong màn Master Data. */
interface CategoryDef {
  code: string
  label: string
}

/**
 * Danh sách danh mục Master Data hiển thị ở sidebar trái.
 * Hiện chỉ có documentCategory; mở rộng thêm các danh mục khác ở phase sau.
 */
const CATEGORIES: CategoryDef[] = [
  { code: 'documentCategory', label: 'Danh mục tài liệu' },
]

const { hasPermission } = useAuthSession()
const canManage = computed(() => hasPermission('master.manage'))

const selectedCode = ref<string>(CATEGORIES[0].code)

const selectedCategory = computed<CategoryDef>(
  () => CATEGORIES.find((c) => c.code === selectedCode.value) ?? CATEGORIES[0],
)
</script>

<template>
  <div class="flex flex-col gap-5 p-5">
    <!-- Tiêu đề trang -->
    <h1 class="text-xl font-bold text-ink">Master Data</h1>

    <!-- Cảnh báo không đủ quyền -->
    <div
      v-if="!canManage"
      class="flex flex-col items-center gap-3 rounded-xl border border-line bg-white py-16 text-center"
    >
      <UIcon name="i-lucide-lock" class="size-10 text-muted" aria-hidden="true" />
      <p class="text-sm font-semibold text-ink">Không đủ quyền truy cập</p>
      <p class="text-sm text-muted">
        Bạn cần quyền <code class="rounded bg-surface px-1 py-0.5 font-mono text-xs">master.manage</code>
        để quản lý Master Data.
      </p>
    </div>

    <!-- Layout hai cột: sidebar trái + bảng quản lý phải -->
    <div v-else class="flex gap-5 rounded-xl border border-line bg-white p-5">
      <!-- Sidebar trái: danh sách danh mục -->
      <aside class="w-52 shrink-0 border-r border-line pr-4">
        <p class="mb-2 text-xs font-semibold uppercase tracking-wide text-muted">Danh mục</p>
        <nav>
          <ul class="flex flex-col gap-0.5" role="list">
            <li v-for="cat in CATEGORIES" :key="cat.code">
              <button
                type="button"
                class="w-full rounded-lg px-3 py-2 text-left text-sm transition-colors"
                :class="
                  selectedCode === cat.code
                    ? 'bg-primary/10 font-semibold text-primary'
                    : 'text-ink hover:bg-surface'
                "
                :aria-current="selectedCode === cat.code ? 'page' : undefined"
                @click="selectedCode = cat.code"
              >
                {{ cat.label }}
              </button>
            </li>
          </ul>
        </nav>
      </aside>

      <!-- Phần phải: bảng quản lý giá trị -->
      <section class="min-w-0 flex-1">
        <MasterDataManager
          :category-code="selectedCategory.code"
          :category-label="selectedCategory.label"
        />
      </section>
    </div>
  </div>
</template>
