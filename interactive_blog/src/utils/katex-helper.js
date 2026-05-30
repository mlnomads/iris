import katex from 'katex';
import 'katex/dist/katex.min.css';

/**
 * Vue 3 Custom Directive: v-math
 * Renders LaTeX reactively.
 */
export const vMath = {
  mounted(el, binding) {
    renderKaTeX(el, binding.value);
  },
  updated(el, binding) {
    renderKaTeX(el, binding.value);
  }
};

function renderKaTeX(el, texString) {
  if (texString === null || texString === undefined) return;
  
  const displayMode = el.tagName === 'DIV' || 
                      el.classList.contains('display') || 
                      el.classList.contains('display-math');
                      
  try {
    katex.render(String(texString), el, {
      displayMode: displayMode,
      throwOnError: false,
      trust: true
    });
  } catch (error) {
    console.error("KaTeX failed to render:", error);
    el.textContent = String(texString);
  }
}

/**
 * Composable for programmatic rendering.
 */
export function useKaTeX() {
  const renderToString = (tex, displayMode = false) => {
    try {
      return katex.renderToString(String(tex), {
        displayMode,
        throwOnError: false
      });
    } catch (e) {
      console.error(e);
      return String(tex);
    }
  };

  return { renderToString };
}
