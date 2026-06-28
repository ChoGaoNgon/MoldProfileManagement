<script setup lang="ts">
import { ref, computed } from 'vue'
import { createLogger } from '@/shared/utils/logger'
import { useMoldProducts } from '../model/useMoldProducts'
import { useAuthSession } from '@/features/auth/composables/useAuthSession'

const log = createLogger('product-chips')

const props = defineProps<{
  /** moldId của khuôn cần quản lý SP. */
  moldId: number
}>()

const { products, isLoading, isError, add, remove, isMutating, isAdding, addError } =
  useMoldProducts(() => props.moldId)

const { hasPermission } = useAuthSession()
const canEdit = computed(() => hasPermission('mold.edit'))

const inputCode = ref('')

async function handleAdd(): Promise<void> {
  const code = inputCode.value.trim()
  if (!code) return
  try {
    await add(code)
    // Clear input chỉ sau khi thêm thành công — giữ lại nếu lỗi để user không mất nội dung đã nhập.
    inputCode.value = ''
    log.info('addProduct:ok', { moldId: props.moldId, code })
  } catch {
    // addError hiển thị lỗi trong template; input được giữ nguyên.
  }
}
</script>

<template>
  <div class="flex flex-col gap-3">
    <!-- Loading state -->
    <p v-if="isLoading" class="text-sm text-muted">Đang tải...</p>

    <!-- Fetch error -->
    <UAlert
      v-else-if="isError"
      color="error"
      variant="subtle"
      icon="i-lucide-triangle-alert"
      title="Không tải được danh sách sản phẩm"
    />

    <!-- Chips list -->
    <div v-else class="flex min-h-8 flex-wrap gap-2">
      <span v-if="!products.length" class="text-sm text-muted">Chưa có sản phẩm</span>
      <UBadge
        v-for="code in products"
        :key="code"
        color="neutral"
        variant="subtle"
        class="flex items-center gap-1"
      >
        <span>{{ code }}</span>
        <button
          v-if="canEdit"
          type="button"
          :aria-label="`Xóa sản phẩm ${code}`"
          :disabled="isMutating"
          class="ml-1 inline-flex items-center rounded text-muted transition-colors hover:text-red-500 disabled:cursor-not-allowed focus:outline-none"
          @click="remove(code)"
        >
          <span class="i-lucide-x h-3 w-3" aria-hidden="true" />
        </button>
      </UBadge>
    </div>

    <!-- Mutation error (thêm thất bại) -->
    <UAlert
      v-if="addError"
      color="error"
      variant="subtle"
      icon="i-lucide-triangle-alert"
      title="Thêm sản phẩm thất bại"
      :description="String((addError as Error)?.message ?? '')"
    />

    <!-- Input thêm SP (chỉ hiển thị khi có quyền mold.edit) -->
    <form v-if="canEdit" class="flex gap-2" @submit.prevent="handleAdd">
      <UInput
        v-model="inputCode"
        placeholder="Mã sản phẩm"
        :disabled="isMutating"
        aria-label="Nhập mã sản phẩm"
        class="flex-1"
      />
      <UButton
        type="submit"
        :disabled="!inputCode.trim() || isMutating"
        :loading="isAdding"
      >
        ＋ Thêm SP
      </UButton>
    </form>
  </div>
</template>
