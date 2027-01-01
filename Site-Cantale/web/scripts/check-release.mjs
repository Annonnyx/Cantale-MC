/** Contrôles publics de la version S1. Requêtes GET uniquement, sans cookies. */
import assert from "node:assert/strict";
import { readFile } from "node:fs/promises";

const base = new URL(process.argv[2] ?? "http://127.0.0.1:3020");
const build = (process.argv[3] ?? await readFile(".next/BUILD_ID", "utf8")).trim();
assert.match(build, /^[a-zA-Z0-9_-]+$/);
let count = 0;
async function get(path, expected = [200]) {
  const res = await fetch(new URL(path, base), {
    redirect: "manual",
    signal: AbortSignal.timeout(15000),
  });
  assert(expected.includes(res.status), path + " HTTP " + res.status);
  count++;
  return res;
}

for (const path of [
  "/", "/discord", "/actualites", "/newsletter", "/wiki", "/wiki/items", "/wiki/saison/mondes",
  "/items/pickantaxe-fer", "/a-propos", "/boutique", "/connexion", "/vote", "/classements", "/carte",
]) {
  const html = await (await get(path)).text();
  assert(html.includes(build), path + " ne correspond pas au build attendu");
  assert(!html.includes("NEXT_HTTP_ERROR_FALLBACK"), path);
  if (path === "/") {
    for (const href of ["/actualites", "/newsletter", "/discord", "/wiki"]) {
      assert(html.includes('href="' + href + '"'), "Lien absent " + href);
    }
    const chunk = html.match(/src="(\/_next\/static\/[^"?]+\.js)/)?.[1];
    assert(chunk);
    await (await get(chunk)).arrayBuffer();
  }
  if (path === "/wiki") assert(html.includes('href="/wiki/items"'), "Lien vers les items absent");
  if (path === "/wiki/items") assert(html.includes("/guide/"), "Guide illustré absent");
}

for (const path of ["/icons/cantale-512.png", "/guide/cantaxe_iron.png", "/guide/statio_lytras.png"]) {
  const res = await get(path);
  assert.match(res.headers.get("content-type") ?? "", /^image\/png/);
  assert((await res.arrayBuffer()).byteLength > 0);
}
const items = await get("/items", [308]);
assert.equal(new URL(items.headers.get("location"), base).pathname, "/wiki/items");
const sitemap = await (await get("/sitemap.xml")).text();
for (const path of ["/newsletter", "/actualites", "/discord", "/wiki/items"]) {
  assert.equal(sitemap.split(path + "</loc>").length, 2, "Sitemap " + path);
}
for (const path of ["/api/admin/cms", "/api/admin/newsletter", "/api/admin/status"]) {
  await (await get(path, [401])).text();
}
const roulette = await (await get("/api/shop/roulette")).json();
assert.equal(roulette.linked, false);
assert(roulette.table.length > 0);
const status = await get("/api/server/status", [200, 503]);
const { state } = await status.json();
assert(["offline", "unreachable", "open"].includes(state));
assert.equal(status.status, state === "open" ? 200 : 503);
console.log(count + " contrôles réussis, build " + build + ", jeu " + state);
