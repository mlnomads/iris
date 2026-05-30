<template>
  <div class="widget-card">
    <div class="widget-header">
      <h3>Draggable 2D Vector Explorer</h3>
      <span class="badge" :class="dependencyStatus.class">{{ dependencyStatus.text }}</span>
    </div>
    <p class="widget-desc">Drag the circular handles of vectors <b>u</b> (cyan) or <b>v</b> (pink) to explore the three landmarks of similarity.</p>

    <div class="explorer-layout">
      <!-- Draggable Canvas SVG -->
      <div class="canvas-wrapper">
        <svg 
          ref="svgRef"
          viewBox="0 0 300 300" 
          class="vector-svg"
          @mousemove="handleDrag"
          @mouseup="stopDrag"
          @mouseleave="stopDrag"
        >
          <!-- Grid Circles -->
          <circle cx="150" cy="150" r="100" class="grid-circle primary" />
          <circle cx="150" cy="150" r="50" class="grid-circle dash" />
          
          <!-- Axes -->
          <line x1="30" y1="150" x2="270" y2="150" class="grid-line" />
          <line x1="150" y1="30" x2="150" y2="270" class="grid-line" />

          <!-- Dynamic Linear Span Area -->
          <polygon :points="spanPolygonPoints" :style="spanAreaStyle" />

          <!-- Vector u (Cyan) -->
          <line x1="150" y1="150" :x2="ux" :y2="uy" class="vector-line u" />
          <circle 
            :cx="ux" 
            :cy="uy" 
            r="8" 
            class="vector-handle u" 
            @mousedown="startDrag('u')"
          />
          <text :x="ux + 12" :y="uy - 4" class="label u">u</text>

          <!-- Vector v (Pink) -->
          <line x1="150" y1="150" :x2="vx" :y2="vy" class="vector-line v" />
          <circle 
            :cx="vx" 
            :cy="vy" 
            r="8" 
            class="vector-handle v" 
            @mousedown="startDrag('v')"
          />
          <text :x="vx + 12" :y="vy - 4" class="label v">v</text>

          <!-- Origin -->
          <circle cx="150" cy="150" r="3.5" class="origin-point" />
        </svg>
      </div>

      <!-- Real-Time Metrics Panel -->
      <div class="metrics-panel">
        <div class="metric-row">
          <span class="label">Angle (\(\theta\))</span>
          <span class="value font-mono">{{ Math.round(angleDegrees) }}°</span>
        </div>
        <div class="metric-row">
          <span class="label">Cosine Similarity</span>
          <span class="value font-mono highlight-blue" :style="{ color: cosColor }">
            {{ cosSimilarity.toFixed(4) }}
          </span>
        </div>
        <div class="metric-row">
          <span class="label">Mutual Information (\(\cos^2\theta\))</span>
          <span class="value font-mono">
            {{ mutualInfo.toFixed(4) }}
          </span>
        </div>
        <div class="metric-row">
          <span class="label">Linear Subspace Span</span>
          <span class="value font-mono">{{ spanDimension }}D</span>
        </div>

        <div class="explanation-box" :style="{ borderLeftColor: cosColor }">
          <span class="title">Geometric Analysis</span>
          <p>{{ geometricAnalysisText }}</p>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed } from 'vue';

const svgRef = ref(null);
const activeVector = ref(null);

// Vector Angles relative to standard polar axis
const uAngle = ref(0);         // 0 radians (rightward)
const vAngle = ref(Math.PI / 2); // 90 degrees (upward)

const R = 100; // Radius in SVG pixels
const cx = 150;
const cy = 150;

// Dynamic Coordinates
const ux = computed(() => cx + R * Math.cos(uAngle.value));
const uy = computed(() => cy - R * Math.sin(uAngle.value)); // SVG y is inverted
const vx = computed(() => cx + R * Math.cos(vAngle.value));
const vy = computed(() => cy - R * Math.sin(vAngle.value));

// Math Computations
const angleDifference = computed(() => {
  let diff = Math.abs(uAngle.value - vAngle.value) % (2 * Math.PI);
  return diff > Math.PI ? 2 * Math.PI - diff : diff;
});

const angleDegrees = computed(() => (angleDifference.value * 180) / Math.PI);
const cosSimilarity = computed(() => Math.cos(angleDifference.value));
const mutualInfo = computed(() => Math.pow(cosSimilarity.value, 2));

// Dependency state thresholds
const dependencyStatus = computed(() => {
  const cos = Math.abs(cosSimilarity.value);
  if (cos > 0.95) {
    return { text: 'Redundant (1D Span)', class: 'status-danger' };
  } else if (cos < 0.15) {
    return { text: 'Independent (2D Span)', class: 'status-success' };
  } else {
    return { text: 'Partially Redundant', class: 'status-warning' };
  }
});

const spanDimension = computed(() => {
  return Math.abs(cosSimilarity.value) > 0.999 ? '1' : '2';
});

// Coordinate area representing dynamic vector span
const spanPolygonPoints = computed(() => {
  return `150,150 ${ux.value},${uy.value} ${ux.value + vx.value - 150},${uy.value + vy.value - 150} ${vx.value},${vy.value}`;
});

const spanAreaStyle = computed(() => {
  const cos = Math.abs(cosSimilarity.value);
  const opacity = (1 - cos) * 0.15; // Area vanishes when vectors are parallel
  return {
    fill: 'hsl(190, 100%, 50%)',
    fillOpacity: opacity,
    stroke: 'none'
  };
});

const cosColor = computed(() => {
  const cos = cosSimilarity.value;
  if (Math.abs(cos) < 0.15) {
    return 'hsl(142, 70%, 50%)'; // Gorgeous emerald for independence/orthogonality
  } else if (cos > 0.9) {
    return 'hsl(190, 100%, 50%)'; // Cyan same-direction
  } else if (cos < -0.9) {
    return 'hsl(328, 100%, 54%)'; // Pink opposite-direction
  }
  return '#cbd5e1';
});

const geometricAnalysisText = computed(() => {
  const cos = cosSimilarity.value;
  if (cos > 0.95) {
    return 'The vectors are parallel (Same Direction). Knowing vector u completely determines v. Their directional mutual information is near 100%. They are redundant.';
  } else if (cos < -0.95) {
    return 'The vectors are antiparallel (Opposite). In standard contrastive loss, this is called "maximum difference." But geometrically they are still linearly dependent! Knowing u lets us reconstruct v perfectly with a sign flip. They contain zero new dimensional information.';
  } else if (Math.abs(cos) < 0.15) {
    return 'The vectors are orthogonal (Perpendicular). The projection of one onto the other is zero. Neither vector contains any information about the other. They span a full 2-dimensional area. This is the correct definition of difference.';
  }
  return 'The vectors are at an oblique angle. They share partial information, and their projection is non-zero, making them partially redundant.';
});

// Drag Event Listeners
const startDrag = (vector) => {
  activeVector.value = vector;
};

const handleDrag = (e) => {
  if (!activeVector.value || !svgRef.value) return;

  const rect = svgRef.value.getBoundingClientRect();
  const mouseX = e.clientX - rect.left;
  const mouseY = e.clientY - rect.top;

  // Compute angle relative to center of SVG (150, 150)
  const dx = mouseX - 150;
  const dy = 150 - mouseY; // Invert SVG y axis
  
  const angle = Math.atan2(dy, dx);

  if (activeVector.value === 'u') {
    uAngle.value = angle;
  } else if (activeVector.value === 'v') {
    vAngle.value = angle;
  }
};

const stopDrag = () => {
  activeVector.value = null;
};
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

.status-danger {
  background: rgba(239, 68, 68, 0.15);
  border: 1px solid rgba(239, 68, 68, 0.3);
  color: #f87171;
}

.status-success {
  background: rgba(16, 185, 129, 0.15);
  border: 1px solid rgba(16, 185, 129, 0.3);
  color: #34d399;
}

.status-warning {
  background: rgba(245, 158, 11, 0.15);
  border: 1px solid rgba(245, 158, 11, 0.3);
  color: #fbbf24;
}

.widget-desc {
  font-size: 0.9rem;
  color: #94a3b8;
  margin: 0 0 24px 0;
  line-height: 1.5;
}

.explorer-layout {
  display: grid;
  grid-template-columns: minmax(260px, 1fr) minmax(280px, 1.2fr);
  gap: 32px;
  align-items: center;
}

.canvas-wrapper {
  display: flex;
  justify-content: center;
  align-items: center;
  background: rgba(11, 15, 26, 0.5);
  border-radius: 12px;
  padding: 16px;
  border: 1px solid rgba(255, 255, 255, 0.03);
}

.vector-svg {
  width: 100%;
  max-width: 260px;
  height: auto;
  overflow: visible;
  user-select: none;
}

.grid-circle {
  fill: none;
  stroke: rgba(255, 255, 255, 0.06);
  stroke-width: 1.5;
}

.grid-circle.dash {
  stroke-dasharray: 4,4;
}

.grid-line {
  stroke: rgba(255, 255, 255, 0.05);
  stroke-width: 1.0;
}

.vector-line {
  stroke-width: 3.5;
  stroke-linecap: round;
}

.vector-line.u {
  stroke: #0ea5e9; /* vibrant cyan */
}

.vector-line.v {
  stroke: #f43f5e; /* vibrant pink */
}

.vector-handle {
  cursor: grab;
  transition: transform 0.1s ease;
}

.vector-handle:active {
  cursor: grabbing;
  transform: scale(1.3);
}

.vector-handle.u {
  fill: #0ea5e9;
  stroke: #ffffff;
  stroke-width: 2;
}

.vector-handle.v {
  fill: #f43f5e;
  stroke: #ffffff;
  stroke-width: 2;
}

.label {
  font-family: 'Roboto Mono', monospace;
  font-size: 0.9rem;
  font-weight: 600;
}

.label.u {
  fill: #0ea5e9;
}

.label.v {
  fill: #f43f5e;
}

.origin-point {
  fill: #f8fafc;
}

.metrics-panel {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.metric-row {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 10px 14px;
  background: rgba(255, 255, 255, 0.02);
  border-radius: 8px;
  border: 1px solid rgba(255, 255, 255, 0.04);
}

.metric-row .label {
  font-size: 0.9rem;
  color: #cbd5e1;
}

.metric-row .value {
  font-size: 1rem;
  font-weight: 600;
}

.font-mono {
  font-family: 'Roboto Mono', monospace;
}

.explanation-box {
  margin-top: 12px;
  padding: 16px;
  background: rgba(255, 255, 255, 0.03);
  border-left: 4px solid #cbd5e1;
  border-radius: 4px 12px 12px 4px;
  transition: border-color 0.2s ease;
}

.explanation-box .title {
  display: block;
  font-size: 0.9rem;
  font-weight: 600;
  color: #cbd5e1;
  margin-bottom: 6px;
  text-transform: uppercase;
  letter-spacing: 0.03em;
}

.explanation-box p {
  font-size: 0.85rem;
  color: #94a3b8;
  margin: 0;
  line-height: 1.5;
}

@media (max-width: 640px) {
  .explorer-layout {
    grid-template-columns: 1fr;
    gap: 24px;
  }
}
</style>
