<script setup lang="ts">
// Hiển thị khi portal-SSO không cấp được session (không có cookie / không có quyền
// MOLD_PROFILE). KHÔNG có màn hình login — người dùng đăng nhập qua portal rồi quay lại.
</script>

<template>
  <section class="rounded-xl border border-line bg-white p-10 text-center">
    <h2 class="text-lg font-bold text-ink">Không có quyền truy cập</h2>
    <p class="mt-2 text-sm text-muted">
      Phiên đăng nhập không hợp lệ hoặc tài khoản chưa được cấp quyền vào hệ thống Quản lý Hồ sơ Khuôn.
      Vui lòng đăng nhập qua cổng nội bộ (portal) rồi thử lại.
    </p>
  </section>
</template>
