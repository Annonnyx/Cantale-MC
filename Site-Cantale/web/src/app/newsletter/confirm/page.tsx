import type { Metadata } from "next";
import { publicPageMetadata } from "@/lib/site-seo";
import { resolveNewsletterConfirmView } from "@/server/newsletter-confirm";
import { ConfirmForm } from "./confirm-form";
import { NewsletterSubscribedState } from "./subscribed-state";

export const dynamic = "force-dynamic";

export const metadata: Metadata = publicPageMetadata({
  title: "Confirmer la newsletter",
  description: "Confirmation d'inscription à la newsletter CANTALE.",
  path: "/newsletter/confirm",
  index: false,
});

export default async function NewsletterConfirmPage({
  searchParams,
}: {
  searchParams: Promise<{ token?: string | string[] }>;
}) {
  const { token } = await searchParams;
  const view = await resolveNewsletterConfirmView(token);

  return (
    <main className="mx-auto w-full max-w-3xl px-5 pb-24 pt-28 sm:px-8 sm:pt-32">
      <span className="font-tech text-[10px] uppercase tracking-[0.3em] text-ember-glow">
        Newsletter
      </span>
      <h1 className="mt-3 font-display text-4xl font-semibold text-bone">Confirmation</h1>
      <div className="mt-8 border border-iron-line bg-iron p-6 sm:p-10">
        {view.kind === "subscribed" ? (
          <NewsletterSubscribedState />
        ) : view.kind === "pending" ? (
          <>
            <p className="mb-6 text-sm leading-relaxed text-steel">
              Clique pour confirmer l&apos;inscription de cette adresse à la newsletter CANTALE.
            </p>
            <ConfirmForm token={view.token} />
          </>
        ) : view.kind === "unavailable" ? (
          <p className="text-sm leading-relaxed text-steel">
            Impossible de vérifier cette inscription pour le moment. Réessaie dans un instant.
          </p>
        ) : (
          <p className="text-sm leading-relaxed text-steel">
            Ce lien de confirmation est invalide ou expiré. Recommence depuis la page{" "}
            <a href="/newsletter" className="text-ember-glow hover:text-bone">
              newsletter
            </a>
            .
          </p>
        )}
      </div>
    </main>
  );
}
