import type { Metadata } from "next";
import { publicPageMetadata } from "@/lib/site-seo";
import { NewsletterForm } from "./newsletter-form";

export const metadata: Metadata = publicPageMetadata({
  title: "Newsletter",
  description:
    "Inscris-toi à la newsletter CANTALE : annonces de saison, events et ouvertures. Confirmation par e-mail, désinscription à tout moment.",
  path: "/newsletter",
});

export default function NewsletterPage() {
  return (
    <main className="mx-auto w-full max-w-7xl px-5 pb-24 pt-28 sm:px-8 sm:pt-32">
      <header className="flex flex-col gap-4 pb-14">
        <span className="font-tech text-[10px] uppercase tracking-[0.3em] text-ember-glow">
          Courrier
        </span>
        <h1 className="font-display text-4xl font-semibold leading-[1.05] text-bone sm:text-5xl">
          Newsletter
        </h1>
        <p className="max-w-2xl text-base leading-relaxed text-steel">
          Annonces de saison, events et ouvertures. L&apos;inscription n&apos;est active
          qu&apos;après confirmation par e-mail. Chaque envoi contient un lien de
          désinscription.
        </p>
      </header>
      <NewsletterForm />
    </main>
  );
}
