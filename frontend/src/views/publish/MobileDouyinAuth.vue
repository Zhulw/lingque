<template>
  <div class="mobile-auth-container">
    <!-- 顶部状态与品牌栏 -->
    <header class="mobile-header">
      <div class="brand-line">
        <span class="dy-icon">🎵</span>
        <span class="brand-divider">×</span>
        <span class="lq-icon">🪶</span>
        <span class="brand-title">灵雀GEO × 抖音创作者托管</span>
      </div>
      <div class="header-desc">创作者图文内容自动代发授权中心</div>
    </header>

    <main class="mobile-card">
      <!-- 1. 会话失效状态 -->
      <div v-if="sessionState === 'EXPIRED' || !sessionId" class="state-view expired-view">
        <div class="state-icon warning">🔐</div>
        <h2>请使用本机发布助手</h2>
        <p>网页端不会模拟抖音授权，也不会收集账号密码。请回到电脑端生成配对码，在本机发布助手中打开官方创作者中心完成登录。</p>
      </div>

      <!-- 2. 授权成功状态 -->
      <div v-else-if="sessionState === 'SUCCESS'" class="state-view success-view">
        <div class="state-icon success">✅</div>
        <h2>发布助手已连接</h2>
        <div class="account-summary-pill">
          <span class="dy-badge">🎵 抖音个人号</span>
          <strong>{{ submittedName }}</strong>
        </div>
        <p class="success-tips">
          电脑端屏幕已检测到助手连接。<br />
          请在官方创作者中心完成登录，并在每次发布前检查和确认内容。
        </p>
        <button type="button" class="action-btn secondary" @click="closeMobileWindow">
          完成并关闭页面
        </button>
      </div>

      <!-- 3. 正在确认中 -->
      <div v-else-if="submitting" class="state-view loading-view">
        <div class="spinner-large"></div>
        <h2>正在检查发布助手连接...</h2>
        <p>平台会话只保留在你的本机，请勿向任何人提供密码或 Cookie。</p>
      </div>

      <!-- 4. 正常待授权表单 -->
      <div v-else class="auth-form-view">
        <div class="app-profile">
          <div class="avatar-group">
            <div class="avatar-dy">🎵</div>
            <div class="avatar-arrow">➔</div>
            <div class="avatar-lq">🪶</div>
          </div>
          <h3>连接「灵雀GEO·发布助手」</h3>
          <span class="verified-tag">✓ 官方创作者中心 + 本机协同</span>
        </div>

        <div class="permission-card">
          <div class="perm-title">本页面不执行平台授权：</div>
          <ul class="perm-list">
            <li>
              <span class="perm-check">✓</span>
              <div>
                <strong>不会读取平台密码或 Cookie</strong>
                <span>登录和会话均由你在本机浏览器控制</span>
              </div>
            </li>
            <li>
              <span class="perm-check">✓</span>
              <div>
                <strong>发布前由你检查并确认</strong>
                <span>助手只负责打开官方页面和填充已生成的发布包</span>
              </div>
            </li>
            <li>
              <span class="perm-check">✓</span>
              <div>
                <strong>任务状态可追踪</strong>
                <span>发布完成后可在电脑端回填公开作品链接</span>
              </div>
            </li>
          </ul>
        </div>

        <div class="input-section">
          <label for="creator-nickname">创作者账号备注名 / 抖音昵称</label>
          <input
            id="creator-nickname"
            v-model.trim="accountName"
            type="text"
            maxlength="24"
            placeholder="例如：我的抖音个人号、灵雀数智创客"
          />
          <span class="input-hint">仅用于电脑端区分发布平台账号，不影响抖音官方昵称</span>
        </div>

        <div class="action-group">
          <button
            type="button"
            class="action-btn primary"
            :disabled="submitting || !accountName"
            @click="handleConfirmMobileAuth"
          >
            返回电脑端生成配对码
          </button>
        </div>

        <div class="privacy-note">
          <span>🔒 仅使用官方创作者中心；灵雀服务器不保存个人号登录凭据。</span>
        </div>
      </div>
    </main>
  </div>
</template>

<script setup lang="ts">
import { ref } from 'vue'

const sessionId = ref('')
const accountName = ref('我的抖音个人号')
const submittedName = ref('')
const sessionState = ref<'WAITING' | 'EXPIRED' | 'SUCCESS'>('WAITING')
const submitting = ref(false)

function handleConfirmMobileAuth() { goBack() }
function goBack() { window.location.href = '/workspace/publish/platforms' }

function closeMobileWindow() {
  if (typeof window !== 'undefined') {
    window.close()
  }
}

sessionState.value = 'EXPIRED'
</script>

<style scoped>
.mobile-auth-container {
  min-height: 100vh;
  background: #0B0F19;
  color: #F8FAFC;
  font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, Helvetica, Arial, sans-serif;
  display: flex;
  flex-direction: column;
  align-items: center;
  padding: 24px 16px 40px;
  box-sizing: border-box;
}

.mobile-header {
  text-align: center;
  margin-bottom: 24px;
}

.brand-line {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  font-size: 15px;
  font-weight: 700;
  letter-spacing: -0.2px;
  color: #F1F5F9;
}

.dy-icon {
  color: #FE2C55;
  font-size: 18px;
}

.brand-divider {
  color: #475569;
}

.lq-icon {
  font-size: 18px;
}

.header-desc {
  font-size: 12px;
  color: #94A3B8;
  margin-top: 4px;
}

.mobile-card {
  width: 100%;
  max-width: 440px;
  background: #151D2E;
  border: 1px solid #23314B;
  border-radius: 20px;
  padding: 24px 20px;
  box-shadow: 0 20px 40px rgba(0, 0, 0, 0.45);
}

.app-profile {
  display: flex;
  flex-direction: column;
  align-items: center;
  text-align: center;
  margin-bottom: 20px;
}

.avatar-group {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 12px;
}

.avatar-dy, .avatar-lq {
  width: 52px;
  height: 52px;
  border-radius: 16px;
  display: grid;
  place-items: center;
  font-size: 24px;
}

.avatar-dy {
  background: #1E293B;
  border: 1px solid #334155;
}

.avatar-lq {
  background: linear-gradient(135deg, #0F766E 0%, #0D9488 100%);
  border: 1px solid #14B8A6;
}

.avatar-arrow {
  color: #64748B;
  font-size: 16px;
  font-weight: 700;
}

.app-profile h3 {
  font-size: 17px;
  font-weight: 700;
  color: #FFFFFF;
  margin: 0 0 6px;
}

.verified-tag {
  display: inline-block;
  font-size: 11px;
  color: #2DD4BF;
  background: rgba(45, 212, 191, 0.12);
  border: 1px solid rgba(45, 212, 191, 0.3);
  border-radius: 20px;
  padding: 2px 10px;
  font-weight: 600;
}

.permission-card {
  background: #0B111D;
  border: 1px solid #1E293B;
  border-radius: 14px;
  padding: 16px;
  margin-bottom: 20px;
}

.perm-title {
  font-size: 12px;
  font-weight: 600;
  color: #94A3B8;
  margin-bottom: 12px;
}

.perm-list {
  margin: 0;
  padding: 0;
  list-style: none;
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.perm-list li {
  display: flex;
  align-items: flex-start;
  gap: 10px;
}

.perm-check {
  color: #10B981;
  font-weight: 900;
  font-size: 14px;
  margin-top: 1px;
}

.perm-list strong {
  display: block;
  font-size: 13px;
  font-weight: 600;
  color: #E2E8F0;
}

.perm-list span {
  display: block;
  font-size: 11.5px;
  color: #64748B;
  margin-top: 2px;
  line-height: 1.4;
}

.input-section {
  margin-bottom: 20px;
}

.input-section label {
  display: block;
  font-size: 12.5px;
  font-weight: 600;
  color: #CBD5E1;
  margin-bottom: 8px;
}

.input-section input {
  width: 100%;
  box-sizing: border-box;
  background: #0B111D;
  border: 1px solid #334155;
  border-radius: 12px;
  padding: 12px 14px;
  font-size: 14px;
  color: #FFFFFF;
  outline: none;
  transition: border-color 0.2s;
}

.input-section input:focus {
  border-color: #FE2C55;
}

.input-hint {
  display: block;
  font-size: 11px;
  color: #64748B;
  margin-top: 6px;
}

.action-btn {
  width: 100%;
  padding: 14px;
  border-radius: 12px;
  font-size: 15px;
  font-weight: 700;
  cursor: pointer;
  border: none;
  display: flex;
  align-items: center;
  justify-content: center;
  transition: all 0.2s;
}

.action-btn.primary {
  background: linear-gradient(135deg, #FE2C55 0%, #E11D48 100%);
  color: #FFFFFF;
  box-shadow: 0 4px 16px rgba(254, 44, 85, 0.4);
}

.action-btn.primary:active {
  transform: scale(0.98);
}

.action-btn.primary:disabled {
  opacity: 0.5;
  cursor: not-allowed;
}

.action-btn.secondary {
  background: #1E293B;
  color: #E2E8F0;
  border: 1px solid #334155;
  margin-top: 20px;
}

.privacy-note {
  margin-top: 14px;
  text-align: center;
  font-size: 11px;
  color: #64748B;
  line-height: 1.4;
}

.state-view {
  text-align: center;
  padding: 24px 8px;
}

.state-icon {
  font-size: 52px;
  margin-bottom: 16px;
}

.state-view h2 {
  font-size: 18px;
  font-weight: 700;
  color: #FFFFFF;
  margin: 0 0 10px;
}

.state-view p {
  font-size: 13px;
  color: #94A3B8;
  line-height: 1.6;
  margin: 0;
}

.account-summary-pill {
  display: inline-flex;
  align-items: center;
  gap: 10px;
  background: rgba(254, 44, 85, 0.12);
  border: 1px solid rgba(254, 44, 85, 0.3);
  padding: 8px 16px;
  border-radius: 20px;
  margin: 16px 0 20px;
}

.dy-badge {
  font-size: 12px;
  color: #FE2C55;
  font-weight: 700;
}

.account-summary-pill strong {
  font-size: 14px;
  color: #FFFFFF;
}

.spinner-large {
  width: 44px;
  height: 44px;
  border: 3px solid rgba(254, 44, 85, 0.2);
  border-top-color: #FE2C55;
  border-radius: 50%;
  animation: spin 0.8s linear infinite;
  margin: 0 auto 20px;
}

@keyframes spin {
  to { transform: rotate(360deg); }
}
</style>
