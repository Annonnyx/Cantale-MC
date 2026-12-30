import { isCmsBlockType, parseCmsPayload } from "@/lib/cms";
import { cmsError, parsePositiveId, readJsonBody, revalidateCmsPublic } from "@/server/cms-http";
import { createCmsBlock } from "@/server/repo/cms";
import { requireSiteAdmin } from "@/server/session";

export const dynamic = "force-dynamic";

export async function POST(
  request: Request,
  { params }: { params: Promise<{ id: string }> },
) {
  const check = await requireSiteAdmin();
  if (!check.ok) return check.response;

  const sectionId = parsePositiveId((await params).id);
  if (!sectionId) return Response.json({ error: "Rubrique invalide." }, { status: 400 });

  const body = await readJsonBody(request);
  if (!body) return Response.json({ error: "Requête illisible." }, { status: 400 });
  if (!isCmsBlockType(body.type)) {
    return Response.json({ error: "Type de bloc inconnu." }, { status: 400 });
  }
  const parsed = parseCmsPayload(body.type, body.payload ?? body);
  if (!parsed.ok) return Response.json({ error: parsed.error }, { status: 400 });

  try {
    const block = await createCmsBlock({
      sectionId,
      type: body.type,
      payload: parsed.payload,
    });
    revalidateCmsPublic();
    return Response.json({ block }, { status: 201 });
  } catch (error) {
    const message = error instanceof Error ? error.message : "";
    if (message === "Rubrique introuvable.") {
      return Response.json({ error: message }, { status: 404 });
    }
    return cmsError(error, "Ajout de bloc impossible.");
  }
}
