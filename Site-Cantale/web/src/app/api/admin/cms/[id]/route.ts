import { CMS_TITLE_MAX } from "@/lib/cms";
import { cmsError, parsePositiveId, readJsonBody, revalidateCmsPublic } from "@/server/cms-http";
import { deleteCmsSection, updateCmsSection } from "@/server/repo/cms";
import { requireSiteAdmin } from "@/server/session";

export const dynamic = "force-dynamic";

export async function PATCH(
  request: Request,
  { params }: { params: Promise<{ id: string }> },
) {
  const check = await requireSiteAdmin();
  if (!check.ok) return check.response;

  const id = parsePositiveId((await params).id);
  if (!id) return Response.json({ error: "Rubrique invalide." }, { status: 400 });

  const body = await readJsonBody(request);
  if (!body) return Response.json({ error: "Requête illisible." }, { status: 400 });

  const patch: { title?: string; published?: boolean; showOnHome?: boolean } = {};
  if (body.title !== undefined) {
    if (typeof body.title !== "string" || !body.title.trim()) {
      return Response.json({ error: "Titre de rubrique requis." }, { status: 400 });
    }
    if (body.title.trim().length > CMS_TITLE_MAX) {
      return Response.json({ error: `Titre trop long (${CMS_TITLE_MAX} caractères).` }, { status: 400 });
    }
    patch.title = body.title.trim();
  }
  if (body.published !== undefined) {
    if (typeof body.published !== "boolean") {
      return Response.json({ error: "published doit être un booléen." }, { status: 400 });
    }
    patch.published = body.published;
  }
  if (body.showOnHome !== undefined) {
    if (typeof body.showOnHome !== "boolean") {
      return Response.json({ error: "showOnHome doit être un booléen." }, { status: 400 });
    }
    patch.showOnHome = body.showOnHome;
  }
  if (patch.title === undefined && patch.published === undefined && patch.showOnHome === undefined) {
    return Response.json({ error: "Aucun champ à mettre à jour." }, { status: 400 });
  }

  try {
    const section = await updateCmsSection(id, patch);
    if (!section) return Response.json({ error: "Rubrique introuvable." }, { status: 404 });
    revalidateCmsPublic();
    return Response.json({ section });
  } catch (error) {
    return cmsError(error, "Mise à jour impossible.");
  }
}

export async function DELETE(
  _request: Request,
  { params }: { params: Promise<{ id: string }> },
) {
  const check = await requireSiteAdmin();
  if (!check.ok) return check.response;

  const id = parsePositiveId((await params).id);
  if (!id) return Response.json({ error: "Rubrique invalide." }, { status: 400 });

  try {
    const deleted = await deleteCmsSection(id);
    if (!deleted) return Response.json({ error: "Rubrique introuvable." }, { status: 404 });
    revalidateCmsPublic();
    return Response.json({ ok: true });
  } catch (error) {
    return cmsError(error, "Suppression impossible.");
  }
}
