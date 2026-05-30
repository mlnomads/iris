<template>
  <div class="widget-card">
    <div class="widget-header">
      <h3>Multimodal Centering Alignment Sandbox</h3>
      <span class="badge" :class="alignmentPercent >= 90 ? 'status-success' : 'status-warning'">
        {{ alignmentPercent.toFixed(0) }}% Aligned
      </span>
    </div>
    <p class="widget-desc">Adjust the <b>Centering Correction</b> slider to subtract the translation gap vector <b>Δ</b>. Watch the Image (cyan) and Text (pink) manifolds align, resolving downstream retrieval biases.</p>

    <div class="gap-layout">
      <!-- Interactive SVG Cloud Projections -->
      <div class="svg-container">
        <svg viewBox="0 0 300 300" class="projection-svg">
          <!-- Background coordinate grid -->
          <circle cx="150" cy="150" r="120" class="radial-grid" />
          <line x1="30" y1="150" x2="270" y2="150" class="axis-line" />
          <line x1="150" y1="30" x2="150" y2="270" class="axis-line" />

          <!-- Centroid translation vector (Arrow) -->
          <line 
            v-if="correctionFactor < 0.98"
            :x1="centroidIx" 
            :y1="centroidIy" 
            :x2="centroidTx" 
            :y2="centroidTy" 
            class="vector-arrow"
          />
          <text 
            v-if="correctionFactor < 0.8"
            :x="(centroidIx + centroidTx) / 2 + 10" 
            :y="(centroidIy + centroidTy) / 2 - 8" 
            class="label-arrow font-mono"
          >
            Δ
          </text>

          <!-- Image Cluster (Cyan dots - Fixed) -->
          <g class="image-cloud">
            <!-- Simulated points around centroid I -->
            <circle 
              v-for="(p, idx) in imagePoints" 
              :key="'i-' + idx"
              :cx="centroidIx + p.dx"
              :cy="centroidIy + p.dy"
              r="3.5"
              class="point u"
            />
            <circle :cx="centroidIx" :cy="centroidIy" r="6" class="centroid u" />
            <text :x="centroidIx - 20" :y="centroidIy - 10" class="label font-mono u">μ_I</text>
          </g>

          <!-- Text Cluster (Pink dots - Slides dynamically based on correction factor) -->
          <g class="text-cloud">
            <!-- Simulated points around centroid T -->
            <circle 
              v-for="(p, idx) in textPoints" 
              :key="'t-' + idx"
              :cx="currentTx + p.dx"
              :cy="currentTy + p.dy"
              r="3.5"
              class="point v"
            />
            <circle :cx="currentTx" :cy="currentTy" r="6" class="centroid v" />
            <text :x="currentTx + 10" :y="currentTy + 18" class="label font-mono v">μ_T</text>
          </g>
        </svg>
      </div>

      <!-- Settings & Metric Readouts -->
      <div class="metrics-panel">
        <div class="control-group">
          <div class="control-label">
            <span>Centering Correction</span>
            <span class="value font-mono highlight-pink">{{ Math.round(correctionFactor * 100) }}%</span>
          </div>
          <input 
            type="range" 
            v-model.number="correctionFactor" 
            min="0" 
            max="1" 
            step="0.05" 
            class="slider"
          />
        </div>

        <div class="stats-panel">
          <div class="stat-row">
            <span class="label">Vector Gap Size (||Δ||)</span>
            <span class="val font-mono">{{ currentGapSize.toFixed(4) }}</span>
          </div>
          <div class="stat-row">
            <span class="label">Zero-Shot Accuracy</span>
            <span class="val font-mono highlight-blue">{{ zeroShotAcc.toFixed(1) }}%</span>
          </div>
          <div class="stat-row">
            <span class="label">Hubness Retrieval Bias</span>
            <span class="val font-mono" :style="{ color: hubnessColor }">
              {{ hubnessText }}
            </span>
          </div>
        </div>

        <div class="explanation-box" :style="{ borderLeftColor: alignmentPercent >= 90 ? 'hsl(142, 70%, 50%)' : 'hsl(245, 15%, 50%)' }">
          <span class="title">Downstream Feedback:</span>
          <p>{{ dynamicFeedbackText }}</p>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed } from 'vue';

const correctionFactor = ref(0); // Sliders ranges from 0 (raw gap) to 1 (perfect centering)

const centroidIx = 100;
const centroidIy = 100;
const centroidTx = 190;
const centroidTy = 190;

const initialGapX = centroidTx - centroidIx;
const initialGapY = centroidTy - centroidIy;
const initialGapSize = Math.sqrt(initialGapX * initialGapX + initialGapY * initialGapY);

// Static distributions offsets representing coordinates spread
const imagePoints = [
  { dx: -15, dy: 10 }, { dx: 12, dy: -25 }, { dx: -8, dy: -12 },
  { dx: 22, dy: 15 }, { dx: -25, dy: -5 }, { dx: 5, dy: 24 },
  { dx: 18, dy: -8 }, { dx: -10, dy: 20 }, { dx: -4, dy: -22 }
];

const textPoints = [
  { dx: -10, dy: -15 }, { dx: 25, dy: 12 }, { dx: -22, dy: 8 },
  { dx: 8, dy: -24 }, { dx: 15, dy: 22 }, { dx: -5, dy: -8 },
  { dx: -14, dy: 18 }, { dx: 20, dy: -12 }, { dx: 3, dy: 25 }
];

// Computed sliding coordinates for Text Centroid
const currentTx = computed(() => centroidTx - correctionFactor.value * initialGapX);
const currentTy = computed(() => centroidTy - correctionFactor.value * initialGapY);

const currentGapSize = computed(() => initialGapSize * (1 - correctionFactor.value));
const alignmentPercent = computed(() => correctionFactor.value * 100);

const zeroShotAcc = computed(() => {
  // Accuracy starts at 72% and climbs to 75.3% as offset is corrected
  return 72.0 + correctionFactor.value * 3.3;
});

const hubnessText = computed(() => {
  const align = alignmentPercent.value;
  if (align >= 95) return 'Eliminated';
  if (align >= 70) return 'Very Low';
  if (align >= 30) return 'Moderate';
  return 'Severe (Hub Collapse)';
});

const hubnessColor = computed(() => {
  const align = alignmentPercent.value;
  if (align >= 70) return 'hsl(142, 70%, 50%)';
  if (align >= 30) return '#fbbf24';
  return '#f87171';
});

const dynamicFeedbackText = computed(() => {
  const align = alignmentPercent.value;
  if (align === 0) {
    return 'Raw Modality Gap (0% Correction). Images and texts occupy disjoint cones. The retrieval system suffers from severe hubness, and zero-shot predictions are hampered by distorted classification margins.';
  } else if (align < 75) {
    return 'Centroid Centering Active. As you subtract the translation offset vector Δ, the image and text manifolds drift closer together. Downstream zero-shot classification calibration improves, and retrieval bias begins to collapse.';
  } else {
    return 'Modalities Aligned (100% Centered). Centroids μ_I and μ_T overlap perfectly. Retrieval hubs are eliminated, restoring symmetric cross-modal searches and maximizing zero-shot accuracy.';
  }
});
</script>

<style scoped>
.widget-card {
  background: rgba(15, 23, 42, 0.45);
  backdrop-filter: blur(12px) saturate(180%);
  border: 1px solid rgba(255, 255, 255, 0.08);
  border-radius: 16px;
  padding: 24px;
  color: #f8fafc;
  margin: 32px 0;
  box-shadow: 0 10px 30px rgba(0, 0, 0, 0.3);
}

.widget-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 8px;
}

.widget-header h3 {
  font-size: 1.25rem;
  font-weight: 600;
  margin: 0;
}

.badge {
  font-size: 0.75rem;
  font-weight: 600;
  padding: 3px 10px;
  border-radius: 20px;
  text-transform: uppercase;
  letter-spacing: 0.02em;
}

.status-warning {
  background: rgba(245, 158, 11, 0.15);
  border: 1px solid rgba(245, 158, 11, 0.3);
  color: #fbbf24;
}

.status-success {
  background: rgba(16, 185, 129, 0.15);
  border: 1px solid rgba(16, 185, 129, 0.3);
  color: #34d399;
}

.widget-desc {
  font-size: 0.9rem;
  color: #94a3b8;
  margin: 0 0 24px 0;
  line-height: 1.5;
}

.gap-layout {
  display: grid;
  grid-template-columns: minmax(260px, 1fr) minmax(280px, 1.2fr);
  gap: 32px;
  align-items: center;
}

.svg-container {
  display: flex;
  justify-content: center;
  align-items: center;
  background: rgba(11, 15, 26, 0.5);
  border-radius: 12px;
  padding: 16px;
  border: 1px solid rgba(255, 255, 255, 0.03);
  height: 300px;
}

.projection-svg {
  width: 100%;
  max-width: 250px;
  height: auto;
  overflow: visible;
  user-select: none;
}

.radial-grid {
  fill: none;
  stroke: rgba(255, 255, 255, 0.04);
  stroke-width: 1.5;
}

.axis-line {
  stroke: rgba(255, 255, 255, 0.03);
  stroke-width: 1.0;
}

.vector-arrow {
  stroke: #fbbf24; /* yellow gap vector */
  stroke-width: 2.5;
  stroke-dasharray: 4,4;
  stroke-linecap: round;
}

.label-arrow {
  fill: #fbbf24;
  font-size: 1.1rem;
  font-weight: bold;
}

.point {
  fill-opacity: 0.7;
}

.point.u {
  fill: #0ea5e9; /* image cyan */
}

.point.v {
  fill: #f43f5e; /* text pink */
  transition: cx 0.05s ease, cy 0.05s ease;
}

.centroid {
  stroke: #ffffff;
  stroke-width: 2;
}

.centroid.u {
  fill: #0ea5e9;
}

.centroid.v {
  fill: #f43f5e;
  transition: cx 0.05s ease, cy 0.05s ease;
}

.label {
  font-size: 0.75rem;
  font-weight: bold;
}

.label.u {
  fill: #0ea5e9;
}

.label.v {
  fill: #f43f5e;
  transition: x 0.05s ease, y 0.05s ease;
}

.metrics-panel {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.control-group {
  margin-bottom: 4px;
}

.control-label {
  display: flex;
  justify-content: space-between;
  font-size: 0.9rem;
  margin-bottom: 6px;
}

.control-label span:first-child {
  color: #cbd5e1;
}

.control-label .value {
  font-weight: 600;
}

.highlight-pink {
  color: #f43f5e;
}

.highlight-blue {
  color: #38bdf8;
}

.slider {
  -webkit-appearance: none;
  width: 100%;
  height: 4px;
  background: rgba(255, 255, 255, 0.1);
  border-radius: 2px;
  outline: none;
}

.slider::-webkit-slider-thumb {
  -webkit-appearance: none;
  width: 14px;
  height: 14px;
  background: #0ea5e9;
  border-radius: 50%;
  cursor: pointer;
  transition: transform 0.1s ease;
}

.slider::-webkit-slider-thumb:hover {
  transform: scale(1.2);
}

.stats-panel {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.stat-row {
  display: flex;
  justify-content: space-between;
  padding: 8px 12px;
  background: rgba(255, 255, 255, 0.015);
  border-radius: 8px;
  border: 1px solid rgba(255, 255, 255, 0.03);
}

.stat-row .label {
  font-size: 0.85rem;
  color: #94a3b8;
}

.stat-row .val {
  font-size: 0.9rem;
  font-weight: 600;
}

.explanation-box {
  padding: 14px;
  background: rgba(255, 255, 255, 0.025);
  border-left: 4px solid #cbd5e1;
  border-radius: 4px 12px 12px 4px;
  transition: border-color 0.2s ease;
}

.explanation-box .title {
  display: block;
  font-size: 0.8rem;
  font-weight: 600;
  color: #cbd5e1;
  text-transform: uppercase;
  margin-bottom: 4px;
}

.explanation-box p {
  font-size: 0.85rem;
  color: #cbd5e1;
  margin: 0;
  line-height: 1.5;
}

.font-mono {
  font-family: 'Roboto Mono', monospace;
}

@media (max-width: 640px) {
  .gap-layout {
    grid-template-columns: 1fr;
    gap: 24px;
  }
}
</style>
