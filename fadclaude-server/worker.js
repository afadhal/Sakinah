// FadClaude shared server (optional) – a Cloudflare Worker that lets everyone with Sakinah use FadClaude
// without their own API key. The Anthropic key lives only in Cloudflare as a secret (ANTHROPIC_API_KEY).
// Deploy: Cloudflare dashboard › Workers & Pages › Create › Hello World › Edit code › paste this file › Deploy.
// Then Settings › Variables and secrets › add secret ANTHROPIC_API_KEY. Put the worker URL in config.json ("proxy").
const ALLOWED = ['https://afadhal.github.io', 'null']; // 'null' = the Android app's offline copy
const MODEL = 'claude-sonnet-5-5';
const PER_MINUTE = 6; // per visitor
const hits = new Map();
export default {
  async fetch(req, env) {
    const origin = req.headers.get('Origin') || 'null';
    const cors = { 'Access-Control-Allow-Origin': ALLOWED.includes(origin) ? origin : ALLOWED[0], 'Access-Control-Allow-Methods': 'POST, OPTIONS', 'Access-Control-Allow-Headers': 'content-type', 'Vary': 'Origin' };
    if (req.method === 'OPTIONS') return new Response(null, { headers: cors });
    if (req.method !== 'POST' || !ALLOWED.includes(origin)) return new Response('Not allowed', { status: 403, headers: cors });
    const ip = req.headers.get('CF-Connecting-IP') || 'x', now = Date.now(), list = (hits.get(ip) || []).filter(t => now - t < 60000);
    if (list.length >= PER_MINUTE) return new Response(JSON.stringify({ error: { message: 'Too many questions, wait a minute.' } }), { status: 429, headers: { ...cors, 'content-type': 'application/json' } });
    list.push(now); hits.set(ip, list);
    let body; try { body = await req.json(); } catch (e) { return new Response('Bad request', { status: 400, headers: cors }); }
    const messages = (body.messages || []).slice(-7).map(m => ({ role: m.role === 'assistant' ? 'assistant' : 'user', content: String(m.content).slice(0, 4000) }));
    const r = await fetch('https://api.anthropic.com/v1/messages', {
      method: 'POST',
      headers: { 'x-api-key': env.ANTHROPIC_API_KEY, 'anthropic-version': '2023-06-01', 'content-type': 'application/json' },
      body: JSON.stringify({ model: MODEL, max_tokens: 2000, system: String(body.system || '').slice(0, 6000), messages }),
    });
    return new Response(r.body, { status: r.status, headers: { ...cors, 'content-type': 'application/json' } });
  },
};
