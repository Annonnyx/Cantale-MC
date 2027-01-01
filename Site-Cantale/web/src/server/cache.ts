import { unstable_cache } from "next/cache";
import { cache as reactCache } from "react";

/**
 * Le cache Next.js limite les lectures MySQL entre deux rendus de pages publiques.
 *
 * La fonction `fn` ne doit pas lire cookies/headers — uniquement des
 * arguments serialisables déjà inclus dans `keyParts`.
 */
export function cachedQuery<T>(
  keyParts: string[],
  ttlSeconds: number,
  fn: () => Promise<T>,
): Promise<T> {
  return unstable_cache(fn, keyParts, { revalidate: ttlSeconds })();
}

/**
 * Déduplique les lectures identiques dans un même rendu RSC
 * (ex. generateMetadata + page).
 */
export { reactCache };
