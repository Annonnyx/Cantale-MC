import { cmsError, readJsonBody, revalidateCmsPublic } from "@/server/cms-http";
import { listCmsSectionsForAdmin, reorderCmsBlocks } from "@/server/repo/cms";
import { requireSiteAdmin } from "@/server/session";

export const dynamic = "force-dynamic";

export async function POST(request: Request) {
  const check = await requireSiteAdmin();
  if (!check.ok) return check.response;

  const body = await readJsonBody(request);
  if (!body) return Response.json({ error: "Requête illisible." }, { status: 400 });
  const sectionId = Number(body.sectionId);
  if (!Number.isInteger(sectionId) || sectionId <= 0) {
    return Response.json({ error: "Rubrique invalide." }, { status: 400 });
  }
  if (!Array.isArray(body.ids) || body.ids.some((id) => !Number.isInteger(id) || Number(id) <= 0)) {
    return Response.json({ error: "Liste d'identifiants requise." }, { status: 400 });
  }
  const ids = body.ids.map((id) => Number(id));

  try {
    const sections = await listCmsSectionsForAdmin();
    const section = sections.find((item) => item.id === sectionId);
    if (!section) return Response.json({ error: "Rubrique introuvable." }, { status: 404 });
    const known = new Set(section.blocks.map((block) => block.id));
    if (ids.length !== known.size || ids.some((id) => !known.has(id))) {
      return Response.json({ error: "Ordre incomplet ou bloc inconnu." }, { status: 400 });
    }
    await reorderCmsBlocks(sectionId, ids);
    revalidateCmsPublic();
    const next = await listCmsSectionsForAdmin();
    return Response.json({ sections: next });
  } catch (error) {
    return cmsError(error, "Réordonnancement impossible.");
  }
}
