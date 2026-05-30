<template>
  <div class="blog-app">
    <!-- Progress Indicator Bar -->
    <div class="reading-progress" :style="{ width: `${progress}%` }"></div>

    <!-- Header Navigation with Interactive Tabs -->
    <header class="blog-header">
      <div class="header-content">
        <span class="site-title" @click="currentTab = 'opposite'">Records of the !mmortal Data Scientist</span>
        <div class="nav-links">
          <button 
            class="tab-link" 
            :class="{ active: currentTab === 'opposite' }" 
            @click="currentTab = 'opposite'"
          >
            opposite ≠ different
          </button>
          <button 
            class="tab-link" 
            :class="{ active: currentTab === 'modality' }" 
            @click="currentTab = 'modality'"
          >
            modality gap
          </button>
          <a href="https://github.com/mlnomadpy" target="_blank" class="nav-link">github</a>
        </div>
      </div>
    </header>

    <!-- Main Content Container -->
    <main class="blog-container">
      <!-- ARTICLE 1: OPPOSITE IS NOT DIFFERENT -->
      <article v-if="currentTab === 'opposite'" class="post-article">
        <header class="post-header">
          <h1 class="post-title">Opposite Is Not Different: The Cosine-Similarity Bug in CLIP and Contrastive Learning</h1>
          <div class="post-meta">
            <span class="meta-item">Published February 22, 2026</span>
            <span class="meta-separator">·</span>
            <span class="meta-item">9 min read</span>
            <span class="meta-separator">·</span>
            <span class="meta-item highlight-cyan">Interactive Essay</span>
          </div>
          <div class="post-tags">
            <span class="tag">#ml</span>
            <span class="tag">#geometry</span>
            <span class="tag">#contrastive</span>
            <span class="tag">#embeddings</span>
            <span class="tag">#cosine-similarity</span>
            <span class="tag">#orthogonality</span>
          </div>
        </header>

        <section class="post-content">
          <p>
            A standard assumption in contrastive learning holds that pushing negative pairs to cosine similarity 
            <span v-math="'-1'"></span> achieves “maximal difference.” This is wrong, and the cost has been substantial.
          </p>
          <p>
            Two unit vectors <span v-math="'\\mathbf{u}, \\mathbf{v}'"></span> with 
            <span v-math="'\\cos\\theta(\\mathbf{u}, \\mathbf{v}) = -1'"></span> are antiparallel — 
            <span v-math="'\\mathbf{v} = -\\mathbf{u}'"></span> — and antiparallel means linearly dependent. They span a single one-dimensional subspace; knowing 
            <span v-math="'\\mathbf{u}'"></span> determines <span v-math="'\\mathbf{v}'"></span> exactly. In every algebraic, geometric, and information-theoretic sense, they are the same direction with a sign flip. Two vectors at 
            <span v-math="'\\cos = -1'"></span> are not different. They are redundant.
          </p>
          <p>
            The correct geometry of difference is <b>orthogonality</b>. Vectors with 
            <span v-math="'\\cos\\theta = 0'"></span> are linearly independent: their span has dimension two, the projection of one onto the other is zero, and neither can be reconstructed from the other. Orthogonality is where genuinely new information lives.
          </p>

          <!-- VIZ 1: Draggable Vector Space Explorer -->
          <VectorExplorer />

          <p>
            The three landmarks on the cosine scale represent qualitative physical thresholds. The standard mental model puts cosine similarity on a single axis from 
            <span v-math="'+1'"></span> (“most similar”) to <span v-math="'-1'"></span> (“most different”). That model is missing the true structure of vector spaces.
          </p>

          <h2>The Cosine Scale Has Three Landmarks</h2>
          <p>
            The “difference” axis runs from <span v-math="'\\pm 1'"></span> (dependent/redundant) to <span v-math="'0'"></span> (independent/different), not from 
            <span v-math="'+1'"></span> to <span v-math="'-1'"></span>.
          </p>
          <p>
            The information argument is the cleanest way to see it. Define directional mutual information as:
          </p>
          <div class="display-math" v-math="'I_{\\text{dir}}(\\mathbf{u}; \\mathbf{v}) = \\cos^2 \\theta'"></div>
          <p>
            — the fraction of <span v-math="'\\mathbf{v}'"></span>'s variance explained by <span v-math="'\\mathbf{u}'"></span>. Both parallel (<span v-math="'+1'"></span>) and antiparallel (<span v-math="'-1'"></span>) give 
            <span v-math="'\\cos^2\\theta = 1'"></span>: each one is reconstructable from the other up to a sign. Only orthogonality (<span v-math="'0'"></span>) gives 
            <span v-math="'\\cos^2\\theta = 0'"></span>: neither vector carries any information about the other.
          </p>

          <h2>CLIP Optimizes for the Wrong Target</h2>
          <p>
            OpenAI’s CLIP is trained with InfoNCE — a softmax contrastive loss over a batch of 
            <span v-math="'N'"></span> image-text pairs:
          </p>
          <div class="display-math" v-math="'\\mathcal{L}_{\\text{InfoNCE}} = -\\sum_{i=1}^N \\log \\frac{e^{\\mathbf{u}_i^\\top \\mathbf{v}_i / \\tau}}{e^{\\mathbf{u}_i^\\top \\mathbf{v}_i / \\tau} + \\sum_{j \\neq i} e^{\\mathbf{u}_i^\\top \\mathbf{v}_j / \\tau}}'"></div>
          <p>
            The gradient with respect to any negative similarity is strictly positive: the loss decreases monotonically as that similarity decreases. Cosine similarity is bounded below by 
            <span v-math="'-1'"></span>, so the global minimum of every negative term is antiparallel alignment. CLIP wants every pair of unlike concepts to be linearly dependent on each other.
          </p>
          <p>
            This is geometrically impossible at scale. In <span v-math="'\\mathbb{R}^d'"></span>, the maximum number of mutually antiparallel unit-vector pairs is exactly 
            <span v-math="'d'"></span> — one pair per coordinate axis. CLIP’s 512-dimensional embedding space carries at most 512 binary oppositions. ImageNet has 1,000 classes; the real world has millions of concepts. A loss demanding 
            <span v-math="'\\cos = -1'"></span> for every negative is asking for a configuration that does not exist in the space it’s being computed in.
          </p>

          <!-- VIZ 2: Simplex Packing Sphere -->
          <SimplexPacking />

          <p>
            The computational cost follows from the same mistake. Random unit vectors in high dimensions concentrate near cosine zero with variance 
            <span v-math="'1/d'"></span> — for <span v-math="'d = 512'"></span>, the standard deviation of a random pair's cosine is around 
            <span v-math="'0.044'"></span>. The loss's gradient is dominated by the rare negatives that happen to lie far enough from the equator to register; most of the batch contributes near-zero signal.
          </p>
          <p>
            To accumulate enough gradient, CLIP was trained with massive batches (<span v-math="'N = 32{,}768'"></span> pairs per step), leading to a huge 
            <span v-math="'N \\times N'"></span> similarity matrix at <span v-math="'\\sim 4'"></span> GB per device. An immense engineering effort was needed because the geometry was wrong.
          </p>

          <h2>SigLIP Gets It Right</h2>
          <p>
            Google’s SigLIP replaces the softmax with a pairwise sigmoid:
          </p>
          <div class="display-math" v-math="'\\mathcal{L}_{\\text{SigLIP}} = -\\sum_{i,j} \\log \\sigma\\left( y_{ij} (\\mathbf{u}_i^\\top \\mathbf{v}_j / \\tau + b) \\right)'"></div>
          <p>
            with <span v-math="'y_{ij} = \\pm 1'"></span> for matched/mismatched and <span v-math="'b'"></span> a learnable bias. The sigmoid gradient on mismatched pairs vanishes once 
            <span v-math="'\\mathrm{sim}_{ij} < b'"></span> by a few multiples of <span v-math="'\\tau'"></span>. The loss does not push negatives toward 
            <span v-math="'-1'"></span>; it requires only that they fall below the bias.
          </p>
          <p>
            That single change aligns the objective with the geometry. Random embeddings on <span v-math="'\\mathbb{S}^{d-1}'"></span> already concentrate around cosine zero — exactly where SigLIP is willing to leave them. The loss isn’t fighting the spherical geometry to drag every negative across the equator. The pairwise structure eliminates the 
            <span v-math="'N \\times N'"></span> softmax competition.
          </p>

          <!-- VIZ 3: InfoNCE vs SigLIP Sandbox -->
          <LossSimulator />

          <h2>Cross-Entropy Has Always Targeted Orthogonality</h2>
          <p>
            The cross-entropy loss has been doing the right thing the whole time. For discrete distributions 
            <span v-math="'p, q'"></span>,
          </p>
          <div class="display-math" v-math="'H(p, q) = -\\sum_k p_k \\log q_k'"></div>
          <p>
            and the key fact is its singularity structure: if <span v-math="'\\mathrm{supp}(p) \\cap \\mathrm{supp}(q) = \\varnothing'"></span>, then 
            <span v-math="'H(p, q) = +\\infty'"></span>. Disjoint supports are the probabilistic analog of orthogonal vectors — distributions that share no mass, like vectors that share no projection. The cross-entropy singularity is the orthogonality condition lifted into probability.
          </p>
          <p>
            The same structure shows up directly in classifier weights. For a softmax classifier with logits 
            <span v-math="'z_k = \\mathbf{w}_k^\\top \\mathbf{h}'"></span> and class label <span v-math="'y'"></span>, the gradient on wrong-class logits 
            <span v-math="'z_k'"></span> pushes them toward <span v-math="'-\\infty'"></span>. On the unit sphere, the loss has competing pressures: 
            <span v-math="'\\mathbf{w}_y'"></span> wants to be parallel to <span v-math="'\\mathbf{h}'"></span> to maximize <span v-math="'z_y'"></span>, and each 
            <span v-math="'\\mathbf{w}_k'"></span> with <span v-math="'k \\neq y'"></span> wants to be antiparallel to <span v-math="'\\mathbf{h}'"></span> to minimize 
            <span v-math="'z_k'"></span>. 
          </p>
          <p>
            With <span v-math="'n'"></span> classes sharing the same <span v-math="'\\mathbf{h}'"></span>, the antiparallel target cannot be reached by all 
            <span v-math="'n-1'"></span> wrong-class weights simultaneously — they cannot all be <span v-math="'-\\mathbf{h}'"></span>. The equilibrium is the regular simplex with 
            <span v-math="'\\langle\\mathbf{w}_k, \\mathbf{h}\\rangle = -1/(n-1)'"></span>: approximately orthogonal for any non-trivial multi-class problem, exactly orthogonal in the 
            <span v-math="'n \\to \\infty'"></span> limit, and exactly antiparallel only in the binary case <span v-math="'n = 2'"></span>. The “well-separated representations” that plain cross-entropy classifiers produce without any contrastive auxiliary loss are the regular simplex, sitting where the geometry says it should.
          </p>

          <h2>Conclusion</h2>
          <p>
            Every method that targets orthogonality (SigLIP, plain cross-entropy) shares two properties: it aligns with the natural concentration of measure on 
            <span v-math="'\\mathbb{S}^{d-1}'"></span>, and it achieves comparable or better accuracy with substantially less compute. Every method that targets opposition (SimCLR, CLIP, SupCon) requires enormous batches to overcome the geometric tension between its objective and the high-dimensional sphere it is operating on.
          </p>
          <p>
            The thesis, in one sentence: <b>the geometry of difference is not opposition; it is orthogonality.</b> The most influential contrastive losses of the past five years spent enormous engineering effort compensating for a single geometric mistake — and the loss that did not make the mistake was sitting beside them the whole time, in the form of plain cross-entropy.
          </p>
        </section>

        <footer class="post-footer">
          <div class="citation-block">
            <h3>Cite this post</h3>
            <pre class="font-mono"><code>@article{bouhsine2026opposite,
  author  = {Bouhsine, Taha},
  title   = {Opposite Is Not Different: The Cosine-Similarity Bug in CLIP},
  journal = {Records of the !mmortal Data Scientist},
  year    = {2026},
  url     = {https://tahabouhsine.com/blog/opposite-is-not-different/}
}</code></pre>
          </div>
        </footer>
      </article>

      <!-- ARTICLE 2: THE MODALITY GAP -->
      <article v-else-if="currentTab === 'modality'" class="post-article">
        <header class="post-header">
          <h1 class="post-title">The Modality Gap: CLIP's Geometric Offset and Its Downstream Toll</h1>
          <div class="post-meta">
            <span class="meta-item">Published May 30, 2026</span>
            <span class="meta-separator">·</span>
            <span class="meta-item">10 min read</span>
            <span class="meta-separator">·</span>
            <span class="meta-item highlight-pink">Interactive Essay</span>
          </div>
          <div class="post-tags">
            <span class="tag">#ml</span>
            <span class="tag">#modality-gap</span>
            <span class="tag">#clip</span>
            <span class="tag">#retrieval-bias</span>
            <span class="tag">#multimodal</span>
            <span class="tag">#downstream-impact</span>
          </div>
        </header>

        <section class="post-content">
          <p>
            In multimodal contrastive learning, the holy grail is perfect alignment: placing images and their corresponding text descriptions at identical coordinates in a shared latent space. In practice, this does not happen.
          </p>
          <p>
            Instead, embeddings from different modalities occupy two completely disjoint, non-overlapping regions separated by a systematic offset. This phenomenon is known as the <b>Modality Gap</b>.
          </p>
          <p>
            If you compute the centroids of the image and text representations in a trained model, you will find they are separated by a systematic translation vector <span v-math="'\\mathbf{\\Delta}'"></span>:
          </p>
          <div class="display-math" v-math="'\\mathbf{\\Delta} = \\mathbb{E}_{I}[f_I(I)] - \\mathbb{E}_{T}[f_T(T)] \\neq \\mathbf{0}'"></div>
          <p>
            Even after extensive contrastive training designed to align them, they remain separated by a systematic offset. This creates severe downstream taxes.
          </p>

          <!-- VIZ 4: Centroid Modality Gap Visualizer -->
          <ModalityGapVisualizer />

          <h2>Why Does the Gap Exist?</h2>
          <p>
            The modality gap is the result of three distinct physical and geometric factors:
          </p>
          <ul>
            <li>
              <b>The Initialization Cone Effect:</b> Deep neural networks naturally suffer from a "cone effect"—they map representations into a narrow, anisotropic cone in high-dimensional space. Because encoders are initialized with different architectures (e.g. Vision Transformer vs. Causal Text Transformer), they map to two distinct, disjoint cones before training begins.
            </li>
            <li>
              <b>Double-Ellipsoid Geometry:</b> CLIP's latent space relaxes into a double-ellipsoid shell structure. Frequent concepts cluster near the centroids, and rare concepts are pushed toward the boundaries. This separation helps the model manage uncertainty and contrastive temperature bounds.
            </li>
            <li>
              <b>Contrastive Loss Dynamics:</b> The InfoNCE loss does not optimize for zero offset. It operates on pairwise inner products. Parallel translations of the entire modality clouds leave rankings unchanged. The loss function simply has no gradient pressure to collapse the offset vector to zero.
            </li>
          </ul>

          <h2>Downstream Impacts of the Gap</h2>
          <p>
            The persistent modality gap systematically distorts similarity coordinates and hurts downstream models.
          </p>

          <h3>1. Zero-Shot Classification Calibration</h3>
          <p>
            In zero-shot classification, candidate class prompts are encoded as texts and matched against the image embedding. Because of the translation gap, similarity scores are compressed. The model suffers from calibration collapse and struggles to balance prediction thresholds across different datasets. Subtracting the translation gap vector <span v-math="'\\mathbf{\\Delta}'"></span> restores classification margins and boosts zero-shot ImageNet accuracy.
          </p>

          <h3>2. Cross-Modal Retrieval and Hubness Bias</h3>
          <p>
            In cross-modal search, the gap introduces severe <b>Hubness</b>. A small number of generic embeddings (known as "hubs") cluster near the centroids and appear as the nearest neighbors for a disproportionate number of queries, while specific target matches are missed due to the systemic shift. Removing the translation vector eliminates hubness, restoring symmetric recall.
          </p>

          <h3>3. Demographic and Cultural Bias Amplification</h3>
          <p>
            Because frequent concepts sit near the centers of the modality ellipsoids and underrepresented or diverse concepts are pushed to the outer shells where density is extremely low, the gap distorts the similarity boundaries. This systematically amplifies demographic and cultural biases in downstream predictions.
          </p>

          <h3>4. Multimodal Generative Fusion Shock</h3>
          <p>
            Generative models (like Stable Diffusion or Multimodal LLMs) ingest CLIP text embeddings. If they are queried or fine-tuned with image embeddings instead, the translation shift <span v-math="'\\mathbf{\\Delta}'"></span> creates a representation shock, causing generative models to interpret the image embedding as a highly anomalous prompt, degrading output quality and creating hallucinations.
          </p>

          <h2>Conclusion</h2>
          <p>
            The modality gap is a geometric footprint of multimodal contrastive learning. It is not an inevitable property of shared semantic alignment, but rather an architectural side effect of random weight initialization and the mathematical nature of the contrastive loss. By recognizing its double-ellipsoid structure and correcting for the offset vector, researchers can immediately enhance zero-shot transfer, resolve hubness retrieval bias, and improve generative downstream stability.
          </p>
        </section>

        <footer class="post-footer">
          <div class="citation-block">
            <h3>Cite this post</h3>
            <pre class="font-mono"><code>@article{bouhsine2026modality,
  author  = {Bouhsine, Taha},
  title   = {The Modality Gap: CLIP's Geometric Offset and Its Downstream Toll},
  journal = {Records of the !mmortal Data Scientist},
  year    = {2026},
  url     = {https://tahabouhsine.com/blog/opposite-is-not-different/}
}</code></pre>
          </div>
        </footer>
      </article>
    </main>
  </div>
</template>

<script setup>
import { ref, onMounted, onBeforeUnmount } from 'vue';
import { vMath } from './utils/katex-helper';

// Components
import VectorExplorer from './components/VectorExplorer.vue';
import SimplexPacking from './components/SimplexPacking.vue';
import LossSimulator from './components/LossSimulator.vue';
import ModalityGapVisualizer from './components/ModalityGapVisualizer.vue';

// Local vMath directive registration for template rendering
const vMyMath = vMath;

// Tab switcher state
const currentTab = ref('opposite');

// Reading progress calculations
const progress = ref(0);

const handleScroll = () => {
  const h = document.documentElement;
  const scrolled = h.scrollTop;
  const max = h.scrollHeight - h.clientHeight;
  progress.value = max > 0 ? Math.min(100, (scrolled / max) * 100) : 0;
};

onMounted(() => {
  window.addEventListener('scroll', handleScroll, { passive: true });
});

onBeforeUnmount(() => {
  window.removeEventListener('scroll', handleScroll);
});
</script>

<style>
@import url('https://fonts.googleapis.com/css2?family=Inter:wght@400;500;600;700&family=Lora:ital,wght@0,400;0,500;1,400&family=Roboto+Mono&display=swap');

/* Global Reset & Base Styling */
* {
  box-sizing: border-box;
  margin: 0;
  padding: 0;
}

body {
  background-color: hsl(240, 10%, 3%);
  color: #e2e8f0;
  font-family: 'Inter', sans-serif;
  line-height: 1.625;
  -webkit-font-smoothing: antialiased;
}

.blog-app {
  min-height: 100vh;
  display: flex;
  flex-direction: column;
}

/* Reading Progress Bar */
.reading-progress {
  position: fixed;
  top: 0;
  left: 0;
  height: 3px;
  background: linear-gradient(90deg, #38bdf8 0%, #f43f5e 100%);
  z-index: 99;
  transition: width 0.1s ease-out;
}

/* Header with Interactive Tabs */
.blog-header {
  position: sticky;
  top: 0;
  background: rgba(11, 15, 26, 0.7);
  backdrop-filter: blur(12px);
  border-bottom: 1px solid rgba(255, 255, 255, 0.05);
  padding: 16px 24px;
  z-index: 50;
}

.header-content {
  max-width: 760px;
  margin: 0 auto;
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.site-title {
  font-family: 'Roboto Mono', monospace;
  font-size: 0.85rem;
  color: #94a3b8;
  letter-spacing: -0.01em;
  cursor: pointer;
  transition: color 0.2s;
}

.site-title:hover {
  color: #ffffff;
}

.nav-links {
  display: flex;
  gap: 16px;
  align-items: center;
}

.tab-link {
  background: transparent;
  border: none;
  font-size: 0.85rem;
  font-weight: 500;
  color: #64748b;
  cursor: pointer;
  transition: color 0.2s ease;
  text-transform: lowercase;
  font-family: 'Roboto Mono', monospace;
}

.tab-link:hover, .tab-link.active {
  color: #f8fafc;
}

.nav-link {
  text-decoration: none;
  font-size: 0.85rem;
  font-weight: 500;
  color: #64748b;
  transition: color 0.2s ease;
}

.nav-link:hover {
  color: #f8fafc;
}

/* Container */
.blog-container {
  flex: 1;
  max-width: 760px;
  margin: 0 auto;
  padding: 64px 24px;
  width: 100%;
}

/* Article Styling */
.post-article {
  display: flex;
  flex-direction: column;
}

.post-header {
  margin-bottom: 48px;
}

.post-title {
  font-family: 'Lora', serif;
  font-size: 2.5rem;
  font-weight: 500;
  line-height: 1.25;
  color: #f8fafc;
  margin-bottom: 16px;
  letter-spacing: -0.02em;
}

.post-meta {
  display: flex;
  gap: 8px;
  align-items: center;
  font-size: 0.85rem;
  color: #64748b;
  margin-bottom: 16px;
}

.highlight-cyan {
  color: #0ea5e9;
  font-weight: 600;
}

.highlight-pink {
  color: #f43f5e;
  font-weight: 600;
}

.post-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.tag {
  font-family: 'Roboto Mono', monospace;
  font-size: 0.75rem;
  color: #475569;
  background: rgba(255, 255, 255, 0.02);
  border: 1px solid rgba(255, 255, 255, 0.04);
  padding: 2px 8px;
  border-radius: 4px;
}

/* Article Content Typography */
.post-content p {
  font-family: 'Lora', serif;
  font-size: 1.125rem;
  color: #cbd5e1;
  margin-bottom: 24px;
  line-height: 1.75;
}

.post-content ul {
  font-family: 'Lora', serif;
  font-size: 1.125rem;
  color: #cbd5e1;
  margin-bottom: 24px;
  padding-left: 24px;
  line-height: 1.75;
}

.post-content li {
  margin-bottom: 12px;
}

.post-content h2 {
  font-size: 1.5rem;
  font-weight: 600;
  color: #f8fafc;
  margin: 48px 0 16px 0;
  letter-spacing: -0.015em;
}

.post-content h3 {
  font-size: 1.2rem;
  font-weight: 600;
  color: #cbd5e1;
  margin: 32px 0 12px 0;
  letter-spacing: -0.01em;
}

/* KaTeX equations layouts */
.display-math {
  margin: 32px 0;
  display: flex;
  justify-content: center;
  overflow-x: auto;
  padding: 12px;
  background: rgba(255, 255, 255, 0.015);
  border: 1px solid rgba(255, 255, 255, 0.03);
  border-radius: 8px;
}

.font-mono {
  font-family: 'Roboto Mono', monospace;
}

/* Citation footer */
.post-footer {
  margin-top: 64px;
  padding-top: 32px;
  border-top: 1px solid rgba(255, 255, 255, 0.06);
}

.citation-block h3 {
  font-size: 0.9rem;
  text-transform: uppercase;
  letter-spacing: 0.04em;
  color: #94a3b8;
  margin-bottom: 12px;
}

.citation-block pre {
  background: rgba(11, 15, 26, 0.5);
  border: 1px solid rgba(255, 255, 255, 0.04);
  padding: 16px;
  border-radius: 8px;
  overflow-x: auto;
  font-size: 0.85rem;
  color: #e2e8f0;
}
</style>
