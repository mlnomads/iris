<template>
  <div class="widget-card">
    <div class="widget-header">
      <h3>Simplex Sphere Packing Simulator</h3>
      <span class="badge font-mono">cos \(\theta\) = {{ simplexCos.toFixed(4) }}</span>
    </div>
    <p class="widget-desc">Distribute <b>N</b> classes as far apart as possible on a sphere (regular simplex). See how the configuration converges to pure orthogonality (\(\cos\theta = 0\)) as N increases.</p>

    <div class="simplex-layout">
      <!-- 3D Canvas Rendering -->
      <div class="canvas-container">
        <canvas ref="canvasRef" class="sphere-canvas"></canvas>
      </div>

      <!-- Controls & Explanations Panel -->
      <div class="controls-panel">
        <div class="control-group">
          <div class="control-label">
            <span>Number of Classes (N)</span>
            <span class="value font-mono highlight-pink">{{ nodeCount }} classes</span>
          </div>
          <input 
            type="range" 
            v-model.number="nodeCount" 
            min="2" 
            max="32" 
            step="1" 
            class="slider"
          />
        </div>

        <div class="formula-box">
          <div class="formula-title">Simplex Pairwise Cosine:</div>
          <div class="math-expr">
            \cos\theta = -\frac{1}{N - 1}
          </div>
          <div class="eval-expr font-mono">
            \cos\theta = -\frac{1}{ {{(nodeCount - 1)}} } = {{ simplexCos.toFixed(4) }}
          </div>
        </div>

        <div class="metrics-grid">
          <div class="grid-card">
            <span class="label">Config Shape</span>
            <span class="val">{{ configShapeName }}</span>
          </div>
          <div class="grid-card">
            <span class="label">Mutual Angle</span>
            <span class="val font-mono">{{ Math.round(mutualAngleDegrees) }}°</span>
          </div>
        </div>

        <div class="explanation-box" :style="{ borderLeftColor: alertColor }">
          <p>{{ packingExplanation }}</p>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted, onBeforeUnmount, watch, computed } from 'vue';

const nodeCount = ref(4);
const canvasRef = ref(null);

let ctx = null;
let animationId = null;
let width = 0;
let height = 0;
let points = [];
let rotationAngle = 0;

const simplexCos = computed(() => {
  if (nodeCount.value <= 1) return 0;
  return -1 / (nodeCount.value - 1);
});

const mutualAngleDegrees = computed(() => {
  return (Math.acos(simplexCos.value) * 180) / Math.PI;
});

const configShapeName = computed(() => {
  const N = nodeCount.value;
  if (N === 2) return 'Antiparallel Axis (1D)';
  if (N === 3) return 'Equilateral Triangle (2D)';
  if (N === 4) return 'Regular Tetrahedron (3D)';
  if (N === 5) return 'Regular Pentatope (4D)';
  return `${N}-Vertex Simplex (${N-1}D)`;
});

const alertColor = computed(() => {
  const N = nodeCount.value;
  if (N === 2) return 'hsl(328, 100%, 54%)'; // Antiparallel red-pink
  if (N === 3) return 'hsl(240, 10%, 40%)';
  return 'hsl(142, 70%, 50%)'; // Orthogonal green
});

const packingExplanation = computed(() => {
  const N = nodeCount.value;
  if (N === 2) {
    return 'For N = 2 classes, the regular simplex is an antiparallel line. The angle is exactly 180° and cos = -1. Opposition is correct here, but this binary intuition completely breaks down as soon as we add a third class.';
  } else if (N === 3) {
    return 'For N = 3 classes, the vectors cannot all be antiparallel simultaneously. Instead, they arrange as an equilateral triangle (angle 120°, cos = -0.5). They have already begun moving toward orthogonality.';
  } else if (N === 4) {
    return 'For N = 4, they form a regular 3D tetrahedron (angle 109.5°, cos = -0.33). In our 512-dimensional embedding spaces, as classes grow to thousands, the optimal spacing is almost perfectly orthogonal (90°, cos ≈ 0).';
  }
  return `With N = ${N} classes, the optimal spacing settles at cos = ${simplexCos.value.toFixed(4)}. Pushing negatives beyond this toward -1 forces embeddings to collapse and fight the available geometric dimensions.`;
});

// Generate 3D Coordinates of a Regular Simplex
// We compute simplex coordinates recursively and then project them to 3D.
const generateSimplexCoordinates = () => {
  const n = nodeCount.value;
  const coordinates = [];
  
  // High-dimensional simplex coordinates generator
  // A regular simplex in R^(n-1) has n points.
  const dims = Math.max(3, n - 1);
  const tempPoints = Array.from({ length: n }, () => Array(dims).fill(0));

  for (let i = 0; i < n; i++) {
    for (let j = 0; j < i; j++) {
      tempPoints[i][j] = tempPoints[j][j];
    }
    if (i < n - 1) {
      let sumSq = 0;
      for (let j = 0; j < i; j++) {
        sumSq += tempPoints[i][j] * tempPoints[i][j];
      }
      tempPoints[i][i] = Math.sqrt(Math.max(0, 1 - sumSq));
    } else {
      // Last point is set to satisfy centroid at origin
      for (let j = 0; j < dims; j++) {
        let sum = 0;
        for (let k = 0; k < n - 1; k++) {
          sum += tempPoints[k][j];
        }
        tempPoints[i][j] = -sum;
      }
      // Normalize last point
      let sumSq = 0;
      for (let j = 0; j < dims; j++) {
        sumSq += tempPoints[i][j] * tempPoints[i][j];
      }
      const len = Math.sqrt(sumSq);
      if (len > 0) {
        for (let j = 0; j < dims; j++) {
          tempPoints[i][j] /= len;
        }
      }
    }
  }

  // To display in 3D, we project the high-dimensional vectors to 3D space.
  // We can do this simply by taking the first 3 coordinates and normalizing them,
  // or using random stable projection matrix.
  const projMatrix = [
    [1.0, 0.0, 0.0],
    [0.0, 1.0, 0.0],
    [0.0, 0.0, 1.0]
  ];
  
  // Fill projection dimensions if needed
  while (projMatrix[0].length < dims) {
    // Generate deterministic pseudo-random projection vector
    const colIdx = projMatrix[0].length;
    const theta1 = colIdx * 1.7;
    const theta2 = colIdx * 2.3;
    projMatrix[0].push(Math.sin(theta1) * 0.5);
    projMatrix[1].push(Math.cos(theta1) * Math.sin(theta2) * 0.5);
    projMatrix[2].push(Math.cos(theta1) * Math.cos(theta2) * 0.5);
  }

  points = [];
  for (let i = 0; i < n; i++) {
    let x = 0;
    let y = 0;
    let z = 0;
    for (let d = 0; d < dims; d++) {
      x += tempPoints[i][d] * projMatrix[0][d];
      y += tempPoints[i][d] * projMatrix[1][d];
      z += tempPoints[i][d] * projMatrix[2][d];
    }
    // Normalize projected coordinates so they sit on 3D sphere
    const len = Math.sqrt(x*x + y*y + z*z);
    if (len > 0) {
      points.push({ x: x/len, y: y/len, z: z/len, id: i });
    } else {
      points.push({ x: 0, y: 0, z: 1, id: i });
    }
  }
};

watch(nodeCount, () => {
  generateSimplexCoordinates();
});

const draw = () => {
  if (!ctx) return;

  // Space Charcoal Background
  ctx.fillStyle = 'hsl(222, 47%, 6%)';
  ctx.fillRect(0, 0, width, height);

  const radius = Math.min(width, height) * 0.38;
  const centerX = width / 2;
  const centerY = height / 2;

  // Increment rotation
  rotationAngle += 0.006;

  // 1. Draw back hemisphere grid lines (depth cue)
  ctx.strokeStyle = 'rgba(255, 255, 255, 0.03)';
  ctx.lineWidth = 1.0;
  ctx.beginPath();
  ctx.arc(centerX, centerY, radius, 0, Math.PI * 2);
  ctx.stroke();

  // Draw latitude/longitude grid rings
  ctx.fillStyle = 'rgba(255, 255, 255, 0.015)';
  ctx.beginPath();
  ctx.arc(centerX, centerY, radius, 0, Math.PI * 2);
  ctx.fill();

  // 3D Matrix Rotation (Y-axis and X-axis rotation)
  const cosY = Math.cos(rotationAngle);
  const sinY = Math.sin(rotationAngle);
  const cosX = Math.cos(0.4);
  const sinX = Math.sin(0.4);

  const rotatedPoints = points.map(p => {
    // Rotate Y
    let x1 = p.x * cosY - p.z * sinY;
    let z1 = p.x * sinY + p.z * cosY;
    // Rotate X
    let y2 = p.y * cosX - z1 * sinX;
    let z2 = p.y * sinX + z1 * cosX;
    return { x: x1, y: y2, z: z2, id: p.id };
  });

  // Sort by depth (z) to render back elements first
  rotatedPoints.sort((a, b) => a.z - b.z);

  // Draw connections (simplex edges)
  ctx.lineWidth = 1.0;
  for (let i = 0; i < rotatedPoints.length; i++) {
    for (let j = i + 1; j < rotatedPoints.length; j++) {
      const p1 = rotatedPoints[i];
      const p2 = rotatedPoints[j];
      
      const x1 = centerX + p1.x * radius;
      const y1 = centerY + p1.y * radius;
      const x2 = centerX + p2.x * radius;
      const y2 = centerY + p2.y * radius;

      // Make back connections fainter
      const avgZ = (p1.z + p2.z) / 2;
      const alpha = (avgZ + 1.2) * 0.15; // Maps [-1, 1] to [0.03, 0.33]

      ctx.strokeStyle = `rgba(148, 163, 184, ${alpha})`;
      ctx.beginPath();
      ctx.moveTo(x1, y1);
      ctx.lineTo(x2, y2);
      ctx.stroke();
    }
  }

  // Draw points with shading matching depth
  for (let i = 0; i < rotatedPoints.length; i++) {
    const p = rotatedPoints[i];
    const px = centerX + p.x * radius;
    const py = centerY + p.y * radius;

    // Radius scales with z (depth cue)
    const ptSize = (p.z + 1.5) * 4.5 + 2.5; // Maps [-1, 1] to [2.5, 11.5]
    
    // Back points are faint, front points are neon
    const intensity = (p.z + 1) / 2; // Maps [-1, 1] to [0, 1]
    const hue = p.id % 2 === 0 ? 190 : 328; // Alternative Cyan / Pink
    
    ctx.shadowBlur = intensity * 10;
    ctx.shadowColor = `hsl(${hue}, 100%, 50%)`;

    ctx.fillStyle = `hsl(${hue}, 100%, ${35 + intensity * 25}%)`;
    ctx.beginPath();
    ctx.arc(px, py, ptSize, 0, Math.PI * 2);
    ctx.fill();

    // Draw class label index
    ctx.shadowBlur = 0;
    ctx.fillStyle = 'rgba(255, 255, 255, 0.65)';
    ctx.font = '9px monospace';
    ctx.fillText(`c${p.id + 1}`, px + ptSize + 4, py + 3);
  }

  animationId = requestAnimationFrame(draw);
};

const handleResize = () => {
  const canvas = canvasRef.value;
  if (!canvas) return;

  const rect = canvas.parentNode.getBoundingClientRect();
  width = rect.width;
  height = rect.height || 300;

  const dpr = window.devicePixelRatio || 1;
  canvas.width = width * dpr;
  canvas.height = height * dpr;
  canvas.style.width = `${width}px`;
  canvas.style.height = `${height}px`;

  ctx = canvas.getContext('2d');
  ctx.scale(dpr, dpr);
};

onMounted(() => {
  handleResize();
  generateSimplexCoordinates();
  draw();
  window.addEventListener('resize', handleResize);
});

onBeforeUnmount(() => {
  if (animationId) {
    cancelAnimationFrame(animationId);
  }
  window.removeEventListener('resize', handleResize);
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
  background: rgba(255, 255, 255, 0.06);
  border: 1px solid rgba(255, 255, 255, 0.1);
  color: #e2e8f0;
  font-size: 0.75rem;
  font-weight: 600;
  padding: 3px 10px;
  border-radius: 20px;
}

.widget-desc {
  font-size: 0.9rem;
  color: #94a3b8;
  margin: 0 0 24px 0;
  line-height: 1.5;
}

.simplex-layout {
  display: grid;
  grid-template-columns: minmax(260px, 1fr) minmax(280px, 1.2fr);
  gap: 32px;
  align-items: center;
}

.canvas-container {
  display: flex;
  justify-content: center;
  align-items: center;
  background: rgba(11, 15, 26, 0.5);
  border-radius: 12px;
  padding: 12px;
  border: 1px solid rgba(255, 255, 255, 0.03);
  height: 300px;
  overflow: hidden;
}

.sphere-canvas {
  width: 100%;
  height: 100%;
}

.controls-panel {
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
  background: #38bdf8;
  border-radius: 50%;
  cursor: pointer;
  transition: transform 0.1s ease;
}

.slider::-webkit-slider-thumb:hover {
  transform: scale(1.2);
}

.formula-box {
  background: rgba(255, 255, 255, 0.02);
  border: 1px solid rgba(255, 255, 255, 0.05);
  border-radius: 8px;
  padding: 14px;
  text-align: center;
}

.formula-title {
  font-size: 0.8rem;
  color: #94a3b8;
  text-transform: uppercase;
  letter-spacing: 0.04em;
  margin-bottom: 6px;
}

.math-expr {
  font-size: 1.2rem;
  font-weight: 500;
  color: #f8fafc;
  margin-bottom: 4px;
  font-family: 'Roboto Mono', monospace;
}

.eval-expr {
  font-size: 0.8rem;
  color: #38bdf8;
}

.metrics-grid {
  display: grid;
  grid-template-columns: 1.2fr 0.8fr;
  gap: 12px;
}

.grid-card {
  background: rgba(255, 255, 255, 0.015);
  border: 1px solid rgba(255, 255, 255, 0.03);
  padding: 10px 14px;
  border-radius: 8px;
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.grid-card .label {
  font-size: 0.75rem;
  color: #94a3b8;
  text-transform: uppercase;
}

.grid-card .val {
  font-size: 0.9rem;
  font-weight: 600;
  color: #e2e8f0;
}

.explanation-box {
  padding: 14px;
  background: rgba(255, 255, 255, 0.025);
  border-left: 4px solid #cbd5e1;
  border-radius: 4px 12px 12px 4px;
  transition: border-color 0.2s ease;
}

.explanation-box p {
  font-size: 0.85rem;
  color: #cbd5e1;
  margin: 0;
  line-height: 1.5;
}

@media (max-width: 640px) {
  .simplex-layout {
    grid-template-columns: 1fr;
    gap: 24px;
  }
}
</style>
