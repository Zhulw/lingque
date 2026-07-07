<template>
  <nav class="landing-nav">
    <RouterLink class="brand" to="/">
      <img src="/lingque-official-logo-v4.png" alt="灵雀 GEO" />
      <span>灵雀 GEO</span>
    </RouterLink>

    <div class="nav-links">
      <a href="#product">产品能力</a>
      <a href="#workflow">增长闭环</a>
      <a href="#trust">企业级能力</a>
    </div>

    <RouterLink class="nav-cta" to="/login">
      登录工作台
      <span>→</span>
    </RouterLink>
  </nav>
</template>

<style scoped>
.landing-nav {
  position: relative;
  z-index: 20;
  width: min(1180px, calc(100% - 48px));
  height: 86px;
  margin: 0 auto;
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.brand {
  display: inline-flex;
  align-items: center;
  gap: 12px;
  color: #fff;
  text-decoration: none;
  font-size: 17px;
  font-weight: 900;
}

.brand img {
  width: 48px;
  height: 48px;
  object-fit: contain;
  border-radius: 14px;
  background: #fff;
}

.nav-links {
  display: flex;
  align-items: center;
  gap: 42px;
}

.nav-links a {
  color: rgba(236, 253, 245, 0.76);
  text-decoration: none;
  font-size: 14px;
  font-weight: 800;
}

.nav-links a:hover {
  color: #fff;
}

.nav-cta {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: 9px;
  border-radius: 14px;
  text-decoration: none;
  font-weight: 900;
  transition: all 0.18s ease;
  padding: 12px 20px;
  background: rgba(255, 255, 255, 0.11);
  color: #fff;
  border: 1px solid rgba(255, 255, 255, 0.18);
  backdrop-filter: blur(10px);
}

.nav-cta:hover {
  background: rgba(255, 255, 255, 0.18);
  transform: translateY(-1px);
}

@media (max-width: 1000px) {
  .brand {
    color: #073b36;
  }

  .nav-links {
    display: none;
  }

  .nav-cta {
    background: #073b36;
    color: #fff;
  }
}
</style>
