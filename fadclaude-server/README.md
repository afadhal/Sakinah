# FadClaude shared server (optional)

Without this, each person adds their own Anthropic API key in Sakinah › Settings › FadClaude.
With it, everyone who has Sakinah can use FadClaude and you pay one Anthropic bill.

1. Create a free account at cloudflare.com.
2. Workers & Pages › Create › Create Worker › name it `fadclaude` › Deploy › Edit code.
3. Replace the code with `worker.js` from this folder › Deploy.
4. Worker › Settings › Variables and secrets › Add › type **Secret**, name `ANTHROPIC_API_KEY`, value: your key from console.anthropic.com.
5. Copy the worker address (like `https://fadclaude.YOURNAME.workers.dev`) and put it in `config.json`:
   `{ "proxy": "https://fadclaude.YOURNAME.workers.dev" }`
6. In console.anthropic.com set a monthly spending limit.

Never put the API key itself in this repository: it is public.
