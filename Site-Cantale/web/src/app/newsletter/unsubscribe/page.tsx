import type { Metadata } from "next";
import { publicPageMetadata } from "@/lib/site-seo";
import { readNewsletterToken } from "@/server/newsletter-tokens";
import { UnsubscribeForm } from "./unsubscribe-form";

export const dynamic = "force-dynamic";

export const metadata: Metadata = publicPageMetadata({
  title: "Désinscription newsletter",
  description: "Désinscription de la newsletter CANTALE.",
  path: "/newsletter/unsubscribe",
  index: false,
});

export default async function NewsletterUnsubscribePage({
  searchParams,
}: {
  searchParams: Promise<{ token?: string }>;
}) {
  const { token } = await searchParams;
  const parsed = readNewsletterToken(token, "unsubscribe");

  return (
    <main className="mx-auto w-full max-w-3xl px-5 pb-24 pt-28 sm:px-8 sm:pt-32">
      <span className="font-tech text-[10px] uppercase tracking-[0.3em] text-ember-glow">
        Newsletter
      </span>
      <h1 className="mt-3 font-display text-4xl font-semibold text-bone">Désinscription</h1>
      <div className="mt-8 border border-iron-line bg-iron p-6 sm:p-10">
        {parsed && token ? (
          <>
            <p className="mb-6 text-sm leading-relaxed text-steel">
              Tu ne recevras plus la newsletter CANTALE à cette adresse.
            </p>
            <UnsubscribeForm token={token} />
          </>
        ) : (
          <p className="text-sm leading-relaxed text-steel">
            Ce lien de désinscription est invalide. Écris à contact@cantale.world si tu as besoin
            d&apos;aide.
          </p>
        )}
      </div>
    </main>
  );
}
