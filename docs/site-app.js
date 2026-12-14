/**
 * Hearth Pages interactions
 */

document.addEventListener('DOMContentLoaded', () => {
  initFaqAccordion();
  const toggle = document.getElementById('demo-switch');
  if (!toggle) return;
  toggle.hidden = false;
  toggle.addEventListener('click', () => {
    const stopped = toggle.closest('.demo-phone').classList.toggle('is-stopped');
    document.getElementById('demo-status').textContent = stopped ? 'Stopped' : 'Running';
    document.getElementById('demo-address').textContent = stopped ? 'Dashboard offline' : '192.0.2.24:8080';
    toggle.textContent = stopped ? 'Start demo server' : 'Stop demo server';
  });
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

