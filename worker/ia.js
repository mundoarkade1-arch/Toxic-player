// Porteiro da IA do Toxic Player: guarda a chave do Gemini (secret GEMINI_API_KEY) e limita o uso por dia.
// Só repassa TEXTO ao Gemini (nada de ferramentas, imagens ou arquivos). D1 "uso" (dia, k, n) conta os pedidos.
const J = (o, s) => new Response(JSON.stringify(o), { status: s, headers: { "content-type": "application/json" } });

export default {
  async fetch(req, env, ctx) {
    if (req.method !== "POST") return J({ error: "use POST" }, 405);
    const model = new URL(req.url).searchParams.get("model") || "";
    if (!/^gemini-[a-z0-9.-]{1,40}$/.test(model)) return J({ error: "modelo invalido" }, 400);
    const raw = await req.text();
    if (raw.length > 200000) return J({ error: "pedido grande demais" }, 413);
    let b;
    try { b = JSON.parse(raw); } catch { return J({ error: "json invalido" }, 400); }
    const ok = Array.isArray(b.contents) && b.contents.length > 0 && b.contents.every(
      c => c && Array.isArray(c.parts) && c.parts.every(p => p && typeof p.text === "string"));
    if (!ok) return J({ error: "corpo invalido" }, 400);
    const g = b.generationConfig || {};
    const body = JSON.stringify({
      contents: b.contents.map(c => ({ parts: c.parts.map(p => ({ text: p.text })) })),
      generationConfig: {
        responseMimeType: g.responseMimeType === "application/json" ? "application/json" : undefined,
        temperature: typeof g.temperature === "number" ? Math.min(Math.max(g.temperature, 0), 2) : undefined,
        maxOutputTokens: 8192,
      },
    });

    // limite por dia: por aparelho (IP) e geral. Pedido recusado por IP nao gasta o limite geral.
    const dia = new Date().toISOString().slice(0, 10);
    const up = k => env.DB.prepare("INSERT INTO uso (dia, k, n) VALUES (?1, ?2, 1) ON CONFLICT (dia, k) DO UPDATE SET n = n + 1 RETURNING n").bind(dia, k);
    const ip = req.headers.get("CF-Connecting-IP") || "?";
    const mine = (await up("ip:" + ip).first()).n;
    if (mine > Number(env.LIM_IP)) return J({ error: "limite diario" }, 429);
    const all = (await up("all").first()).n;
    if (all > Number(env.LIM_ALL)) return J({ error: "limite diario geral" }, 429);
    if (Math.random() < 0.02) ctx.waitUntil(env.DB.prepare("DELETE FROM uso WHERE dia < ?1").bind(dia).run());

    if (!env.GEMINI_API_KEY) return J({ error: "ia sem chave" }, 503);
    const r = await fetch("https://generativelanguage.googleapis.com/v1beta/models/" + model + ":generateContent", {
      method: "POST", headers: { "content-type": "application/json", "x-goog-api-key": env.GEMINI_API_KEY }, body,
    });
    // problema com a chave do dono nao e culpa de quem usa o app: vira "fora do ar"
    if (r.status === 400 || r.status === 401 || r.status === 403) return J({ error: "ia indisponivel" }, 503);
    return new Response(r.body, { status: r.status, headers: { "content-type": "application/json" } });
  },
};
