import { revalidatePath, revalidateTag } from "next/cache";
import { CMS_CACHE_TAG } from "@/server/repo/cms";

export async function readJsonBody(request: Request): Promise<Record<string, unknown> | null> {
  try {
    const body = (await request.json()) as unknown;
    if (!body || typeof body !== "object" || Array.isArray(body)) return null;
    return body as Record<string, unknown>;
  } catch {
    return null;
  }
}

export function parsePositiveId(raw: string): number | null {
  const id = Number.parseInt(raw, 10);
  if (!Number.isInteger(id) || id <= 0) return null;
  return id;
}

export function revalidateCmsPublic(): void {
  revalidateTag(CMS_CACHE_TAG, "max");
  revalidatePath("/");
  revalidatePath("/actualites");
}

export function cmsError(error: unknown, fallback: string): Response {
  const message = error instanceof Error ? error.message : fallback;
  const status = /Maximum /.test(message) ? 400 : 503;
  if (status === 503) console.error("[cms]", error);
  return Response.json({ error: status === 400 ? message : fallback }, { status });
}
