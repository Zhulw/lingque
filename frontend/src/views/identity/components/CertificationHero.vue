<template>
  <section class="certification-hero">
    <div class="certification-hero__content">
      <span class="certification-hero__eyebrow">LINGQUE VERIFIED IDENTITY</span>
      <div class="certification-hero__title-row">
        <h1>企业实名认证</h1>
        <span :class="['status-badge', `status-badge--${status.toLowerCase()}`]">
          <i></i>
          {{ statusText }}
        </span>
      </div>
      <p>认证企业经营主体，建立工作台内唯一、可信的身份基础。</p>
    </div>

    <button
      v-if="showAction"
      class="certification-hero__action"
      type="button"
      @click="$emit('action')"
    >
      <svg viewBox="0 0 24 24" aria-hidden="true">
        <path d="M12 3 5 6v5c0 4.7 2.9 8 7 9.5 4.1-1.5 7-4.8 7-9.5V6l-7-3Z" />
        <path d="m9 12 2 2 4-5" />
      </svg>
      {{ actionText }}
    </button>

    <div class="certification-hero__visual" aria-hidden="true">
      <span class="visual-ring visual-ring--outer"></span>
      <span class="visual-ring visual-ring--inner"></span>
      <span class="visual-shield">
        <svg viewBox="0 0 24 24">
          <path d="M12 3 5 6v5c0 4.7 2.9 8 7 9.5 4.1-1.5 7-4.8 7-9.5V6l-7-3Z" />
          <path d="m9 12 2 2 4-5" />
        </svg>
      </span>
    </div>
  </section>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import type { EnterpriseCertificationStatus } from '@/api/certification'

const props = defineProps<{
  status: EnterpriseCertificationStatus
  canSubmit: boolean
}>()

defineEmits<{
  (event: 'action'): void
}>()

const statusText = computed(() => ({
  UNVERIFIED: '未认证',
  PENDING: '审核中',
  APPROVED: '已认证',
  REJECTED: '需重新提交'
}[props.status]))

const showAction = computed(() => (
  props.canSubmit && (props.status === 'UNVERIFIED' || props.status === 'REJECTED')
))

const actionText = computed(() => (
  props.status === 'REJECTED' ? '修改认证资料' : '开始认证'
))
</script>

<style scoped>
.certification-hero {
  position: relative;
  min-height: 154px;
  display: flex;
  align-items: center;
  gap: 28px;
  padding: 24px 28px;
  overflow: hidden;
  border: 1px solid #dfe4ff;
  border-radius: var(--lq-radius-xl);
  background:
    radial-gradient(circle at 80% 25%, rgba(124, 92, 255, 0.13), transparent 22%),
    linear-gradient(118deg, #fff 0%, #f7f8ff 58%, #f1efff 100%);
  box-shadow: var(--lq-shadow-xs);
}

.certification-hero__content,
.certification-hero__action {
  position: relative;
  z-index: 2;
}

.certification-hero__eyebrow {
  color: var(--lq-color-primary);
  font-size: 11px;
  font-weight: 760;
  letter-spacing: 0.16em;
}

.certification-hero__title-row {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 12px;
  margin: 7px 0 8px;
}

.certification-hero h1 {
  margin: 0;
  color: var(--lq-color-text);
  font-size: clamp(27px, 2.25vw, 34px);
  line-height: 1.15;
  letter-spacing: -0.035em;
}

.certification-hero p {
  margin: 0;
  color: var(--lq-color-text-secondary);
  font-size: 13px;
  font-weight: 560;
}

.status-badge {
  min-height: 26px;
  display: inline-flex;
  align-items: center;
  gap: 7px;
  padding: 0 10px;
  border: 1px solid transparent;
  border-radius: 999px;
  font-size: 12px;
  font-weight: 700;
}

.status-badge i {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: currentColor;
  box-shadow: 0 0 0 4px color-mix(in srgb, currentColor 12%, transparent);
}

.status-badge--unverified {
  border-color: #dce2ec;
  background: #f6f8fb;
  color: #758096;
}

.status-badge--pending {
  border-color: #f0d9a6;
  background: var(--lq-color-warning-soft);
  color: var(--lq-color-warning);
}

.status-badge--approved {
  border-color: #bde7d8;
  background: var(--lq-color-success-soft);
  color: var(--lq-color-success);
}

.status-badge--rejected {
  border-color: #f0c5ca;
  background: var(--lq-color-danger-soft);
  color: var(--lq-color-danger);
}

.certification-hero__action {
  min-height: 42px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  margin-left: auto;
  padding: 0 17px;
  border: 1px solid var(--lq-color-primary);
  border-radius: var(--lq-radius-md);
  background: var(--lq-color-primary);
  color: #fff;
  box-shadow: 0 8px 18px rgba(79, 91, 255, 0.2);
  font-size: 13px;
  font-weight: 700;
  cursor: pointer;
  transition: transform var(--lq-transition-fast), box-shadow var(--lq-transition-fast);
}

.certification-hero__action:hover {
  transform: translateY(-1px);
  box-shadow: 0 10px 22px rgba(79, 91, 255, 0.25);
}

.certification-hero__action svg {
  width: 17px;
  height: 17px;
  fill: none;
  stroke: currentColor;
  stroke-width: 1.8;
  stroke-linecap: round;
  stroke-linejoin: round;
}

.certification-hero__visual {
  position: absolute;
  z-index: 1;
  top: 50%;
  right: 230px;
  width: 170px;
  height: 170px;
  transform: translateY(-50%);
  opacity: 0.78;
}

.visual-ring,
.visual-shield {
  position: absolute;
  display: block;
}

.visual-ring {
  border: 1px solid rgba(79, 91, 255, 0.14);
  border-radius: 50%;
}

.visual-ring--outer { inset: 20px; }
.visual-ring--inner {
  inset: 44px;
  border-color: rgba(22, 184, 212, 0.18);
}

.visual-shield {
  inset: 59px;
  display: grid;
  place-items: center;
  border-radius: 14px;
  background: linear-gradient(135deg, var(--lq-color-primary), var(--lq-color-gold));
  box-shadow: 0 12px 30px rgba(190, 18, 60, 0.28);
}

.visual-shield svg {
  width: 29px;
  height: 29px;
  fill: none;
  stroke: #fff;
  stroke-width: 1.7;
  stroke-linecap: round;
  stroke-linejoin: round;
}

@media (max-width: 1000px) {
  .certification-hero__visual { display: none; }
}

@media (max-width: 700px) {
  .certification-hero {
    align-items: flex-start;
    flex-direction: column;
    padding: 22px;
  }

  .certification-hero__action {
    width: 100%;
    margin-left: 0;
  }
}
</style>
