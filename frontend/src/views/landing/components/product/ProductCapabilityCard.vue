<template>
  <article class="capability-card" :class="`capability-card--${capability.tone}`">
    <div class="card-inner">
      <div class="card-face card-front">
        <div class="card-topline">
          <span class="card-index">{{ capability.id }}</span>
          <span class="card-icon">{{ capability.icon }}</span>
        </div>

        <h3>{{ capability.title }}</h3>
        <p>{{ capability.description }}</p>

        <div class="tag-list">
          <span v-for="tag in capability.tags" :key="tag">{{ tag }}</span>
        </div>
      </div>

      <div class="card-face card-back" aria-hidden="true">
        <template v-if="capability.back.visualType === 'knowledge'">
          <div class="knowledge-back">
            <span class="knowledge-eyebrow">KNOWLEDGE MAP</span>

            <div class="knowledge-visual">
              <span class="knowledge-line knowledge-line--vertical" />
              <span class="knowledge-line knowledge-line--horizontal" />

              <span class="knowledge-node knowledge-node--center">品牌知识库</span>
              <span class="knowledge-node knowledge-node--top">企业介绍</span>
              <span class="knowledge-node knowledge-node--right">FAQ</span>
              <span class="knowledge-node knowledge-node--bottom">案例资质</span>
              <span class="knowledge-node knowledge-node--left">产品服务</span>
            </div>

            <p class="knowledge-caption">统一品牌事实底座</p>
          </div>
        </template>

        <template v-else-if="capability.back.visualType === 'diagnosis'">
          <div class="diagnosis-back">
            <span class="diagnosis-eyebrow">VISIBILITY DIAGNOSIS</span>

            <div class="diagnosis-visual">
              <div class="diagnosis-ring">
                <span>68%</span>
                <small>Mention</small>
              </div>

              <div class="diagnosis-bars">
                <div class="diagnosis-bar-row">
                  <span>推荐倾向</span>
                  <i style="--bar-width: 76%" />
                </div>

                <div class="diagnosis-bar-row">
                  <span>竞品压制</span>
                  <i style="--bar-width: 48%" />
                </div>

                <div class="diagnosis-gap-row">
                  <span>内容缺口</span>
                  <b />
                  <b />
                  <b />
                  <b class="is-muted" />
                  <b class="is-muted" />
                </div>
              </div>
            </div>

            <p class="diagnosis-caption">定位 AI 回答中的品牌机会</p>
          </div>
        </template>
        <template v-else-if="capability.back.visualType === 'content'">
          <div class="content-back">
            <span class="content-eyebrow">CONTENT STRUCTURE</span>

            <div class="content-visual">
              <div class="content-flow">
                <span class="content-block content-block--question">
                  <i>Q</i>
                  用户问题
                </span>

                <span class="content-arrow">→</span>

                <span class="content-block content-block--faq">
                  <i>FAQ</i>
                  问答结构
                </span>

                <span class="content-arrow">→</span>

                <span class="content-block content-block--quote">
                  <i>“”</i>
                  可引用段落
                </span>
              </div>

              <div class="content-asset">
                <span />
                <span />
                <span />
                <strong>内容资产</strong>
              </div>
            </div>

            <p class="content-caption">把用户问题转化为可引用内容</p>
          </div>
        </template>

        <template v-else-if="capability.back.visualType === 'feedback'">
          <div class="feedback-back">
            <span class="feedback-eyebrow">PUBLISH IMPACT</span>

            <div class="feedback-visual">
              <div class="feedback-chart">
                <div class="feedback-bars" aria-hidden="true">
                  <span style="--bar-height: 32%">
                    <i>发布前</i>
                  </span>
                  <span style="--bar-height: 46%">
                    <i>第 1 周</i>
                  </span>
                  <span style="--bar-height: 62%">
                    <i>第 2 周</i>
                  </span>
                  <span style="--bar-height: 78%">
                    <i>回测后</i>
                  </span>
                </div>

                <svg
                  class="feedback-line"
                  viewBox="0 0 220 92"
                  preserveAspectRatio="none"
                  aria-hidden="true"
                >
                  <path d="M12 70 C48 66 72 58 102 46 S158 30 208 18" />
                  <circle cx="12" cy="70" r="3" />
                  <circle cx="102" cy="46" r="3" />
                  <circle cx="208" cy="18" r="3" />
                </svg>

                <span class="feedback-badge">+42%</span>
              </div>

              <div class="feedback-meta">
                <span>官网发布</span>
                <span>回测验证</span>
                <span>推荐提升</span>
              </div>
            </div>

            <p class="feedback-caption">内容发布后持续验证 AI 提及变化</p>
          </div>
        </template>

        <template v-else>
          <div class="back-head">
            <span>{{ capability.back.eyebrow }}</span>
            <strong>{{ capability.title }}</strong>
          </div>

          <div
            class="back-visual"
            :class="`back-visual--${capability.back.visualType}`"
          >
            <div class="visual-core">
              <span>{{ capability.icon }}</span>
            </div>

            <div class="visual-track">
              <span
                v-for="keyword in capability.back.keywords"
                :key="keyword"
                class="visual-node"
              >
                {{ keyword }}
              </span>
            </div>
          </div>

          <div class="back-copy">
            <p>{{ capability.back.summary }}</p>

            <div class="keyword-list">
              <span
                v-for="keyword in capability.back.keywords"
                :key="keyword"
              >
                {{ keyword }}
              </span>
            </div>
          </div>
        </template>
      </div>
    </div>
  </article>
</template>

<script setup lang="ts">
import type { ProductCapability } from '../../data/productCapabilities'

defineProps<{
  capability: ProductCapability
}>()
</script>

<style scoped>
.capability-card {
  --card-tone: var(--landing-primary);
  --card-tone-soft: rgba(15, 118, 110, 0.11);

  position: relative;
  z-index: 2;
  min-height: 222px;
  perspective: 1200px;
}

.capability-card--teal {
  --card-tone: var(--landing-primary);
  --card-tone-soft: rgba(15, 118, 110, 0.12);
}

.capability-card--purple {
  --card-tone: var(--landing-purple);
  --card-tone-soft: var(--landing-purple-soft);
}

.capability-card--gold {
  --card-tone: var(--landing-gold);
  --card-tone-soft: var(--landing-gold-soft);
}

.capability-card--green {
  --card-tone: var(--landing-primary-dark);
  --card-tone-soft: rgba(11, 79, 74, 0.1);
}

.card-inner {
  position: relative;
  min-height: inherit;
  transform-style: preserve-3d;
  transition: transform 0.58s cubic-bezier(0.2, 0.8, 0.2, 1);
}

.capability-card:hover .card-inner {
  transform: translateY(-5px) rotateY(180deg);
}

.card-face {
  position: absolute;
  inset: 0;
  min-height: inherit;
  padding: 24px 24px 22px;
  border: 1px solid rgba(16, 32, 29, 0.1);
  border-radius: 24px;
  background:
    linear-gradient(145deg, rgba(255, 255, 255, 0.92), rgba(255, 255, 255, 0.62)),
    radial-gradient(circle at 88% 12%, var(--card-tone-soft), transparent 36%);
  box-shadow: 0 18px 46px rgba(18, 36, 32, 0.07);
  overflow: hidden;
  backface-visibility: hidden;
  transition:
    border-color 0.22s ease,
    box-shadow 0.22s ease;
}

.card-face::before {
  content: '';
  position: absolute;
  inset: 0;
  border-radius: inherit;
  background: linear-gradient(135deg, var(--card-tone-soft), transparent 42%);
  opacity: 0;
  transition: opacity 0.22s ease;
}

.capability-card:hover .card-face {
  border-color: color-mix(in srgb, var(--card-tone) 32%, transparent);
  box-shadow: 0 24px 64px rgba(18, 36, 32, 0.11);
}

.capability-card:hover .card-face::before {
  opacity: 1;
}

.card-front {
  transform: rotateY(0deg);
}

.card-back {
  display: flex;
  flex-direction: column;
  justify-content: space-between;
  transform: rotateY(180deg);
}

.card-topline,
.card-front h3,
.card-front p,
.tag-list,
.back-head,
.back-visual,
.back-copy,
.keyword-list,
.knowledge-back,
.diagnosis-back {
  position: relative;
  z-index: 1;
}

.card-topline {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 18px;
}

.card-index {
  color: color-mix(in srgb, var(--card-tone) 76%, #ffffff);
  font-size: 13px;
  font-weight: 950;
  letter-spacing: 0.12em;
}

.card-icon {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 38px;
  height: 38px;
  border-radius: 14px;
  background: var(--card-tone-soft);
  color: var(--card-tone);
  font-size: 22px;
  font-weight: 950;
}

.card-front h3 {
  margin: 0 0 12px;
  color: var(--landing-text-main);
  font-size: 20px;
  line-height: 1.3;
  letter-spacing: -0.025em;
}

.card-front p {
  margin: 0;
  color: var(--landing-text-muted);
  font-size: 14px;
  line-height: 1.78;
  font-weight: 600;
}

.tag-list {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-top: 20px;
}

.tag-list span {
  display: inline-flex;
  align-items: center;
  min-height: 26px;
  padding: 0 10px;
  border: 1px solid rgba(16, 32, 29, 0.08);
  border-radius: 999px;
  background: rgba(255, 255, 255, 0.72);
  color: color-mix(in srgb, var(--card-tone) 74%, var(--landing-text-main));
  font-size: 12px;
  font-weight: 850;
}

/* 通用背面：暂时给 03 / 04 使用 */
.back-head {
  margin-bottom: 14px;
}

.back-head span {
  display: block;
  margin-bottom: 7px;
  color: color-mix(in srgb, var(--card-tone) 78%, var(--landing-text-main));
  font-size: 10px;
  font-weight: 950;
  letter-spacing: 0.14em;
  text-transform: uppercase;
}

.back-head strong {
  display: block;
  color: var(--landing-text-main);
  font-size: 19px;
  line-height: 1.25;
  letter-spacing: -0.025em;
}

.back-visual {
  position: relative;
  min-height: 104px;
  padding: 14px;
  border: 1px solid rgba(16, 32, 29, 0.08);
  border-radius: 20px;
  background:
    radial-gradient(circle at 50% 50%, var(--card-tone-soft), transparent 58%),
    linear-gradient(145deg, rgba(255, 255, 255, 0.72), rgba(255, 255, 255, 0.44));
  overflow: hidden;
}

.back-visual::before {
  content: '';
  position: absolute;
  left: 18px;
  right: 18px;
  top: 50%;
  height: 1px;
  background: linear-gradient(90deg, transparent, color-mix(in srgb, var(--card-tone) 28%, transparent), transparent);
}

.visual-core {
  position: relative;
  z-index: 1;
  display: flex;
  justify-content: center;
  margin-bottom: 14px;
}

.visual-core span {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 42px;
  height: 42px;
  border: 1px solid color-mix(in srgb, var(--card-tone) 26%, transparent);
  border-radius: 16px;
  background: rgba(255, 255, 255, 0.82);
  color: var(--card-tone);
  font-size: 20px;
  font-weight: 950;
  box-shadow: 0 12px 26px rgba(18, 36, 32, 0.08);
}

.visual-track {
  position: relative;
  z-index: 1;
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 8px;
}

.visual-node {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  min-height: 30px;
  padding: 0 8px;
  border: 1px solid rgba(16, 32, 29, 0.08);
  border-radius: 999px;
  background: rgba(255, 255, 255, 0.72);
  color: color-mix(in srgb, var(--card-tone) 74%, var(--landing-text-main));
  font-size: 11px;
  font-weight: 900;
  white-space: nowrap;
}

.back-copy {
  margin-top: 14px;
}

.back-copy p {
  margin: 0;
  color: var(--landing-text-muted);
  font-size: 12px;
  line-height: 1.65;
  font-weight: 700;
}

.keyword-list {
  display: flex;
  flex-wrap: wrap;
  gap: 7px;
  margin-top: 12px;
}

.keyword-list span {
  display: inline-flex;
  align-items: center;
  min-height: 24px;
  padding: 0 9px;
  border-radius: 999px;
  background: var(--card-tone-soft);
  color: color-mix(in srgb, var(--card-tone) 78%, var(--landing-text-main));
  font-size: 11px;
  font-weight: 900;
}

/* 01 品牌知识建档：知识图谱背面 */
.knowledge-back {
  display: flex;
  flex-direction: column;
  justify-content: space-between;
  height: 100%;
  min-height: inherit;
}

.knowledge-eyebrow {
  display: block;
  color: color-mix(in srgb, var(--card-tone) 78%, var(--landing-text-main));
  font-size: 10px;
  font-weight: 950;
  letter-spacing: 0.16em;
}

.knowledge-visual {
  position: relative;
  height: 132px;
  margin: 8px 0;
  border: 1px solid rgba(16, 32, 29, 0.08);
  border-radius: 22px;
  background:
    radial-gradient(circle at 50% 50%, var(--card-tone-soft), transparent 58%),
    linear-gradient(145deg, rgba(255, 255, 255, 0.78), rgba(255, 255, 255, 0.42));
  overflow: hidden;
}

.knowledge-visual::before {
  content: '';
  position: absolute;
  inset: 12px;
  border-radius: 18px;
  background:
    linear-gradient(rgba(15, 118, 110, 0.04) 1px, transparent 1px),
    linear-gradient(90deg, rgba(15, 118, 110, 0.04) 1px, transparent 1px);
  background-size: 18px 18px;
}

.knowledge-line {
  position: absolute;
  z-index: 1;
  display: block;
  background: color-mix(in srgb, var(--card-tone) 26%, transparent);
}

.knowledge-line--vertical {
  left: 50%;
  top: 30px;
  bottom: 30px;
  width: 1px;
  transform: translateX(-50%);
}

.knowledge-line--horizontal {
  left: 44px;
  right: 44px;
  top: 50%;
  height: 1px;
  transform: translateY(-50%);
}

.knowledge-node {
  position: absolute;
  z-index: 2;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  min-height: 28px;
  padding: 0 12px;
  border: 1px solid rgba(16, 32, 29, 0.08);
  border-radius: 999px;
  background: rgba(255, 255, 255, 0.84);
  color: color-mix(in srgb, var(--card-tone) 74%, var(--landing-text-main));
  font-size: 11px;
  font-weight: 900;
  white-space: nowrap;
  box-shadow: 0 10px 22px rgba(18, 36, 32, 0.06);
}

.knowledge-node--center {
  left: 50%;
  top: 50%;
  min-height: 36px;
  padding: 0 16px;
  border-color: color-mix(in srgb, var(--card-tone) 28%, transparent);
  background: rgba(255, 255, 255, 0.92);
  color: var(--card-tone);
  font-size: 12px;
  transform: translate(-50%, -50%);
}

.knowledge-node--top {
  left: 50%;
  top: 12px;
  transform: translateX(-50%);
}

.knowledge-node--right {
  right: 14px;
  top: 50%;
  transform: translateY(-50%);
}

.knowledge-node--bottom {
  left: 50%;
  bottom: 12px;
  transform: translateX(-50%);
}

.knowledge-node--left {
  left: 14px;
  top: 50%;
  transform: translateY(-50%);
}

.knowledge-caption {
  margin: 0;
  color: var(--landing-text-muted);
  font-size: 12px;
  line-height: 1.4;
  font-weight: 850;
  text-align: center;
}

/* 02 AI 可见度诊断：微型图表背面 */
.diagnosis-back {
  display: flex;
  flex-direction: column;
  justify-content: space-between;
  height: 100%;
  min-height: inherit;
}

.diagnosis-eyebrow {
  display: block;
  color: color-mix(in srgb, var(--card-tone) 78%, var(--landing-text-main));
  font-size: 10px;
  font-weight: 950;
  letter-spacing: 0.16em;
}

.diagnosis-visual {
  position: relative;
  display: grid;
  grid-template-columns: 94px 1fr;
  gap: 14px;
  align-items: center;
  height: 132px;
  margin: 8px 0;
  padding: 14px;
  border: 1px solid rgba(16, 32, 29, 0.08);
  border-radius: 22px;
  background:
    radial-gradient(circle at 50% 50%, var(--card-tone-soft), transparent 58%),
    linear-gradient(145deg, rgba(255, 255, 255, 0.78), rgba(255, 255, 255, 0.42));
  overflow: hidden;
}

.diagnosis-visual::before {
  content: '';
  position: absolute;
  inset: 12px;
  border-radius: 18px;
  background:
    linear-gradient(rgba(99, 102, 241, 0.045) 1px, transparent 1px),
    linear-gradient(90deg, rgba(99, 102, 241, 0.045) 1px, transparent 1px);
  background-size: 18px 18px;
}

.diagnosis-ring {
  position: relative;
  z-index: 1;
  display: inline-flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  width: 82px;
  height: 82px;
  border-radius: 999px;
  background:
    radial-gradient(circle at center, rgba(255, 255, 255, 0.92) 0 54%, transparent 55%),
    conic-gradient(var(--card-tone) 0 245deg, rgba(99, 102, 241, 0.13) 245deg 360deg);
  box-shadow: 0 14px 28px rgba(18, 36, 32, 0.08);
}

.diagnosis-ring span {
  color: var(--card-tone);
  font-size: 20px;
  line-height: 1;
  font-weight: 950;
}

.diagnosis-ring small {
  margin-top: 5px;
  color: var(--landing-text-muted);
  font-size: 10px;
  font-weight: 850;
}

.diagnosis-bars {
  position: relative;
  z-index: 1;
  display: grid;
  gap: 10px;
}

.diagnosis-bar-row {
  display: grid;
  grid-template-columns: 56px 1fr;
  gap: 8px;
  align-items: center;
}

.diagnosis-bar-row span,
.diagnosis-gap-row span {
  color: var(--landing-text-muted);
  font-size: 10px;
  font-weight: 900;
  white-space: nowrap;
}

.diagnosis-bar-row i {
  position: relative;
  display: block;
  height: 8px;
  border-radius: 999px;
  background: rgba(99, 102, 241, 0.11);
  overflow: hidden;
}

.diagnosis-bar-row i::before {
  content: '';
  position: absolute;
  inset: 0 auto 0 0;
  width: var(--bar-width);
  border-radius: inherit;
  background: linear-gradient(90deg, var(--card-tone), rgba(99, 102, 241, 0.42));
}

.diagnosis-gap-row {
  display: flex;
  align-items: center;
  gap: 6px;
}

.diagnosis-gap-row b {
  display: block;
  width: 9px;
  height: 9px;
  border-radius: 999px;
  background: var(--card-tone);
  opacity: 0.78;
}

.diagnosis-gap-row b.is-muted {
  background: rgba(99, 102, 241, 0.16);
  opacity: 1;
}

.diagnosis-caption {
  margin: 0;
  color: var(--landing-text-muted);
  font-size: 12px;
  line-height: 1.4;
  font-weight: 850;
  text-align: center;
}

/* 03 可信内容生产：内容结构块背面 */
.content-back {
  position: relative;
  z-index: 1;
  display: flex;
  flex-direction: column;
  justify-content: space-between;
  height: 100%;
  min-height: inherit;
}

.content-eyebrow {
  display: block;
  color: color-mix(in srgb, var(--card-tone) 78%, var(--landing-text-main));
  font-size: 10px;
  font-weight: 950;
  letter-spacing: 0.16em;
}

.content-visual {
  position: relative;
  height: 132px;
  margin: 8px 0;
  padding: 14px;
  border: 1px solid rgba(16, 32, 29, 0.08);
  border-radius: 22px;
  background:
    radial-gradient(circle at 52% 48%, var(--card-tone-soft), transparent 58%),
    linear-gradient(145deg, rgba(255, 255, 255, 0.78), rgba(255, 255, 255, 0.42));
  overflow: hidden;
}

.content-visual::before {
  content: '';
  position: absolute;
  inset: 12px;
  border-radius: 18px;
  background:
    linear-gradient(rgba(245, 158, 11, 0.045) 1px, transparent 1px),
    linear-gradient(90deg, rgba(245, 158, 11, 0.045) 1px, transparent 1px);
  background-size: 18px 18px;
}

.content-flow {
  position: relative;
  z-index: 1;
  display: grid;
  grid-template-columns: 1fr 18px 1fr 18px 1fr;
  align-items: center;
  gap: 4px;
}

.content-block {
  display: inline-flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  min-height: 48px;
  padding: 7px 6px;
  border: 1px solid rgba(16, 32, 29, 0.08);
  border-radius: 16px;
  background: rgba(255, 255, 255, 0.82);
  color: color-mix(in srgb, var(--card-tone) 74%, var(--landing-text-main));
  font-size: 10px;
  font-weight: 900;
  text-align: center;
  box-shadow: 0 10px 22px rgba(18, 36, 32, 0.06);
}

.content-block i {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  min-width: 24px;
  height: 20px;
  margin-bottom: 4px;
  padding: 0 5px;
  border-radius: 999px;
  background: var(--card-tone-soft);
  color: var(--card-tone);
  font-style: normal;
  font-size: 10px;
  font-weight: 950;
}

.content-arrow {
  color: color-mix(in srgb, var(--card-tone) 70%, var(--landing-text-muted));
  font-size: 13px;
  font-weight: 950;
  text-align: center;
}

.content-asset {
  position: relative;
  z-index: 1;
  margin-top: 12px;
  padding: 10px 12px;
  border: 1px solid color-mix(in srgb, var(--card-tone) 22%, transparent);
  border-radius: 16px;
  background: rgba(255, 255, 255, 0.84);
  box-shadow: 0 12px 24px rgba(18, 36, 32, 0.06);
}

.content-asset span {
  display: block;
  height: 5px;
  margin-bottom: 6px;
  border-radius: 999px;
  background: rgba(245, 158, 11, 0.14);
}

.content-asset span:nth-child(1) {
  width: 86%;
}

.content-asset span:nth-child(2) {
  width: 64%;
}

.content-asset span:nth-child(3) {
  width: 74%;
  margin-bottom: 8px;
}

.content-asset strong {
  display: block;
  color: var(--card-tone);
  font-size: 11px;
  font-weight: 950;
  letter-spacing: 0.03em;
}

.content-caption {
  margin: 0;
  color: var(--landing-text-muted);
  font-size: 12px;
  line-height: 1.4;
  font-weight: 850;
  text-align: center;
}

/* 04 发布与回测闭环：发布后增长趋势背面 */
.feedback-back {
  position: relative;
  z-index: 1;
  display: flex;
  flex-direction: column;
  justify-content: space-between;
  height: 100%;
  min-height: inherit;
}

.feedback-eyebrow {
  display: block;
  color: color-mix(in srgb, var(--card-tone) 78%, var(--landing-text-main));
  font-size: 10px;
  font-weight: 950;
  letter-spacing: 0.16em;
}

.feedback-visual {
  position: relative;
  height: 142px;
  margin: 8px 0;
  padding: 14px;
  border: 1px solid rgba(16, 32, 29, 0.08);
  border-radius: 22px;
  background:
    radial-gradient(circle at 52% 48%, var(--card-tone-soft), transparent 58%),
    linear-gradient(145deg, rgba(255, 255, 255, 0.78), rgba(255, 255, 255, 0.42));
  overflow: hidden;
}

.feedback-visual::before {
  content: '';
  position: absolute;
  inset: 12px;
  border-radius: 18px;
  background:
    linear-gradient(rgba(15, 118, 110, 0.045) 1px, transparent 1px),
    linear-gradient(90deg, rgba(15, 118, 110, 0.045) 1px, transparent 1px);
  background-size: 18px 18px;
}

.feedback-chart {
  position: relative;
  z-index: 1;
  height: 88px;
  border-radius: 18px;
}

.feedback-bars {
  position: absolute;
  inset: 8px 12px 18px;
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  align-items: end;
  gap: 10px;
}

.feedback-bars span {
  position: relative;
  display: block;
  height: var(--bar-height);
  min-height: 18px;
  border-radius: 999px 999px 8px 8px;
  background: linear-gradient(180deg, var(--card-tone), rgba(15, 118, 110, 0.18));
  box-shadow: 0 10px 20px rgba(18, 36, 32, 0.07);
}

.feedback-bars span i {
  position: absolute;
  left: 50%;
  bottom: -17px;
  color: var(--landing-text-muted);
  font-size: 9px;
  font-style: normal;
  font-weight: 850;
  white-space: nowrap;
  transform: translateX(-50%);
}

.feedback-line {
  position: absolute;
  z-index: 2;
  left: 8px;
  right: 8px;
  top: 4px;
  width: calc(100% - 16px);
  height: 78px;
  overflow: visible;
}

.feedback-line path {
  fill: none;
  stroke: var(--card-tone);
  stroke-width: 4;
  stroke-linecap: round;
  stroke-linejoin: round;
  filter: drop-shadow(0 8px 10px rgba(15, 118, 110, 0.16));
}

.feedback-line circle {
  fill: #ffffff;
  stroke: var(--card-tone);
  stroke-width: 3;
}

.feedback-badge {
  position: absolute;
  z-index: 3;
  right: 8px;
  top: 2px;
  display: inline-flex;
  align-items: center;
  height: 25px;
  padding: 0 9px;
  border: 1px solid color-mix(in srgb, var(--card-tone) 24%, transparent);
  border-radius: 999px;
  background: rgba(255, 255, 255, 0.86);
  color: var(--card-tone);
  font-size: 12px;
  font-weight: 950;
  box-shadow: 0 10px 22px rgba(18, 36, 32, 0.08);
}

.feedback-meta {
  position: relative;
  z-index: 1;
  display: flex;
  justify-content: center;
  gap: 7px;
  margin-top: 8px;
}

.feedback-meta span {
  display: inline-flex;
  align-items: center;
  min-height: 22px;
  padding: 0 8px;
  border-radius: 999px;
  background: rgba(255, 255, 255, 0.74);
  color: color-mix(in srgb, var(--card-tone) 76%, var(--landing-text-main));
  font-size: 10px;
  font-weight: 900;
}

.feedback-caption {
  margin: 0;
  color: var(--landing-text-muted);
  font-size: 12px;
  line-height: 1.4;
  font-weight: 850;
  text-align: center;
}

@supports not (color: color-mix(in srgb, #000 50%, transparent)) {
  .capability-card:hover .card-face {
    border-color: rgba(15, 118, 110, 0.22);
  }
.card-index,
.tag-list span,
.visual-core span,
.visual-node,
.back-head span,
.keyword-list span,
.knowledge-eyebrow,
.knowledge-node,
.knowledge-node--center,
.diagnosis-eyebrow,
.diagnosis-ring span,
.content-eyebrow,
.content-block,
.content-asset strong,
.feedback-eyebrow,
.feedback-badge,
.feedback-meta span {
  color: var(--card-tone);
}
}

@media (max-width: 720px) {
  .capability-card {
    min-height: auto;
    perspective: none;
  }

  .card-inner {
    min-height: auto;
    transform: none;
  }

  .capability-card:hover .card-inner {
    transform: none;
  }

  .card-face {
    position: relative;
    min-height: auto;
    padding: 22px;
  }

  .card-back {
    display: none;
  }

  .card-topline {
    margin-bottom: 20px;
  }
}
</style>