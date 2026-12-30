import { parseCmsPayload } from "@/lib/cms";
import { cmsError, parsePositiveId, readJsonBody, revalidateCmsPublic } from "@/server/cms-http";
import { deleteCmsBlock, getCmsBlockType, updateCmsBlock } from "@/server/repo/cms";
import { requireSiteAdmin } from "@/server/session";

export const dynamic = "force-dynamic";

export async function PATCH(
  request: Request,
  { params }: { params: Promise<{ id: string }> },
) {
  const check = await requireSiteAdmin();
  if (!check.ok) return check.response;

  const id = parsePositiveId((await params).id);
  if (!id) return Response.json({ error: "Bloc invalide." }, { status: 400 });

  const body = await readJsonBody(request);
  if (!body) return Response.json({ error: "Requête illisible." }, { status: 400 });

  try {
    const type = await getCmsBlockType(id);
    if (!type) return Response.json({ error: "Bloc introuvable." }, { status: 404 });
    const parsed = parseCmsPayload(type, body.payload ?? body);
    if (!parsed.ok) return Response.json({ error: parsed.error }, { status: 400 });
    const block = await updateCmsBlock(id, parsed.payload);
    if (!block) return Response.json({ error: "Bloc introuvable." }, { status: 404 });
    revalidateCmsPublic();
    return Response.json({ block });
  } catch (error) {
    return cmsError(error, "Mise à jour du bloc impossible.");
  }
}

export async function DELETE(
  _request: Request,
  { params }: { params: Promise<{ id: string }> },
) {
  const check = await requireSiteAdmin();
  if (!check.ok) return check.response;

  const id = parsePositiveId((await params).id);
  if (!id) return Response.json({ error: "Bloc invalide." }, { status: 400 });

  try {
    const deleted = await deleteCmsBlock(id);
    if (!deleted) return Response.json({ error: "Bloc introuvable." }, { status: 404 });
    revalidateCmsPublic();
    return Response.json({ ok: true });
  } catch (error) {
    return cmsError(error, "Suppression du bloc impossible.");
  }
}
