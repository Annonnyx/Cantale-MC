import { parsePositiveId } from "@/server/cms-http";
import { getCmsMedia } from "@/server/repo/cms";

export const dynamic = "force-dynamic";

export async function GET(
  _request: Request,
  { params }: { params: Promise<{ id: string }> },
) {
  const id = parsePositiveId((await params).id);
  if (!id) return new Response("Média introuvable.", { status: 404 });

  try {
    const media = await getCmsMedia(id);
    if (!media) return new Response("Média introuvable.", { status: 404 });
    return new Response(new Uint8Array(media.bytes), {
      headers: {
        "Content-Type": media.mime,
        "Content-Length": String(media.bytes.length),
        "Cache-Control": "public, max-age=86400, stale-while-revalidate=604800",
        "X-Content-Type-Options": "nosniff",
        "Content-Disposition": `inline; filename="${media.filename.replace(/["\\]/g, "")}"`,
      },
    });
  } catch (error) {
    console.error("[media]", error);
    return new Response("Média indisponible.", { status: 503 });
  }
}
