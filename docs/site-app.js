/**
 * HEARTH - Interactive Website & Mockup Animation Controller
 */

document.addEventListener('DOMContentLoaded', () => {
  initFaqAccordion();
  initLiquidWaveAnimation();
});

/**
 * Interactive FAQ Accordion Setup
 * Provides keyboard accessibility and smooth opening/closing transitions.
 */
function initFaqAccordion() {
  const faqItems = document.querySelectorAll('.faq-item');

  faqItems.forEach(item => {
    const button = item.querySelector('.faq-button');
    if (!button) return;

    button.addEventListener('click', () => {
      const isOpen = item.classList.contains('active');

      // Close all other open items
      faqItems.forEach(otherItem => {
        if (otherItem !== item && otherItem.classList.contains('active')) {
          otherItem.classList.remove('active');
          const otherButton = otherItem.querySelector('.faq-button');
          if (otherButton) {
            otherButton.setAttribute('aria-expanded', 'false');
          }
        }
      });

      // Toggle current item
      if (isOpen) {
        item.classList.remove('active');
        button.setAttribute('aria-expanded', 'false');
      } else {
        item.classList.add('active');
        button.setAttribute('aria-expanded', 'true');
      }
    });
  });
}

/**
 * Animated SVG Liquid Wave Height Controller
 * Dynamically computes liquid sine wave motion inside phone mockup gauges.
 */
function initLiquidWaveAnimation() {
  const batteryWavePath = document.getElementById('battery-wave-path');
  const thermalWavePath = document.getElementById('thermal-wave-path');

  if (!batteryWavePath && !thermalWavePath) return;

  let step = 0;

  function generateSinePath(width, height, fillLevel, amplitude, frequency, offset) {
    const waterY = height * (1 - fillLevel);
    let path = `M 0 ${height} L 0 ${waterY}`;

    for (let x = 0; x <= width; x += 5) {
      const y = waterY + Math.sin((x * frequency) + offset) * amplitude;
      path += ` L ${x} ${y}`;
    }

    path += ` L ${width} ${height} Z`;
    return path;
  }

  function animate() {
    step += 0.04;

    if (batteryWavePath) {
      // Battery gauge: Fill level 82%, subtle calm wave
      const pathData = generateSinePath(120, 70, 0.82, 3.5, 0.05, step);
      batteryWavePath.setAttribute('d', pathData);
    }

    if (thermalWavePath) {
      // Thermal Sentry gauge: Fill level 38%, slightly faster wave
      const pathData = generateSinePath(120, 70, 0.38, 2.5, 0.07, step * 1.2);
      thermalWavePath.setAttribute('d', pathData);
    }

    requestAnimationFrame(animate);
  }

  requestAnimationFrame(animate);
}
