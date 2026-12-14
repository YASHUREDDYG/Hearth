import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';
import { Resvg } from '@resvg/resvg-js';

const root = path.dirname(fileURLToPath(import.meta.url));
const out = path.join(root, 'abstract-frames');
fs.mkdirSync(out, { recursive: true });
const logo = fs.readFileSync(path.resolve(root, '../../docs/hearth-logo.svg'), 'utf8')
  .replace(/<\?xml[^>]*>/g, '').replace(/<svg[^>]*>/, '').replace(/<\/svg>/, '');
const clamp = n => Math.max(0, Math.min(1, n));
const smooth = n => { n = clamp(n); return n * n * (3 - 2 * n); };
const mix = (a, b, p) => a + (b - a) * p;
const text = (x, y, value, cls, anchor = '') => `<text x="${x}" y="${y}" class="${cls}" text-anchor="${anchor}">${value}</text>`;
const esc = s => s.replaceAll('&','&amp;').replaceAll('<','&lt;').replaceAll('>','&gt;');

function frameSvg(i) {
  const t = i / 899, W = 1280, H = 720;
  const s1 = smooth((t - 0.00) / .16), s2 = smooth((t - .13) / .18), s3 = smooth((t - .30) / .18);
  const s4 = smooth((t - .48) / .20), s5 = smooth((t - .69) / .18), s6 = smooth((t - .83) / .14);
  const scene = t < .16 ? 0 : t < .32 ? 1 : t < .50 ? 2 : t < .70 ? 3 : t < .84 ? 4 : 5;
  const bg = '#FBF8F3', graphite = '#282522', coral = '#C96442', amber = '#D99B58', sage = '#6B9679';
  const pulse = 1 + Math.sin(t * 40) * .025;
  const dot = (x,y,r,c,o=1) => `<circle cx="${x}" cy="${y}" r="${r}" fill="${c}" opacity="${o}"/>`;
  const line = (x1,y1,x2,y2,c,o=1,w=2) => `<path d="M${x1} ${y1} L${x2} ${y2}" stroke="${c}" stroke-width="${w}" opacity="${o}" fill="none" stroke-linecap="round"/>`;
  let art = '';
  if (scene === 0) {
    const x = 260 + s1 * 370, y = 360 + Math.sin(t * 8) * 3;
    art = `${text(82,150,'THE FIRST STEP','eyebrow')}${text(82,230,'Every idea','hero')}${text(82,298,'starts small.','hero')}${text(82,360,'A thought becomes a project when it has a place to grow.','body')}
      <g transform="translate(${x} ${y}) scale(${.7 + s1*.3})"><ellipse cx="0" cy="125" rx="210" ry="22" fill="#E9DED4"/><rect x="-180" y="-115" width="360" height="240" rx="18" fill="#F4E8DE" stroke="#D9C9BE" stroke-width="3"/><path d="M-130 -70 Q0 -140 130 -70" fill="none" stroke="${coral}" stroke-width="4"/><path d="M-110 -10 H105 M-110 35 H70" stroke="#AC9A8A" stroke-width="5" stroke-linecap="round"/><circle cx="-125" cy="-70" r="9" fill="${amber}"/></g>`;
  } else if (scene === 1) {
    const drift = Math.sin(t * 9) * 14;
    art = `${text(640,125,'THE IDEA IS READY','eyebrow','middle')}${text(640,210,'Student project.','hero','middle')}${text(640,276,'First product.','hero','middle')}${text(640,342,'More ambition than infrastructure.','body','middle')}
      <g opacity="${s2}">${[0,1,2,3].map((n)=>{const x=180+n*250+drift*(n%2?1:-1), y=500+Math.sin(t*12+n)*24; return `<path d="M${x-50} ${y} L${x+50} ${y-28} L${x+20} ${y+34} Z" fill="${n%2?amber:coral}" opacity=".82" transform="rotate(${n*8} ${x} ${y})"/>`;}).join('')}${dot(1120,150,76,'#E5D7CD',.65)}${dot(1120,150,50,'#EDE3DB',.8)}${dot(1120,150,27,amber,.9)}${text(1120,270,'far away','small','middle')}</g>`;
  } else if (scene === 2) {
    const phone = 640, py = 240 - s3 * 24;
    art = `${text(640,130,'LOOK CLOSER','eyebrow','middle')}${text(640,205,'The answer may already','title','middle')}${text(640,255,'be on your desk.','title','middle')}
      <g transform="translate(${phone} ${py}) scale(${.92+s3*.08})"><ellipse cx="0" cy="275" rx="190" ry="20" fill="#E9DED4"/><rect x="-135" y="-210" width="270" height="430" rx="34" fill="${graphite}"/><rect x="-119" y="-192" width="238" height="394" rx="25" fill="#F9F2EB"/><rect x="-48" y="-177" width="96" height="12" rx="6" fill="${graphite}"/><g transform="translate(-34 -90) scale(.27)" opacity="${s3}">${logo}</g><circle cx="0" cy="45" r="44" fill="${coral}" opacity="${s3*.9}"/><path d="M-22 45 H22 M0 23 V67" stroke="#FFF9F4" stroke-width="7" stroke-linecap="round" opacity="${s3}"/></g>`;
  } else if (scene === 3) {
    const cx = 640, cy = 370;
    const nodes = [0,1,2,3,4].map(n=>{const a=t*5+n*1.256, r=190+Math.sin(t*8+n)*8; return {x:cx+Math.cos(a)*r,y:cy+Math.sin(a)*r};});
    art = `${text(640,105,'HEARTH','eyebrow','middle')}${text(640,166,'One phone.','hero','middle')}${text(640,230,'One local node.','hero','middle')}${text(640,280,'A calm place for your project to grow.','body','middle')}
      <g opacity="${s4}">${nodes.map(n=>line(cx,cy,n.x,n.y,coral,.35,2)).join('')}${nodes.map(n=>dot(n.x,n.y,9,amber,.9)).join('')}<circle cx="${cx}" cy="${cy}" r="120" fill="#F5E5DC" stroke="${coral}" stroke-width="3"/><path d="M${cx-38} ${cy+5} L${cx} ${cy-34} L${cx+38} ${cy+5} V${cy+56} H${cx-38} Z" fill="${coral}" opacity=".92"/><rect x="${cx-14}" y="${cy+23}" width="28" height="33" rx="5" fill="#FFF9F4"/>${dot(cx,cy-58,8,amber)}</g>`;
  } else if (scene === 4) {
    art = `${text(640,126,'LOCAL BY DEFAULT','eyebrow','middle')}${text(640,202,'Your data stays near.','title','middle')}${text(640,255,'Your project keeps moving.','title','middle')}
      <g opacity="${s5}"><circle cx="640" cy="430" r="180" fill="#F4E9E1" stroke="#D9C9BE" stroke-width="3" stroke-dasharray="5 13"/><ellipse cx="640" cy="425" rx="84" ry="25" fill="${coral}"/><rect x="556" y="425" width="168" height="100" fill="#D87551"/><ellipse cx="640" cy="525" rx="84" ry="25" fill="#B95A3C"/><ellipse cx="640" cy="425" rx="84" ry="25" fill="#E68766"/><path d="M520 430 Q440 350 500 280 M760 430 Q840 350 780 280" fill="none" stroke="${sage}" stroke-width="5" stroke-linecap="round" opacity=".8"/>${dot(500,280,13,sage)}${dot(780,280,13,sage)}${dot(640,425,12,amber)}</g>`;
  } else {
    art = `<g opacity="${s6}"><g transform="translate(570 95) scale(.48)">${logo}</g>${text(640,365,'Give your old phone','hero','middle')}${text(640,430,'a new home.','hero','middle')}${text(640,500,'Hearth','eyebrow','middle')}<rect x="450" y="548" width="380" height="54" rx="27" fill="${coral}"/><text x="640" y="582" class="button" text-anchor="middle">Explore the project</text></g>`;
  }
  return `<svg xmlns="http://www.w3.org/2000/svg" width="${W}" height="${H}" viewBox="0 0 ${W} ${H}"><defs><linearGradient id="wash" x1="0" y1="0" x2="1" y2="1"><stop stop-color="${bg}"/><stop offset="1" stop-color="#F5EAE2"/></linearGradient><filter id="soft"><feGaussianBlur stdDeviation="24"/></filter></defs><rect width="${W}" height="${H}" fill="url(#wash)"/><circle cx="180" cy="110" r="180" fill="#E79B7D" opacity=".10" filter="url(#soft)"/><circle cx="1100" cy="610" r="230" fill="#D99B58" opacity=".08" filter="url(#soft)"/><text x="54" y="52" class="brand">H E A R T H</text><text x="1225" y="52" class="micro" text-anchor="end">LOCAL / PRIVATE</text>${art}<style>.brand{font:700 17px Arial,sans-serif;letter-spacing:6px;fill:${graphite}}.micro{font:600 11px Arial,sans-serif;letter-spacing:2px;fill:#8B7A6E}.eyebrow{font:700 14px Arial,sans-serif;letter-spacing:4px;fill:${coral}}.hero{font:700 64px Georgia,serif;fill:${graphite}}.title{font:700 48px Georgia,serif;fill:${graphite}}.body{font:400 22px Arial,sans-serif;fill:#75675E}.small{font:400 16px Arial,sans-serif;fill:#8B7A6E}.button{font:700 16px Arial,sans-serif;fill:#FFF9F4}</style></svg>`;
}

for (let i=0;i<900;i++) fs.writeFileSync(path.join(out,`frame-${String(i).padStart(4,'0')}.png`),new Resvg(frameSvg(i),{fitTo:{mode:'width',value:1280}}).render().asPng());
console.log('Rendered 900 abstract Hearth frames.');
