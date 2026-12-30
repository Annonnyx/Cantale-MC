import { CMS_TITLE_MAX } from "@/lib/cms";
import { cmsError, readJsonBody, revalidateCmsPublic } from "@/server/cms-http";
import { createCmsSection, listCmsSectionsForAdmin } from "@/server/repo/cms";
import { requireSiteAdmin } from "@/server/session";

export const dynamic = "force-dynamic";

export async function GET() {
  const check = await requireSiteAdmin();
  if (!check.ok) return check.response;

  try {
    const sections = await listCmsSectionsForAdmin();
    return Response.json({ sections }, { headers: { "Cache-Control": "no-store" } });
  } catch (error) {
    return cmsError(error, "CMS indisponible.");
  }
}

export async function POST(request: Request) {
  const check = await requireSiteAdmin();
  if (!check.ok) return check.response;

  const body = await readJsonBody(request);
  if (!body) return Response.json({ error: "Requête illisible." }, { status: 400 });

  const title = typeof body.title === "string" ? body.title.trim() : "";
  if (!title) return Response.json({ error: "Titre de rubrique requis." }, { status: 400 });
  if (title.length > CMS_TITLE_MAX) {
    return Response.json({ error: `Titre trop long (${CMS_TITLE_MAX} caractères).` }, { status: 400 });
  }
  const showOnHome = body.showOnHome === undefined ? true : body.showOnHome === true;

  try {
    const section = await createCmsSection({
      title,
      showOnHome,
      createdBy: check.user.discordUser?.id ?? null,
    });
    revalidateCmsPublic();
    return Response.json({ section }, { status: 201 });
  } catch (error) {
    return cmsError(error, "Création de rubrique impossible.");
  }
}
