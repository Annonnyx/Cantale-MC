/**
 * Limitation en mémoire par clé (IP, Discord ID…). Suffisant pour un process
 * Next unique (`cantale-web`). Les compteurs newsletter d'envoi admin vivent
 * aussi en base pour survivre à un redémarrage.
 */

type Bucket = { hits: number[] };

const buckets = new Map<string, Bucket>();

export function clientIp(request: Request): string {
  const forwarded = request.headers.get("x-forwarded-for");
  if (forwarded) return forwarded.split(",")[0]?.trim() || "unknown";
  return request.headers.get("x-real-ip")?.trim() ?? "unknown";
}

export function isRateLimited(key: string, windowMs: number, max: number): boolean {
  const now = Date.now();
  const current = buckets.get(key) ?? { hits: [] };
  const hits = current.hits.filter((t) => now - t < windowMs);
  if (hits.length >= max) {
    buckets.set(key, { hits });
    return true;
  }
  hits.push(now);
  buckets.set(key, { hits });
  if (buckets.size > 8000) {
    for (const [entryKey, bucket] of buckets) {
      if (bucket.hits.every((t) => now - t >= windowMs)) buckets.delete(entryKey);
    }
  }
  return false;
}
