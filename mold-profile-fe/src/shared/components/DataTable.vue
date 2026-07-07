<script setup lang="ts" generic="T extends object = Record<string, unknown>">
import { computed } from 'vue'
import TablePagination from './TablePagination.vue'

/** Column descriptor; `mono` renders cells in the monospace font (codes/ids). */
export interface DataTableColumn {
  key: string
  label: string
  align?: 'left' | 'center' | 'right'
  mono?: boolean
}

const props = defineProps<{
  columns: DataTableColumn[]
  rows: T[]
  loading?: boolean
  /** Pagination is shown only when page/pageSize/total are all provided. */
  page?: number
  pageSize?: number
  total?: number
}>()

const emit = defineEmits<{ 'update:page': [page: number]; 'row-click': [row: T] }>()

function alignClass(align?: DataTableColumn['align']): string {
  if (align === 'right') return 'text-right'
  if (align === 'center') return 'text-center'
  return 'text-left'
}

// Generic rows are constrained to `object` (so interface types like MoldRow are
// accepted); the cast is needed to index by an arbitrary column key.
function cellValue(row: T, key: string): unknown {
  return (row as Record<string, unknown>)[key]
}

const showPagination = (): boolean =>
  props.page !== undefined && props.pageSize !== undefined && props.total !== undefined

// Card mobile bỏ cột thứ tự "no" (không có ý nghĩa khi mỗi row là 1 thẻ).
const cardColumns = computed(() => props.columns.filter((c) => c.key !== 'no'))
</script>

<template>
  <!-- Desktop (≥lg): bảng y hệt hiện tại — KHÔNG đổi cấu trúc/class bên trong. -->
  <div class="hidden overflow-hidden rounded-lg border border-line bg-card lg:block">
    <table class="w-full border-collapse text-[13px]">
      <thead>
        <tr class="border-b-2 border-line bg-[#f0f1ec]">
          <th
            v-for="col in columns"
            :key="col.key"
            class="px-3 py-2.5 text-[12px] font-semibold text-ink-soft"
            :class="alignClass(col.align)"
          >
            {{ col.label }}
          </th>
        </tr>
      </thead>
      <tbody>
        <tr v-if="loading">
          <td :colspan="columns.length" class="px-3 py-8 text-center text-muted">Đang tải…</td>
        </tr>
        <tr v-else-if="rows.length === 0">
          <td :colspan="columns.length" class="px-3 py-8 text-center text-muted">Không có dữ liệu.</td>
        </tr>
        <template v-else>
          <tr
            v-for="(row, rowIndex) in rows"
            :key="rowIndex"
            class="border-b border-line-soft last:border-0 hover:bg-[#f9f9f7]"
            @click="emit('row-click', row)"
          >
            <td
              v-for="col in columns"
              :key="col.key"
              class="px-3 py-2.5 text-ink"
              :class="[alignClass(col.align), col.mono ? 'font-mono' : '']"
            >
              <slot :name="`cell-${col.key}`" :row="row" :row-index="rowIndex" :value="cellValue(row, col.key)">
                {{ cellValue(row, col.key) }}
              </slot>
            </td>
          </tr>
        </template>
      </tbody>
    </table>

    <div v-if="showPagination()" class="border-t border-line-soft px-3 py-2.5">
      <TablePagination
        :page="page!"
        :page-size="pageSize!"
        :total="total!"
        @update:page="(p: number) => emit('update:page', p)"
      />
    </div>
  </div>

  <!-- Mobile (<lg): mỗi row = 1 thẻ nhãn–giá trị, tái dùng slot cell-*. -->
  <div class="flex flex-col gap-2 lg:hidden">
    <div v-if="loading" class="rounded-lg border border-line bg-card px-3 py-8 text-center text-muted">
      Đang tải…
    </div>
    <div v-else-if="rows.length === 0" class="rounded-lg border border-line bg-card px-3 py-8 text-center text-muted">
      Không có dữ liệu.
    </div>
    <template v-else>
      <div
        v-for="(row, rowIndex) in rows"
        :key="rowIndex"
        data-testid="row-card"
        class="rounded-lg border border-line bg-card p-3 transition-colors hover:bg-[#f9f9f7]"
        @click="emit('row-click', row)"
      >
        <div
          v-for="col in cardColumns"
          :key="col.key"
          class="flex items-start justify-between gap-3 border-b border-line-soft py-1.5 last:border-0"
        >
          <span class="flex-none text-[12px] text-ink-soft">{{ col.label }}</span>
          <span class="text-right text-[13px] text-ink" :class="col.mono ? 'font-mono' : ''">
            <slot :name="`cell-${col.key}`" :row="row" :row-index="rowIndex" :value="cellValue(row, col.key)">
              {{ cellValue(row, col.key) }}
            </slot>
          </span>
        </div>
      </div>
    </template>

    <div v-if="showPagination()" class="rounded-lg border border-line bg-card px-3 py-2.5">
      <TablePagination
        :page="page!"
        :page-size="pageSize!"
        :total="total!"
        @update:page="(p: number) => emit('update:page', p)"
      />
    </div>
  </div>
</template>
