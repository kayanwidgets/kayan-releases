/* ── icon helper: one name, light + dark variants ── */
window.ic = (name, cls = '') => `<img class="ic ${cls}" data-ic="${name}" alt="">`;
window.paintIcons = () => {
  const mode = document.documentElement.dataset.theme === 'light' ? 'light' : 'dark';
  document.querySelectorAll('img[data-ic]').forEach(img => {
    const n = img.dataset.ic;
    img.src = `assets/icons/${n}-${mode}.png`;
  });
};
