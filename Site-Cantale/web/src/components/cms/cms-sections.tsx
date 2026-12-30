import Link from "next/link";
import {
  parseCmsVideoUrl,
  type CmsAnnouncementPayload,
  type CmsBlock,
  type CmsImagePayload,
  type CmsLinkPayload,
  type CmsSection,
  type CmsTextPayload,
  type CmsVideoPayload,
} from "@/lib/cms";

function TextBlock({ payload }: { payload: CmsTextPayload }) {
  return (
    <div className="whitespace-pre-wrap text-base leading-relaxed text-steel-light">{payload.body}</div>
  );
}

function ImageBlock({ payload }: { payload: CmsImagePayload }) {
  return (
    <figure className="flex flex-col gap-3">
      {/* URLs CMS arbitraires (https ou /media) — pas de next/image remotePatterns. */}
      {/* eslint-disable-next-line @next/next/no-img-element */}
      <img
        src={payload.src}
        alt={payload.alt}
        className="h-auto w-full border border-iron-line bg-ash-deep object-cover"
        loading="lazy"
        decoding="async"
      />
      {payload.caption ? (
        <figcaption className="text-sm text-steel">{payload.caption}</figcaption>
      ) : null}
    </figure>
  );
}

function VideoBlock({ payload }: { payload: CmsVideoPayload }) {
  const parsed = parseCmsVideoUrl(payload.url);
  if (!parsed) return null;

  return (
    <figure className="flex flex-col gap-3">
      <div className="relative aspect-video w-full overflow-hidden border border-iron-line bg-ash-deep">
        {parsed.kind === "file" ? (
          <video
            className="absolute inset-0 h-full w-full"
            controls
            playsInline
            preload="metadata"
            title={payload.title}
          >
            <source src={parsed.src} />
            Ton navigateur ne peut pas lire cette vidéo.{" "}
            <a href={parsed.src} className="text-ember-glow underline">
              Télécharger
            </a>
          </video>
        ) : (
          <iframe
            className="absolute inset-0 h-full w-full"
            src={parsed.embedUrl}
            title={payload.title}
            loading="lazy"
            allow="accelerometer; clipboard-write; encrypted-media; gyroscope; picture-in-picture; web-share"
            allowFullScreen
            referrerPolicy="strict-origin-when-cross-origin"
          />
        )}
      </div>
      {payload.caption ? (
        <figcaption className="text-sm text-steel">{payload.caption}</figcaption>
      ) : null}
    </figure>
  );
}

function LinkBlock({ payload }: { payload: CmsLinkPayload }) {
  const external = payload.href.startsWith("https://");
  const className =
    payload.style === "button"
      ? "pressable inline-flex w-fit border border-ember px-5 py-3 font-tech text-[11px] uppercase tracking-[0.22em] text-ember-glow hover:bg-ember hover:text-bone"
      : "w-fit text-sm text-ember-glow underline decoration-iron-line underline-offset-4 hover:text-bone";

  if (external) {
    return (
      <a href={payload.href} target="_blank" rel="noopener noreferrer" className={className}>
        {payload.label}
      </a>
    );
  }
  return (
    <Link href={payload.href} className={className}>
      {payload.label}
    </Link>
  );
}

function AnnouncementBlock({ payload }: { payload: CmsAnnouncementPayload }) {
  const alert = payload.tone === "alert";
  return (
    <aside
      className={`border px-5 py-4 ${
        alert ? "border-ember/70 bg-ember/10" : "border-iron-line bg-iron"
      }`}
      role={alert ? "alert" : "status"}
    >
      {payload.title ? (
        <p className="font-display text-lg font-semibold text-bone">{payload.title}</p>
      ) : null}
      <p className={`whitespace-pre-wrap text-sm leading-relaxed text-steel-light ${payload.title ? "mt-2" : ""}`}>
        {payload.body}
      </p>
    </aside>
  );
}

function BlockView({ block }: { block: CmsBlock }) {
  switch (block.type) {
    case "text":
      return <TextBlock payload={block.payload as CmsTextPayload} />;
    case "image":
      return <ImageBlock payload={block.payload as CmsImagePayload} />;
    case "video":
      return <VideoBlock payload={block.payload as CmsVideoPayload} />;
    case "link":
      return <LinkBlock payload={block.payload as CmsLinkPayload} />;
    case "announcement":
      return <AnnouncementBlock payload={block.payload as CmsAnnouncementPayload} />;
  }
}

export function CmsSections({
  sections,
  headingId,
}: {
  sections: CmsSection[];
  headingId?: string;
}) {
  if (sections.length === 0) return null;

  return (
    <div className="flex flex-col gap-16">
      {sections.map((section, index) => {
        const titleId = headingId && index === 0 ? headingId : `cms-section-${section.id}`;
        return (
          <section key={section.id} aria-labelledby={titleId} className="flex flex-col gap-6">
            <h2
              id={titleId}
              className="font-display text-3xl font-semibold leading-[1.05] text-bone sm:text-4xl"
            >
              {section.title}
            </h2>
            <div className="flex flex-col gap-6">
              {section.blocks.map((block) => (
                <BlockView key={block.id} block={block} />
              ))}
            </div>
          </section>
        );
      })}
    </div>
  );
}
