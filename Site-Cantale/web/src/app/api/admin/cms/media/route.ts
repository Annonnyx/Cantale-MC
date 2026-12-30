import {
  CMS_IMAGE_MAX_BYTES,
  CMS_IMAGE_MIMES,
  CMS_VIDEO_MAX_BYTES,
  CMS_VIDEO_MIMES,
  sniffMediaMime,
} from "@/lib/cms";
import { cmsError } from "@/server/cms-http";
import { insertCmsMedia } from "@/server/repo/cms";
import { requireSiteAdmin } from "@/server/session";

export const dynamic = "force-dynamic";

export async function POST(request: Request) {
  const check = await requireSiteAdmin();
  if (!check.ok) return check.response;

  let form: FormData;
  try {
    form = await request.formData();
  } catch {
    return Response.json({ error: "Fichier illisible." }, { status: 400 });
  }

  const file = form.get("file");
  if (!(file instanceof File)) {
    return Response.json({ error: "Fichier requis." }, { status: 400 });
  }

  const bytes = Buffer.from(await file.arrayBuffer());
  const sniffed = sniffMediaMime(bytes);
  if (!sniffed) {
    return Response.json(
      { error: "Format non reconnu. Images JPEG/PNG/WebP/GIF, vidéos MP4/WebM." },
      { status: 400 },
    );
  }

  const isImage = (CMS_IMAGE_MIMES as readonly string[]).includes(sniffed);
  const isVideo = (CMS_VIDEO_MIMES as readonly string[]).includes(sniffed);
  if (!isImage && !isVideo) {
    return Response.json({ error: "Type de fichier refusé." }, { status: 400 });
  }
  const max = isImage ? CMS_IMAGE_MAX_BYTES : CMS_VIDEO_MAX_BYTES;
  if (bytes.length > max) {
    return Response.json(
      {
        error: isImage
          ? "Image trop lourde (max 1,5 Mo). Utilise une URL publique sinon."
          : "Vidéo trop lourde (max 2 Mo). Colle un lien YouTube, Vimeo ou un MP4 hébergé.",
      },
      { status: 400 },
    );
  }

  try {
    const media = await insertCmsMedia({
      mime: sniffed,
      filename: file.name || (isImage ? "image" : "video"),
      bytes,
      createdBy: check.user.discordUser?.id ?? null,
    });
    return Response.json({ media }, { status: 201 });
  } catch (error) {
    return cmsError(error, "Upload impossible.");
  }
}
