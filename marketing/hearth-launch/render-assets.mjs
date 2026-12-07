import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';
import { Resvg } from '@resvg/resvg-js';

const root = path.dirname(fileURLToPath(import.meta.url));
const out = path.join(root, 'rendered');
fs.mkdirSync(out, { recursive: true });
const logo = fs.readFileSync(path.resolve(root, '../../docs/hearth-logo.svg'), 'utf8')
  .replace(/<\?xml[^>]*>/g, '').replace(/<svg[^>]*>/, '').replace(/<\/svg>/, '');

const esc = (s) => s.replaceAll('&', '&amp;').replaceAll('<', '&lt;').replaceAll('>', '&gt;');
const card = (x, y, w, h, title, body, accent = '#C96442') => `
  <rect x="${x}" y="${y}" width="${w}" height="${h}" rx="24" fill="#FFFFFF" stroke="#E6E3D8" stroke-width="2"/>
  <rect x="${x + 22}" y="${y + 22}" width="10" height="${h - 44}" rx="5" fill="${accent}" opacity=".85"/>
  <text x="${x + 52}" y="${y + 54}" class="cardTitle">${esc(title)}</text>
  <text x="${x + 52}" y="${y + 88}" class="cardBody">${esc(body)}</text>`;

function scene(kind, vertical = false) {
  const W = vertical ? 720 : 1280, H = vertical ? 1280 : 720;
  const titleSize = vertical ? 46 : 44;
  const logoBox = vertical ? 'x="238" y="94" width="244" height="244"' : 'x="530" y="62" width="220" height="220"';
  const content = vertical ? `
    <text x="360" y="420" text-anchor="middle" class="eyebrow">HEARTH · LOCAL-FIRST ANDROID SERVER</text>
    <text x="360" y="492" text-anchor="middle" class="hero">${kind === 0 ? 'That old Android phone' : kind === 1 ? 'Meet Hearth.' : kind === 2 ? 'Local by default.' : 'Give your old phone a new home.'}</text>
    ${kind === 0 ? card(46, 570, 628, 142, 'Unused device', 'Still useful. Still yours.', '#D99B58') : ''}
    ${kind === 1 ? card(46, 570, 628, 142, 'Hearth Home', 'A quiet local home server.', '#C96442') : ''}
    ${kind === 2 ? card(46, 570, 628, 142, 'Server running', 'PIN dashboard · local network', '#5E8C6A') : ''}
    ${kind === 3 ? card(46, 570, 628, 142, 'AI Assistant', 'Models stay in HEARTH/AI', '#D99B58') : ''}
    <text x="360" y="850" text-anchor="middle" class="small">${kind < 3 ? 'Real device status · local data · verified controls' : 'Explore the project · Download Hearth v3'}</text>` : `
    <text x="640" y="330" text-anchor="middle" class="eyebrow">HEARTH · LOCAL-FIRST ANDROID SERVER</text>
    <text x="640" y="400" text-anchor="middle" class="hero">${kind === 0 ? 'That old Android phone still has a job.' : kind === 1 ? 'Meet Hearth.' : kind === 2 ? 'Local by default.' : 'Give your old phone a new home.'}</text>
    ${kind === 0 ? card(120, 470, 1040, 120, 'Unused device', 'Useful hardware is still available.', '#D99B58') : ''}
    ${kind === 1 ? card(120, 470, 1040, 120, 'Hearth Home', 'A quiet local home server with a PIN-protected dashboard.', '#C96442') : ''}
    ${kind === 2 ? card(120, 470, 500, 120, 'Server running', 'Local network', '#5E8C6A') + card(660, 470, 500, 120, 'HEARTH/AI', 'Supported local models', '#D99B58') : ''}
    ${kind === 3 ? card(120, 470, 1040, 120, 'Explore the project · Download Hearth v3', 'https://yashureddyg.github.io/Hearth/', '#C96442') : ''}
    <text x="640" y="650" text-anchor="middle" class="small">Real UI · explicit permissions · no invented claims</text>`;
  return `<svg xmlns="http://www.w3.org/2000/svg" width="${W}" height="${H}" viewBox="0 0 ${W} ${H}">
  <rect width="${W}" height="${H}" fill="#FAF9F5"/><g opacity=".08" transform="translate(${vertical ? 70 : 500} ${vertical ? 160 : 30}) scale(${vertical ? .62 : .42})">${logo}</g>
  <style>.hero{font:700 ${titleSize}px Georgia,serif;fill:#1F1E1D}.eyebrow{font:600 15px Arial,sans-serif;letter-spacing:3px;fill:#C96442}.cardTitle{font:700 25px Arial,sans-serif;fill:#1F1E1D}.cardBody{font:400 21px Arial,sans-serif;fill:#6B675F}.small{font:400 18px Arial,sans-serif;fill:#6B675F}</style>
  <g>${content}</g><g transform="${vertical ? 'translate(294 980) scale(.26)' : 'translate(565 70) scale(.14)'}">${logo}</g></svg>`;
}

for (const vertical of [false, true]) for (let i = 0; i < 4; i++) {
  const png = new Resvg(scene(i, vertical), { fitTo: { mode: 'width', value: vertical ? 720 : 1280 } }).render().asPng();
  fs.writeFileSync(path.join(out, `${vertical ? 'v' : 'h'}${i}.png`), png);
}
console.log(`Rendered scene stills to ${out}`);
