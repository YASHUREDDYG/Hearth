import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';
import { Resvg } from '@resvg/resvg-js';

const root = path.dirname(fileURLToPath(import.meta.url));
const frames = path.join(root, 'master-frames');
fs.mkdirSync(frames, { recursive: true });
const logo = fs.readFileSync(path.resolve(root, '../../docs/hearth-logo.svg'), 'utf8')
  .replace(/<\?xml[^>]*>/g, '').replace(/<svg[^>]*>/, '').replace(/<\/svg>/, '');
const esc = (s) => s.replaceAll('&', '&amp;').replaceAll('<', '&lt;').replaceAll('>', '&gt;');
const clamp = (n) => Math.max(0, Math.min(1, n));
const ease = (n) => n < .5 ? 2 * n * n : 1 - Math.pow(-2 * n + 2, 2) / 2;
const fade = (t, start, end) => clamp((t - start) / (end - start));
const card = (x, y, w, h, title, body, accent, p = 1) => `<g opacity="${p}" transform="translate(${(1-p)*18} ${(1-p)*14})"><rect x="${x}" y="${y}" width="${w}" height="${h}" rx="22" fill="#FFFFFF" stroke="#E6E3D8" stroke-width="2"/><rect x="${x+20}" y="${y+18}" width="8" height="${h-36}" rx="4" fill="${accent}"/><text x="${x+48}" y="${y+48}" class="ct">${esc(title)}</text><text x="${x+48}" y="${y+82}" class="cb">${esc(body)}</text></g>`;

function svg(frame) {
  const t = frame / 900;
  const W = 1280, H = 720;
  const s1 = clamp(fade(t, 0, 0.12)), s2 = clamp(fade(t, .10, .25)), s3 = clamp(fade(t, .25, .55)), s4 = clamp(fade(t, .52, .78)), s5 = clamp(fade(t, .76, 1));
  const scene = t < .16 ? 0 : t < .33 ? 1 : t < .57 ? 2 : t < .78 ? 3 : 4;
  const phoneX = scene === 0 ? 875 + (1-s1)*90 : 845;
  const phoneY = 145 + Math.sin(t*8)*3;
  const logoScale = scene === 1 ? .9 + .12 * Math.sin((t-.16)*18) : .18;
  const logoOpacity = scene === 1 ? 1 : .18;
  const accent = scene === 3 ? '#D99B58' : '#C96442';
  return `<svg xmlns="http://www.w3.org/2000/svg" width="${W}" height="${H}" viewBox="0 0 ${W} ${H}">
  <defs><linearGradient id="bg" x1="0" y1="0" x2="1" y2="1"><stop stop-color="#FAF9F5"/><stop offset=".52" stop-color="#F7F2EC"/><stop offset="1" stop-color="#F2E8E0"/></linearGradient><radialGradient id="glow"><stop stop-color="#E38564" stop-opacity=".25"/><stop offset="1" stop-color="#E38564" stop-opacity="0"/></radialGradient><filter id="shadow"><feGaussianBlur stdDeviation="18"/></filter></defs>
  <rect width="1280" height="720" fill="url(#bg)"/><circle cx="${180+Math.sin(t*7)*30}" cy="100" r="190" fill="url(#glow)"/><circle cx="1080" cy="620" r="240" fill="url(#glow)" opacity=".55"/>
  <g opacity=".9"><text x="54" y="58" class="nav">HEARTH</text><text x="1032" y="58" class="navSmall">LOCAL</text><circle cx="1100" cy="52" r="4" fill="#5E8C6A"/><text x="1118" y="58" class="navSmall">PRIVATE</text></g>
  <g transform="translate(610 82) scale(${logoScale})" opacity="${logoOpacity}">${logo}</g>
  ${scene === 0 ? `<g opacity="${s1}"><text x="78" y="240" class="eyebrow">THE PHONE YOU ALREADY HAVE</text><text x="78" y="315" class="hero">That old Android</text><text x="78" y="372" class="hero">phone still has a job.</text><text x="78" y="430" class="sub">A quiet local home server starts with Hearth.</text><rect x="${phoneX}" y="${phoneY}" width="260" height="470" rx="38" fill="#242321" opacity=".2" filter="url(#shadow)"/><rect x="${phoneX-12}" y="${phoneY-12}" width="260" height="470" rx="38" fill="#252421"/><rect x="${phoneX+8}" y="${phoneY+8}" width="220" height="430" rx="28" fill="#FAF9F5"/><rect x="${phoneX+84}" y="${phoneY+18}" width="70" height="8" rx="4" fill="#242321"/><text x="${phoneX+30}" y="${phoneY+80}" class="phoneTitle">Unused phone</text><text x="${phoneX+30}" y="${phoneY+122}" class="phoneMuted">Ready for something useful.</text></g>` : ''}
  ${scene === 1 ? `<g opacity="${s2}"><text x="640" y="360" text-anchor="middle" class="eyebrow">A LOCAL-FIRST ANDROID SERVER</text><text x="640" y="430" text-anchor="middle" class="hero">Meet Hearth.</text><text x="640" y="478" text-anchor="middle" class="sub">One calm control layer for the phone you already own.</text><path d="M340 535 C470 470 810 470 940 535" fill="none" stroke="#C96442" stroke-width="3" stroke-dasharray="8 12" opacity=".5"/></g>` : ''}
  ${scene === 2 ? `<g opacity="${s3}"><text x="78" y="170" class="eyebrow">HEARTH HOME SERVER</text><text x="78" y="220" class="title">Local by default.</text><text x="78" y="260" class="sub">See what is running, from the phone or a trusted browser.</text><g transform="translate(78 320)">${card(0,0,330,135,'Server status','RUNNING · 192.168.1.172','#5E8C6A',ease(s3))}${card(356,0,330,135,'PIN dashboard','Authenticated local access','#C96442',ease(Math.max(0,s3-.12)))}${card(712,0,330,135,'Device status','Battery · storage · temperature','#D99B58',ease(Math.max(0,s3-.24)))}</g><text x="80" y="610" class="mono">/status    /services    /database</text></g>` : ''}
  ${scene === 3 ? `<g opacity="${s4}"><text x="78" y="170" class="eyebrow">HEARTH AI ASSISTANT</text><text x="78" y="220" class="title">Useful intelligence. Kept close.</text><text x="78" y="260" class="sub">Choose a local model, or explicitly connect a compatible endpoint.</text><g transform="translate(78 330)">${card(0,0,510,160,'HEARTH/AI','SmolLM2 · stored on this phone','#D99B58',ease(s4))}${card(540,0,510,160,'Network AI','OFF by default · user enabled','#C96442',ease(Math.max(0,s4-.12)))}</g><rect x="78" y="570" width="1050" height="2" fill="#E6E3D8"/><text x="78" y="616" class="mono">LOCAL MODEL  /  EXPLICIT NETWORK  /  VERIFIED ACTIONS</text></g>` : ''}
  ${scene === 4 ? `<g opacity="${s5}"><g transform="translate(563 112) scale(.34)">${logo}</g><text x="640" y="380" text-anchor="middle" class="hero">Give your old phone</text><text x="640" y="438" text-anchor="middle" class="hero">a new home.</text><text x="640" y="496" text-anchor="middle" class="sub">Explore the project · Download Hearth v3</text><rect x="462" y="548" width="356" height="54" rx="27" fill="#C96442"/><text x="640" y="582" text-anchor="middle" class="button">yashureddyg.github.io/Hearth</text></g>` : ''}
  <style>.nav{font:700 22px Arial,sans-serif;letter-spacing:4px;fill:#1F1E1D}.navSmall{font:600 12px Arial,sans-serif;letter-spacing:2px;fill:#6B675F}.eyebrow{font:700 14px Arial,sans-serif;letter-spacing:3px;fill:#C96442}.hero{font:700 58px Georgia,serif;fill:#1F1E1D}.title{font:700 45px Georgia,serif;fill:#1F1E1D}.sub{font:400 22px Arial,sans-serif;fill:#6B675F}.ct{font:700 23px Arial,sans-serif;fill:#1F1E1D}.cb{font:400 19px Arial,sans-serif;fill:#6B675F}.mono{font:500 16px monospace;letter-spacing:1px;fill:#8B5B47}.phoneTitle{font:700 22px Arial,sans-serif;fill:#1F1E1D}.phoneMuted{font:400 16px Arial,sans-serif;fill:#6B675F}.button{font:700 16px Arial,sans-serif;fill:#FFFFFF}</style></svg>`;
}

for (let i = 0; i < 900; i++) {
  const png = new Resvg(svg(i), { fitTo: { mode: 'width', value: 1280 } }).render().asPng();
  fs.writeFileSync(path.join(frames, `frame-${String(i).padStart(4, '0')}.png`), png);
}
console.log(`Rendered ${900} animated frames to ${frames}`);
