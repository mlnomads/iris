<template>
  <div class="widget-card">
    <div class="widget-header">
      <h3>InfoNCE vs. SigLIP Force Sandbox</h3>
      <span class="badge" :class="lossMode === 'infonce' ? 'status-danger' : 'status-success'">
        {{ lossMode === 'infonce' ? 'InfoNCE (High Tension)' : 'SigLIP (Relaxed)' }}
      </span>
    </div>
    <p class="widget-desc">Toggle the loss functions and add classes to watch how the embedding geometry handles structural pressure. InfoNCE fights the sphere, whereas SigLIP relaxes at the equator.</p>

    <div class="simulator-layout">
      <!-- Live Simulation Canvas -->
      <div class="sim-wrapper">
        <canvas ref="canvasRef" class="sim-canvas"></canvas>
      </div>

      <!-- Settings & Readouts -->
      <div class="settings-panel">
        <div class="toggle-group">
          <button 
            class="toggle-btn" 
            :class="{ active: lossMode === 'infonce' }" 
            @click="setLossMode('infonce')"
          >
            InfoNCE (CLIP)
          </button>
          <button 
            class="toggle-btn" 
            :class="{ active: lossMode === 'siglip' }" 
            @click="setLossMode('siglip')"
          >
            SigLIP (Sigmoid)
          </button>
        </div>

        <div class="stats-panel">
          <div class="stat-item">
            <span class="label">Classes (Negatives)</span>
            <span class="val font-mono">{{ numParticles }}</span>
          </div>
          <div class="stat-item">
            <span class="label">System Tension Force</span>
            <div class="bar-container">
              <div 
                class="bar-fill" 
                :class="lossMode === 'infonce' ? 'fill-red' : 'fill-green'"
                :style="{ width: `${Math.min(100, systemTension * 100)}%` }"
              ></div>
            </div>
            <span class="val font-mono val-sm">{{ (systemTension * 100).toFixed(1) }}%</span>
          </div>
          <div class="stat-item">
            <span class="label">Avg. Absolute Cosine (\(|\cos\theta|\))</span>
            <span class="val font-mono">{{ avgAbsCos.toFixed(4) }}</span>
          </div>
        </div>

        <div class="actions-panel">
          <button class="action-btn-outline" @click="addParticle" :disabled="numParticles >= 12">
            + Add Class (Negative)
          </button>
          <button class="action-btn-outline" @click="removeParticle" :disabled="numParticles <= 2">
            - Remove Class
          </button>
          <button class="action-btn-outline reset" @click="resetSimulation">
            Reset Sandbox
          </button>
        </div>

        <div class="explanation-box" :style="{ borderLeftColor: lossMode === 'infonce' ? 'hsl(328, 100%, 54%)' : 'hsl(142, 70%, 50%)' }">
          <span class="title">Tension Analysis:</span>
          <p>{{ tensionAnalysisText }}</p>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted, onBeforeUnmount, watch, computed } from 'vue';

const lossMode = ref('infonce');
const numParticles = ref(5);
const systemTension = ref(0);
const avgAbsCos = ref(0);

const canvasRef = ref(null);
let ctx = null;
let animationId = null;
let width = 0;
let height = 0;

// Particle arrays representing embeddings
let particles = [];

class Particle {
  constructor(angle, hue) {
    this.angle = angle;
    this.vx = 0;
    this.vy = 0;
    this.x = 0;
    this.y = 0;
    this.hue = hue;
    this.force = 0; // Cumulative force magnitude
  }

  updateCoordinates(centerX, centerY, radius) {
    this.x = centerX + radius * Math.cos(this.angle);
    this.y = centerY - radius * Math.sin(this.angle); // Invert SVG/Canvas y
  }
}

const setLossMode = (mode) => {
  lossMode.value = mode;
};

const addParticle = () => {
  if (numParticles.value < 12) {
    numParticles.value++;
  }
};

const removeParticle = () => {
  if (numParticles.value > 2) {
    numParticles.value--;
  }
};

const resetSimulation = () => {
  particles = [];
  for (let i = 0; i < numParticles.value; i++) {
    // Generate random stable angles
    const angle = (i * 2 * Math.PI) / numParticles.value + (Math.random() - 0.5) * 0.2;
    const hue = i % 2 === 0 ? 190 : 328;
    particles.push(new Particle(angle, hue));
  }
  systemTension.value = 0;
  avgAbsCos.value = 0;
};

watch(numParticles, () => {
  resetSimulation();
});

const tensionAnalysisText = computed(() => {
  if (lossMode.value === 'infonce') {
    return `InfoNCE behaves like rigid, high-tension springs connected between every pair of particles. It demands that EVERY particle sits at cos = -1 relative to all others. In 2D, only N=2 particles can achieve this. With N = ${numParticles.value} particles, they enter a state of permanent structural frustration. The system tension bar is constantly elevated, and the particles remain hyper-agitated because InfoNCE never releases its opposition force.`;
  } else {
    return `SigLIP uses a relaxed sigmoid threshold (equivalent to slack springs). The force vanishes completely once particles drift below a threshold bias (cos ≈ 0, i.e. 90° angle). Watch how the particles gracefully distribute themselves near orthogonality and relax. The system tension bar drops to near 0% because the loss function respects the geometry.`;
  }
});

// Run Physics Simulation
const runSimulation = () => {
  if (!ctx) return;

  // Space Charcoal Background
  ctx.fillStyle = 'hsl(222, 47%, 6%)';
  ctx.fillRect(0, 0, width, height);

  const centerX = width / 2;
  const centerY = height / 2;
  const radius = Math.min(width, height) * 0.38;

  // Update positions for center/radius changes
  for (let p of particles) {
    p.updateCoordinates(centerX, centerY, radius);
  }

  // Draw circle perimeter (The unit hypersphere boundary)
  ctx.strokeStyle = 'rgba(255, 255, 255, 0.04)';
  ctx.lineWidth = 2.0;
  ctx.beginPath();
  ctx.arc(centerX, centerY, radius, 0, Math.PI * 2);
  ctx.stroke();

  // Draw Equator indicators (orthogonal coordinates axes)
  ctx.strokeStyle = 'rgba(255, 255, 255, 0.02)';
  ctx.lineWidth = 1.0;
  ctx.beginPath();
  ctx.moveTo(centerX - radius, centerY);
  ctx.lineTo(centerX + radius, centerY);
  ctx.moveTo(centerX, centerY - radius);
  ctx.lineTo(centerX, centerY + radius);
  ctx.stroke();

  // Calculate Particle Physics Forces based on active Loss Mode
  let totalForce = 0;
  let totalCos = 0;
  let pairCount = 0;

  for (let i = 0; i < particles.length; i++) {
    let forceAngle = 0;
    particles[i].force = 0;

    for (let j = 0; j < particles.length; j++) {
      if (i === j) continue;

      const angleDiff = particles[i].angle - particles[j].angle;
      const cosVal = Math.cos(angleDiff);
      totalCos += Math.abs(cosVal);
      pairCount++;

      // Force behavior
      if (lossMode.value === 'infonce') {
        // InfoNCE demands cos = -1 (antiparallel).
        // It applies a constant repulsive force to push them away from parallel,
        // and it NEVER stops pushing until they are opposite (cos = -1).
        // Force is proportional to the gradient of InfoNCE on negatives:
        // Force decreases as we move toward opposite, but never hits zero.
        const repForce = (cosVal + 1) * 0.02; // Always positive repelling force
        forceAngle += Math.sin(angleDiff) * repForce;
        particles[i].force += Math.abs(repForce);
      } else {
        // SigLIP thresholding: force drops to zero once cos < bias (e.g. cos < 0).
        // Springs are slack when particles are orthogonal.
        if (cosVal > 0) {
          const repForce = cosVal * 0.025; // Active repulsion only when cos > 0
          forceAngle += Math.sin(angleDiff) * repForce;
          particles[i].force += Math.abs(repForce);
        }
      }
    }

    totalForce += particles[i].force;

    // Apply angular acceleration (dampened)
    particles[i].vx = (particles[i].vx + forceAngle) * 0.75;
    particles[i].angle += particles[i].vx;
  }

  // Update readouts
  systemTension.value = particles.length > 0 ? (totalForce / particles.length) * 10 : 0;
  avgAbsCos.value = pairCount > 0 ? totalCos / pairCount : 0;

  // Draw synapses (force connections)
  for (let i = 0; i < particles.length; i++) {
    for (let j = i + 1; j < particles.length; j++) {
      const p1 = particles[i];
      const p2 = particles[j];

      const cosVal = Math.cos(p1.angle - p2.angle);

      // Synapse color matches force strength
      if (lossMode.value === 'infonce') {
        // Continuous high tension in InfoNCE
        ctx.strokeStyle = `rgba(244, 63, 94, ${0.15 + (cosVal + 1) * 0.2})`;
        ctx.lineWidth = 1.0 + (cosVal + 1) * 1.5;
      } else {
        // Fades to zero in SigLIP when orthogonal (cos < 0)
        if (cosVal > 0.05) {
          ctx.strokeStyle = `rgba(56, 189, 248, ${cosVal * 0.35})`;
          ctx.lineWidth = 1.0 + cosVal * 2.0;
        } else {
          // Slack synapse
          ctx.strokeStyle = 'rgba(255, 255, 255, 0.02)';
          ctx.lineWidth = 0.5;
        }
      }

      ctx.beginPath();
      ctx.moveTo(p1.x, p1.y);
      ctx.lineTo(p2.x, p2.y);
      ctx.stroke();
    }
  }

  // Draw Particles
  for (let i = 0; i < particles.length; i++) {
    const p = particles[i];

    // High excitation causes node glow
    ctx.shadowBlur = (p.force * 15) + 3;
    ctx.shadowColor = `hsl(${p.hue}, 100%, 50%)`;

    ctx.fillStyle = `hsl(${p.hue}, 100%, 50%)`;
    ctx.beginPath();
    ctx.arc(p.x, p.y, 8, 0, Math.PI * 2);
    ctx.fill();

    // Reset shadow blur
    ctx.shadowBlur = 0;

    // Draw vector lines from origin
    ctx.strokeStyle = 'rgba(255, 255, 255, 0.08)';
    ctx.lineWidth = 1.0;
    ctx.beginPath();
    ctx.moveTo(centerX, centerY);
    ctx.lineTo(p.x, p.y);
    ctx.stroke();
  }

  // Draw center origin point
  ctx.fillStyle = '#f8fafc';
  ctx.beginPath();
  ctx.arc(centerX, centerY, 3.5, 0, Math.PI * 2);
  ctx.fill();

  animationId = requestAnimationFrame(runSimulation);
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
  resetSimulation();
  runSimulation();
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
  font-size: 0.75rem;
  font-weight: 600;
  padding: 3px 10px;
  border-radius: 20px;
  text-transform: uppercase;
  letter-spacing: 0.02em;
}

.status-danger {
  background: rgba(244, 63, 94, 0.15);
  border: 1px solid rgba(244, 63, 94, 0.3);
  color: #fb7185;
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

.simulator-layout {
  display: grid;
  grid-template-columns: minmax(260px, 1fr) minmax(280px, 1.2fr);
  gap: 32px;
  align-items: center;
}

.sim-wrapper {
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

.sim-canvas {
  width: 100%;
  height: 100%;
}

.settings-panel {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.toggle-group {
  display: grid;
  grid-template-columns: 1fr 1fr;
  background: rgba(255, 255, 255, 0.03);
  border: 1px solid rgba(255, 255, 255, 0.05);
  border-radius: 8px;
  padding: 4px;
}

.toggle-btn {
  background: transparent;
  border: none;
  color: #94a3b8;
  padding: 8px;
  font-size: 0.85rem;
  font-weight: 600;
  cursor: pointer;
  border-radius: 6px;
  transition: all 0.2s ease;
}

.toggle-btn.active {
  background: rgba(255, 255, 255, 0.08);
  color: #f8fafc;
  box-shadow: 0 2px 10px rgba(0, 0, 0, 0.2);
}

.stats-panel {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.stat-item {
  display: flex;
  flex-direction: column;
  gap: 4px;
  padding: 8px 12px;
  background: rgba(255, 255, 255, 0.01);
  border: 1px solid rgba(255, 255, 255, 0.02);
  border-radius: 8px;
}

.stat-item .label {
  font-size: 0.75rem;
  color: #94a3b8;
  text-transform: uppercase;
}

.stat-item .val {
  font-size: 1rem;
  font-weight: 600;
  color: #e2e8f0;
}

.stat-item .val-sm {
  font-size: 0.8rem;
  align-self: flex-end;
}

.bar-container {
  width: 100%;
  height: 6px;
  background: rgba(255, 255, 255, 0.05);
  border-radius: 3px;
  overflow: hidden;
  margin-top: 4px;
}

.bar-fill {
  height: 100%;
  border-radius: 3px;
  transition: width 0.1s linear, background-color 0.2s ease;
}

.fill-red {
  background: linear-gradient(90deg, #f43f5e, #e11d48);
}

.fill-green {
  background: linear-gradient(90deg, #10b981, #059669);
}

.actions-panel {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 10px;
}

.action-btn-outline {
  background: transparent;
  border: 1px solid rgba(255, 255, 255, 0.1);
  color: #cbd5e1;
  padding: 8px;
  font-size: 0.8rem;
  font-weight: 600;
  border-radius: 6px;
  cursor: pointer;
  transition: all 0.2s ease;
}

.action-btn-outline:hover:not(:disabled) {
  background: rgba(255, 255, 255, 0.03);
  border-color: rgba(255, 255, 255, 0.2);
  color: #ffffff;
}

.action-btn-outline:disabled {
  opacity: 0.3;
  cursor: not-allowed;
}

.action-btn-outline.reset {
  grid-column: 1 / -1;
  background: rgba(255, 255, 255, 0.02);
  border: 1px dashed rgba(255, 255, 255, 0.08);
}

.action-btn-outline.reset:hover {
  border-style: solid;
  border-color: rgba(255, 255, 255, 0.15);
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

@media (max-width: 640px) {
  .simulator-layout {
    grid-template-columns: 1fr;
    gap: 24px;
  }
}
</style>
