// Teste local do porteiro: banco D1 simulado e fetch do Gemini simulado. Rodar: node worker/ia.test.mjs
import assert from "node:assert/strict";
import w from "./ia.js";

const counts = new Map();
const DB = { prepare: (sql) => ({ bind: (dia, k) => ({
  first: async () => { const key = dia + k; counts.set(key, (counts.get(key) || 0) + 1); return { n: counts.get(key) }; },
  run: async () => ({}) }) }) };
const ctx = { waitUntil() {} };
const mk = (over = {}) => ({ DB, LIM_IP: "3", LIM_ALL: "5", GEMINI_API_KEY: "k", ...over });
const ok = { contents: [{ parts: [{ text: "oi" }] }], generationConfig: { responseMimeType: "application/json", temperature: 0.2 } };
const call = (env, body, { url = "https://x/?model=gemini-3.5-flash-lite", method = "POST", ip = "1.1.1.1" } = {}) =>
  w.fetch(new Request(url, { method, body: method === "POST" ? (typeof body === "string" ? body : JSON.stringify(body)) : undefined, headers: { "CF-Connecting-IP": ip } }), env, ctx);

let sent; globalThis.fetch = async (u, init) => { sent = { u, init }; return new Response('{"candidates":[]}', { status: globalThis.upstream ?? 200 }); };

assert.equal((await call(mk(), ok, { method: "GET" })).status, 405);
assert.equal((await call(mk(), ok, { url: "https://x/?model=../x" })).status, 400);
assert.equal((await call(mk(), "nao-json")).status, 400);
assert.equal((await call(mk(), { contents: [{ parts: [{ inline_data: { data: "AA" } }] }] })).status, 400);
assert.equal((await call(mk(), "x".repeat(200001))).status, 413);

// repassa só o permitido e esconde a chave do cliente
const r = await call(mk(), { ...ok, tools: [{ googleSearch: {} }], generationConfig: { temperature: 9, responseMimeType: "text/x", maxOutputTokens: 999999 } });
assert.equal(r.status, 200);
const out = JSON.parse(sent.init.body);
assert.deepEqual(Object.keys(out).sort(), ["contents", "generationConfig"]);
assert.equal(out.generationConfig.temperature, 2);
assert.equal(out.generationConfig.maxOutputTokens, 8192);
assert.equal(out.generationConfig.responseMimeType, undefined);
assert.equal(sent.init.headers["x-goog-api-key"], "k");
assert.match(sent.u, /models\/gemini-3\.5-flash-lite:generateContent$/);

// limite por IP (3): 1 já foi, mais 2 passam, o 4º é recusado e NÃO gasta o geral
counts.clear();
for (let i = 0; i < 3; i++) assert.equal((await call(mk(), ok)).status, 200);
assert.equal((await call(mk(), ok)).status, 429);
assert.equal([...counts].find(([k]) => k.endsWith("all"))[1], 3);

// limite geral (5): outros IPs consomem o que sobra
assert.equal((await call(mk(), ok, { ip: "2.2.2.2" })).status, 200);
assert.equal((await call(mk(), ok, { ip: "3.3.3.3" })).status, 200);
assert.equal((await call(mk(), ok, { ip: "4.4.4.4" })).status, 429);

// sem chave -> 503; chave do dono recusada pelo Gemini -> 503 (não vaza o erro)
counts.clear();
assert.equal((await call(mk({ LIM_ALL: "100", GEMINI_API_KEY: undefined }), ok)).status, 503);
for (const s of [400, 401, 403]) { globalThis.upstream = s; assert.equal((await call(mk({ LIM_ALL: "100" }), ok, { ip: "9." + s })).status, 503); }
globalThis.upstream = 429; assert.equal((await call(mk({ LIM_ALL: "100" }), ok, { ip: "9.9.9.9" })).status, 429); // limite do Gemini passa como está
globalThis.upstream = 404; assert.equal((await call(mk({ LIM_ALL: "100" }), ok, { ip: "9.9.9.8" })).status, 404);  // modelo sumiu: o app tenta o próximo
console.log("ok: porteiro passou em todos os testes");
