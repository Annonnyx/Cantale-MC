/**
 * CMS vitrine : types, limites et validation partagés admin / public.
 * Le HTML n'est jamais stocké — le rendu échappe le texte.
 */

export const CMS_BLOCK_TYPES = ["text", "image", "video", "link", "announcement"] as const;
export type CmsBlockType = (typeof CMS_BLOCK_TYPES)[number];

export const CMS_TITLE_MAX = 180;
export const CMS_TEXT_MAX = 8_000;
export const CMS_ANNOUNCEMENT_MAX = 2_000;
export const CMS_LABEL_MAX = 80;
export const CMS_ALT_MAX = 180;
export const CMS_CAPTION_MAX = 280;
export const CMS_URL_MAX = 1_000;
export const CMS_SECTIONS_MAX = 40;
export const CMS_BLOCKS_PER_SECTION_MAX = 30;
export const CMS_IMAGE_MAX_BYTES = 1_500_000;
export const CMS_VIDEO_MAX_BYTES = 2_000_000;

export const CMS_IMAGE_MIMES = ["image/jpeg", "image/png", "image/webp", "image/gif"] as const;
export const CMS_VIDEO_MIMES = ["video/mp4", "video/webm"] as const;

export type CmsTextPayload = { body: string };
export type CmsImagePayload = { src: string; alt: string; caption: string };
export type CmsVideoPayload = { url: string; title: string; caption: string };
export type CmsLinkPayload = {
  href: string;
  label: string;
  style: "button" | "link";
};
export type CmsAnnouncementPayload = {
  title: string;
  body: string;
  tone: "info" | "alert";
};

export type CmsBlockPayload =
  | CmsTextPayload
  | CmsImagePayload
  | CmsVideoPayload
  | CmsLinkPayload
  | CmsAnnouncementPayload;

export type CmsBlock = {
  id: number;
  sectionId: number;
  type: CmsBlockType;
  sortOrder: number;
  payload: CmsBlockPayload;
};

export type CmsSection = {
  id: number;
  title: string;
  slug: string;
  published: boolean;
  showOnHome: boolean;
  sortOrder: number;
  createdAt: number;
  updatedAt: number;
  blocks: CmsBlock[];
};

export type CmsVideoEmbed =
  | { kind: "youtube"; embedUrl: string; watchUrl: string }
  | { kind: "vimeo"; embedUrl: string; watchUrl: string }
  | { kind: "file"; src: string };

const YOUTUBE_ID = /^[A-Za-z0-9_-]{11}$/;
const VIMEO_ID = /^[0-9]{6,12}$/;

export function isCmsBlockType(value: unknown): value is CmsBlockType {
  return typeof value === "string" && (CMS_BLOCK_TYPES as readonly string[]).includes(value);
}

export function slugifyCmsTitle(title: string): string {
  const slug = title
    .normalize("NFD")
    .replace(/[\u0300-\u036f]/g, "")
    .toLowerCase()
    .replace(/[^a-z0-9]+/g, "-")
    .replace(/^-+|-+$/g, "")
    .slice(0, 80);
  return slug || "rubrique";
}

function trimTo(value: unknown, max: number): string {
  if (typeof value !== "string") return "";
  return value.replace(/\r\n/g, "\n").trim().slice(0, max);
}

function isPrivateHost(hostname: string): boolean {
  const host = hostname.toLowerCase();
  if (host === "localhost" || host.endsWith(".localhost") || host.endsWith(".local")) return true;
  if (host === "127.0.0.1" || host === "::1" || host === "0.0.0.0") return true;
  if (/^10\./.test(host) || /^192\.168\./.test(host) || /^172\.(1[6-9]|2\d|3[0-1])\./.test(host)) {
    return true;
  }
  return false;
}

/** Chemin interne (`/wiki`) ou média CMS (`/media/12`). */
export function isSafeInternalPath(value: string): boolean {
  if (!value.startsWith("/") || value.startsWith("//")) return false;
  if (value.includes("\\") || value.includes("..")) return false;
  return /^\/[A-Za-z0-9/_\-.%]*$/.test(value);
}

export function isSafeHttpsUrl(value: string): boolean {
  if (value.length === 0 || value.length > CMS_URL_MAX) return false;
  try {
    const url = new URL(value);
    if (url.protocol !== "https:") return false;
    if (url.username || url.password) return false;
    if (isPrivateHost(url.hostname)) return false;
    return true;
  } catch {
    return false;
  }
}

export function isSafeMediaSrc(value: string): boolean {
  if (/^\/media\/[1-9][0-9]{0,9}$/.test(value)) return true;
  if (value.startsWith("/screenshots/") && isSafeInternalPath(value)) return true;
  return isSafeHttpsUrl(value);
}

export function isSafeHref(value: string): boolean {
  return isSafeInternalPath(value) || isSafeHttpsUrl(value);
}

export function parseCmsVideoUrl(raw: string): CmsVideoEmbed | null {
  const value = raw.trim();
  if (!value) return null;

  if (/^\/media\/[1-9][0-9]{0,9}$/.test(value)) {
    return { kind: "file", src: value };
  }

  if (!isSafeHttpsUrl(value) && !isSafeInternalPath(value)) return null;

  try {
    const url = new URL(value, "https://www.cantale.world");
    const host = url.hostname.replace(/^www\./, "").toLowerCase();

    if (host === "youtu.be") {
      const id = url.pathname.split("/").filter(Boolean)[0] ?? "";
      if (!YOUTUBE_ID.test(id)) return null;
      return {
        kind: "youtube",
        embedUrl: `https://www.youtube-nocookie.com/embed/${id}`,
        watchUrl: `https://www.youtube.com/watch?v=${id}`,
      };
    }

    if (host === "youtube.com" || host === "youtube-nocookie.com" || host === "m.youtube.com") {
      let id = url.searchParams.get("v") ?? "";
      const parts = url.pathname.split("/").filter(Boolean);
      if (!id && (parts[0] === "embed" || parts[0] === "shorts" || parts[0] === "live")) {
        id = parts[1] ?? "";
      }
      if (!YOUTUBE_ID.test(id)) return null;
      return {
        kind: "youtube",
        embedUrl: `https://www.youtube-nocookie.com/embed/${id}`,
        watchUrl: `https://www.youtube.com/watch?v=${id}`,
      };
    }

    if (host === "vimeo.com" || host === "player.vimeo.com") {
      const parts = url.pathname.split("/").filter(Boolean);
      const id = host === "player.vimeo.com" && parts[0] === "video" ? (parts[1] ?? "") : (parts[0] ?? "");
      if (!VIMEO_ID.test(id)) return null;
      return {
        kind: "vimeo",
        embedUrl: `https://player.vimeo.com/video/${id}`,
        watchUrl: `https://vimeo.com/${id}`,
      };
    }
  } catch {
    return null;
  }

  if (/^\/media\/[1-9][0-9]{0,9}$/.test(value)) {
    return { kind: "file", src: value };
  }
  if (isSafeInternalPath(value) && /\.(mp4|webm)$/i.test(value)) {
    return { kind: "file", src: value };
  }
  if (isSafeHttpsUrl(value) && /\.(mp4|webm)(\?|#|$)/i.test(value)) {
    return { kind: "file", src: value };
  }

  return null;
}

export function parseCmsPayload(
  type: CmsBlockType,
  raw: unknown,
): { ok: true; payload: CmsBlockPayload } | { ok: false; error: string } {
  const input = raw && typeof raw === "object" && !Array.isArray(raw) ? (raw as Record<string, unknown>) : {};

  if (type === "text") {
    const body = trimTo(input.body, CMS_TEXT_MAX);
    if (!body) return { ok: false, error: "Le texte ne peut pas être vide." };
    return { ok: true, payload: { body } };
  }

  if (type === "image") {
    const src = trimTo(input.src, CMS_URL_MAX);
    const alt = trimTo(input.alt, CMS_ALT_MAX);
    const caption = trimTo(input.caption, CMS_CAPTION_MAX);
    if (!isSafeMediaSrc(src)) {
      return { ok: false, error: "Image : URL https, /media/… ou /screenshots/… requise." };
    }
    if (!alt) return { ok: false, error: "Image : texte alternatif obligatoire." };
    return { ok: true, payload: { src, alt, caption } };
  }

  if (type === "video") {
    const url = trimTo(input.url, CMS_URL_MAX);
    const title = trimTo(input.title, CMS_TITLE_MAX) || "Vidéo";
    const caption = trimTo(input.caption, CMS_CAPTION_MAX);
    if (!parseCmsVideoUrl(url)) {
      return {
        ok: false,
        error: "Vidéo : lien YouTube, Vimeo, fichier .mp4/.webm https, ou média uploadé.",
      };
    }
    return { ok: true, payload: { url, title, caption } };
  }

  if (type === "link") {
    const href = trimTo(input.href, CMS_URL_MAX);
    const label = trimTo(input.label, CMS_LABEL_MAX);
    const style = input.style === "link" ? "link" : "button";
    if (!label) return { ok: false, error: "Lien : libellé obligatoire." };
    if (!isSafeHref(href)) {
      return { ok: false, error: "Lien : chemin interne (/wiki) ou URL https." };
    }
    return { ok: true, payload: { href, label, style } };
  }

  const title = trimTo(input.title, CMS_TITLE_MAX);
  const body = trimTo(input.body, CMS_ANNOUNCEMENT_MAX);
  const tone = input.tone === "alert" ? "alert" : "info";
  if (!body) return { ok: false, error: "Annonce : texte obligatoire." };
  return { ok: true, payload: { title, body, tone } };
}

export function sniffMediaMime(bytes: Uint8Array): string | null {
  if (bytes.length >= 3 && bytes[0] === 0xff && bytes[1] === 0xd8 && bytes[2] === 0xff) {
    return "image/jpeg";
  }
  if (
    bytes.length >= 8 &&
    bytes[0] === 0x89 &&
    bytes[1] === 0x50 &&
    bytes[2] === 0x4e &&
    bytes[3] === 0x47
  ) {
    return "image/png";
  }
  if (
    bytes.length >= 6 &&
    bytes[0] === 0x47 &&
    bytes[1] === 0x49 &&
    bytes[2] === 0x46 &&
    bytes[3] === 0x38
  ) {
    return "image/gif";
  }
  if (
    bytes.length >= 12 &&
    bytes[0] === 0x52 &&
    bytes[1] === 0x49 &&
    bytes[2] === 0x46 &&
    bytes[3] === 0x46 &&
    bytes[8] === 0x57 &&
    bytes[9] === 0x45 &&
    bytes[10] === 0x42 &&
    bytes[11] === 0x50
  ) {
    return "image/webp";
  }
  if (bytes.length >= 12 && bytes[4] === 0x66 && bytes[5] === 0x74 && bytes[6] === 0x79 && bytes[7] === 0x70) {
    return "video/mp4";
  }
  if (bytes.length >= 4 && bytes[0] === 0x1a && bytes[1] === 0x45 && bytes[2] === 0xdf && bytes[3] === 0xa3) {
    return "video/webm";
  }
  return null;
}

export function cmsBlockTypeLabel(type: CmsBlockType): string {
  switch (type) {
    case "text":
      return "Texte";
    case "image":
      return "Image";
    case "video":
      return "Vidéo";
    case "link":
      return "Lien / bouton";
    case "announcement":
      return "Annonce";
  }
}
