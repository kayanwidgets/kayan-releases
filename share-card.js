'use strict';
/* كارت المشاركة: نفس هوية التطبيق — بنفسجي وذهبي، النص بالناسخ، والمصدر بالأرقام العربية. */

function wrapText(ctx, text, maxWidth) {
  const words = text.split(/\s+/);
  const lines = [];
  let line = '';
  for (const w of words) {
    const t = line ? line + ' ' + w : w;
    if (ctx.measureText(t).width > maxWidth && line) { lines.push(line); line = w; }
    else line = t;
  }
  if (line) lines.push(line);
  return lines;
}

async function drawCard(canvas, h, collName) {
  const AR = '٠١٢٣٤٥٦٧٨٩';
  const ar = n => String(n).replace(/[0-9]/g, d => AR[+d]);
  const W = canvas.width, H = canvas.height;
  const ctx = canvas.getContext('2d');

  try { await document.fonts.load('700 40px Naskh'); } catch (e) {}

  const bg = ctx.createLinearGradient(0, 0, 0, H);
  bg.addColorStop(0, '#FFFCF3'); bg.addColorStop(1, '#F6EBD6');
  ctx.fillStyle = bg; ctx.fillRect(0, 0, W, H);

  const pad = 46;
  ctx.strokeStyle = '#C9A227'; ctx.lineWidth = 6;
  ctx.strokeRect(pad, pad, W - pad * 2, H - pad * 2);
  ctx.strokeStyle = 'rgba(201,162,39,.35)'; ctx.lineWidth = 2;
  ctx.strokeRect(pad + 14, pad + 14, W - (pad + 14) * 2, H - (pad + 14) * 2);

  // header
  ctx.fillStyle = '#4B1E8C';
  const hh = 128;
  ctx.beginPath();
  const r = 26;
  const x0 = pad + 14, y0 = pad + 14, ww = W - (pad + 14) * 2;
  ctx.moveTo(x0 + r, y0);
  ctx.arcTo(x0 + ww, y0, x0 + ww, y0 + hh, r);
  ctx.arcTo(x0 + ww, y0 + hh, x0, y0 + hh, r);
  ctx.arcTo(x0, y0 + hh, x0, y0, r);
  ctx.arcTo(x0, y0, x0 + ww, y0, r);
  ctx.fill();
  ctx.fillStyle = '#F5D98F';
  ctx.font = '700 44px Cairo, sans-serif';
  ctx.textAlign = 'center'; ctx.textBaseline = 'middle';
  ctx.fillText('الموسوعة الحديثية', W / 2, y0 + hh / 2);

  // body
  const bodyTop = y0 + hh + 54;
  const maxW = W - (pad + 60) * 2;
  const availTop = bodyTop, availBottom = H - 250;
  const availH = availBottom - availTop;
  let size = 42, lines = [], lh = size * 1.85;
  for (; size >= 24; size -= 2) {
    ctx.font = `700 ${size}px Naskh, serif`;
    lines = wrapText(ctx, h.t, maxW);
    lh = size * 1.85;
    if (lines.length * lh <= availH) break;
  }
  // أحاديث طويلة (حتى ٨٢٥١ حرفًا): نقصّ عند آخر سطر كامل ونضع «…» بدل أن يتجاوز النص الإطار
  let maxLines = Math.max(1, Math.floor(availH / lh));
  const cut = lines.length > maxLines;
  // نترك سطرًا فارغًا لعلامة القطع كي تظهر دائمًا
  if (cut) { maxLines = Math.max(1, maxLines - 1); lines = lines.slice(0, maxLines); }
  // a short hadith sits centred in the frame rather than stranded at the top
  const blockH = lines.length * lh;
  let y = Math.max(availTop, availTop + (availH - blockH) / 2);
  ctx.fillStyle = '#2B1745';
  ctx.font = `700 ${size}px Naskh, serif`;
  ctx.textAlign = 'right'; ctx.textBaseline = 'top';
  for (const ln of lines) { ctx.fillText(ln, W - (pad + 60), y); y += lh; }
  if (cut) {
    ctx.fillStyle = '#6B5B7B'; ctx.textAlign = 'center'; ctx.font = '700 34px Cairo, sans-serif';
    ctx.fillText('…', W / 2, Math.min(y, availBottom - 10));
    ctx.textAlign = 'right';
  }

  // footer
  const fy = H - 150;
  ctx.fillStyle = '#C9A227';
  ctx.fillRect(W / 2 - 120, fy - 34, 240, 4);
  ctx.fillStyle = '#4B1E8C';
  ctx.font = '700 34px Cairo, sans-serif';
  ctx.textAlign = 'center'; ctx.textBaseline = 'middle';
  ctx.fillText(`${collName} · ${h.n == null ? 'بلا رقم مطبوع' : 'رقم الحديث ' + ar(h.n)}`, W / 2, fy + 18);
  if (h.nr) {
    ctx.fillStyle = '#6B5B7B';
    ctx.font = '400 26px Cairo, sans-serif';
    ctx.fillText(h.nr.split(' ← ')[0], W / 2, fy + 62);
  }
  return canvas;
}

window.__drawCard = drawCard;
if (typeof module !== 'undefined') module.exports = { drawCard, wrapText };
