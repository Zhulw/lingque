<template>
  <footer class="site-footer">
    <div class="footer-brand">
      <img src="/lingque-official-logo-v4.png" alt="灵雀 GEO" />
      <span>杭州灵雀数字智能科技有限公司</span>
    </div>
    <span>© 2026 Lingque Data Technology</span>
  </footer>
</template>

<style scoped>
.site-footer {
  width: min(1180px, calc(100% - 48px));
  height: 104px;
  margin: 0 auto;
  display: flex;
  align-items: center;
  justify-content: space-between;
  color: #7d908c;
  border-top: 1px solid rgba(6, 59, 54, 0.08);
}

.footer-brand {
  display: flex;
  align-items: center;
  gap: 12px;
  color: #073b36;
  font-weight: 900;
}

.footer-brand img {
  width: 48px;
  height: 48px;
  object-fit: contain;
}
</style>
