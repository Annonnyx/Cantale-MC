import { cmsError, readJsonBody, revalidateCmsPublic } from "@/server/cms-http";
import { listCmsSectionsForAdmin, reorderCmsSections } from "@/server/repo/cms";
import { requireSiteAdmin } from "@/server/session";

export const dynamic = "force-dynamic";

export async function POST(request: Request) {
  const check = await requireSiteAdmin();
  if (!check.ok) return check.response;

  const body = await readJsonBody(request);
  if (!body) return Response.json({ error: "Requête illisible." }, { status: 400 });
  if (!Array.isArray(body.ids) || body.ids.some((id) => !Number.isInteger(id) || Number(id) <= 0)) {
    return Response.json({ error: "Liste d'identifiants requise." }, { status: 400 });
  }
  const ids = body.ids.map((id) => Number(id));

  try {
    const existing = await listCmsSectionsForAdmin();
    const known = new Set(existing.map((section) => section.id));
    if (ids.length !== known.size || ids.some((id) => !known.has(id))) {
      return Response.json({ error: "Ordre incomplet ou rubrique inconnue." }, { status: 400 });
    }
    await reorderCmsSections(ids);
    revalidateCmsPublic();
    const sections = await listCmsSectionsForAdmin();
    return Response.json({ sections });
  } catch (error) {
    return cmsError(error, "Réordonnancement impossible.");
  }
}
