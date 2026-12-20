// Collects fresh news headlines for the app and writes news.json at the site root.
// Run by .github/workflows/news.yml every few hours. Only headlines, dates, the publisher's name and a link are kept;
// the app shows them as "news, verify on the official site", never as confirmed facts (except links on .gov.in / .nic.in).
import { readFileSync, writeFileSync, existsSync } from 'node:fs';

const OUT = new URL('../news.json', import.meta.url);
const gn = q => 'https://news.google.com/rss/search?q=' + encodeURIComponent(q) + '&hl=en-IN&gl=IN&ceid=IN:en';
const SOURCES = [
  { kind: 'exam', url: gn('"RRB NTPC" when:21d'), days: 30, must: /\b(RRB|NTPC|station master|railway recruitment)\b/i },
  { kind: 'exam', url: gn('"Station Master" railway exam when:21d'), days: 30, must: /\b(RRB|NTPC|station master|railway recruitment)\b/i },
  { kind: 'exam', url: gn('RRB exam date admit card result when:14d'), days: 21, must: /\bRRB\b/i },
  { kind: 'rail', url: gn('"Indian Railways" when:3d'), days: 5, must: /\b(rail|railways?|trains?|vande|station|locomotive|metro|bullet)\b/i },
  { kind: 'rail', url: gn('"Ministry of Railways" when:7d'), days: 7, must: /\b(rail|railways?|trains?|vande|station)\b/i }
];
const BLOCK = /\b(horoscope|cricket score|betting|casino|sex|murder|suicide|killed|dead body|rape)\b/i;
// "RRB" also means Regional Rural Banks (IBPS exams); railway sports teams are not exam news either
const NOT_RAILWAY_EXAM = /\b(IBPS|regional rural|gramin|banks?|bankers|SBI|NABARD|RBI)\b/i;
const SPORTS = /\b(basketball|basektball|hockey|kabaddi|football|volleyball|athletics|wrestling|boxing|c'ships|championships?|tournament|league)\b/i;

const ent = s => s.replace(/<!\[CDATA\[([\s\S]*?)\]\]>/g, '$1').replace(/&lt;/g, '<').replace(/&gt;/g, '>').replace(/&quot;/g, '"').replace(/&#39;|&apos;/g, "'").replace(/&#(\d+);/g, (_, n) => String.fromCharCode(+n)).replace(/&amp;/g, '&').replace(/<[^>]+>/g, '').replace(/\s+/g, ' ').trim();
const tag = (x, t) => { const m = x.match(new RegExp('<' + t + '(?:\\s[^>]*)?>([\\s\\S]*?)</' + t + '>', 'i')); return m ? ent(m[1]) : ''; };
const istDate = d => new Date(d.getTime() + 5.5 * 3600e3).toISOString().slice(0, 10);
const norm = t => t.toLowerCase().replace(/[^a-z0-9 ]+/g, ' ').replace(/\s+/g, ' ').trim();

export function parseRss(xml, src, now = new Date()) {
  const out = [];
  for (const it of xml.split(/<item[\s>]/i).slice(1)) {
    let title = tag(it, 'title'); const link = tag(it, 'link'); const pub = new Date(tag(it, 'pubDate'));
    const sm = it.match(/<source[^>]*url="([^"]+)"[^>]*>([\s\S]*?)<\/source>/i);
    const source = sm ? ent(sm[2]) : (title.match(/ - ([^-]+)$/) || [, ''])[1].trim();
    const srcUrl = sm ? sm[1] : '';
    if (source && title.endsWith(' - ' + source)) title = title.slice(0, -(source.length + 3)).trim();
    if (!title || !/^https:\/\//.test(link) || isNaN(pub)) continue;
    if (pub > new Date(now.getTime() + 36e5) || now - pub > src.days * 864e5) continue;
    if (!src.must.test(title) || BLOCK.test(title)) continue;
    if (src.kind === 'exam' && NOT_RAILWAY_EXAM.test(title)) continue;
    if (SPORTS.test(title)) continue;
    let official = false; try { official = /(^|\.)(gov|nic)\.in$/.test(new URL(srcUrl || link).hostname); } catch (e) { }
    out.push({ kind: src.kind, date: istDate(pub), t: pub.getTime(), title: title.slice(0, 220), source: (source || 'News').slice(0, 60), url: link.slice(0, 600), official });
  }
  return out;
}

async function get(url) {
  const ctl = new AbortController(); const tm = setTimeout(() => ctl.abort(), 20000);
  try { const r = await fetch(url, { signal: ctl.signal, headers: { 'user-agent': 'Mozilla/5.0 (compatible; StationMasterNewsBot/1.0)' } }); if (!r.ok) throw new Error('HTTP ' + r.status); return await r.text(); }
  finally { clearTimeout(tm); }
}

async function main() {
  const now = new Date(); let items = [], ok = 0;
  for (const s of SOURCES) {
    try { const got = parseRss(await get(s.url), s, now); items.push(...got); ok++; console.log(s.kind, got.length, 'from', s.url.slice(0, 90)); }
    catch (e) { console.log('skip', s.url.slice(0, 90), e.message); }
  }
  const seen = new Set(); items.sort((a, b) => b.t - a.t);
  items = items.filter(x => { const k = x.kind + '|' + norm(x.title).slice(0, 70); if (seen.has(k)) return false; seen.add(k); return true; });
  const exam = items.filter(x => x.kind === 'exam').slice(0, 25), rail = items.filter(x => x.kind === 'rail').slice(0, 20);
  const old = existsSync(OUT) ? JSON.parse(readFileSync(OUT, 'utf8')) : null;
  if (!ok || (!exam.length && !rail.length)) { console.log('Nothing fetched; keeping the old file.'); return; }
  const strip = a => a.map(({ t, ...x }) => x);
  const body = { exam: strip(exam), rail: strip(rail) };
  if (old && JSON.stringify({ exam: old.exam, rail: old.rail }) === JSON.stringify(body)) { console.log('No change.'); return; }
  writeFileSync(OUT, JSON.stringify({ updated: now.toISOString(), note: 'Headlines collected automatically. Verify on the official RRB website before acting.', ...body }, null, 1) + '\n');
  console.log('Wrote news.json:', exam.length, 'exam,', rail.length, 'rail');
}
if (process.argv[1] && import.meta.url.endsWith(process.argv[1].split('/').pop())) main().catch(e => { console.error(e); process.exit(1); });
