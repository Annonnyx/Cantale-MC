import SlideTextButton from "@/components/kokonutui/slide-text-button";

export function Histoire() {
  return (
    <section aria-labelledby="histoire-title" className="border-t border-iron-line/60 bg-ash-deep">
      <div className="mx-auto grid w-full max-w-7xl gap-12 px-5 py-24 sm:px-8 sm:py-32 lg:grid-cols-[1fr_1.6fr]">
        <div className="reveal flex flex-col gap-4">
          <span className="font-tech text-[10px] uppercase tracking-[0.3em] text-ember-glow">
            Le registre
          </span>
          <h2 id="histoire-title" className="font-display text-4xl font-semibold leading-[1.05] text-bone sm:text-5xl">
            Forgé, pas codé.
          </h2>
        </div>

        <div className="reveal flex flex-col gap-6 text-base leading-relaxed text-steel">
          <p>
            CANTALE est né d&apos;un plugin entièrement développé pour le serveur. La
            Saison 1 ouvre une page blanche : nouveaux mondes, nouvelle identité,
            joueurs à zéro.
          </p>
          <p>
            Ici, on construit un royaume, on farme, on commerce, on se bat hors claim dans le Monde Build
            et on siège le soir. On réapparaît librement après une mort. Les territoires
            protègent les bases hors guerre. Java vanilla, Bedrock et le mod Fabric optionnel partagent
            le même serveur.
          </p>
          <p>
            Le registre consigne les royaumes, les classements et les saisons. Le
            reste appartient à ceux qui entrent dans la forge.
          </p>
          <div className="flex flex-wrap gap-4 pt-2">
            <SlideTextButton
              href="/wiki"
              text="Lire le wiki"
              hoverText="Ouvrir le wiki"
              variant="ghost"
              animateIn={false}
              className="h-auto min-w-0 rounded-none border-iron-line px-5 py-3 font-tech text-[11px] uppercase tracking-[0.22em] text-steel-light hover:border-ember hover:text-bone md:min-w-0"
            />
            <SlideTextButton
              href="/reglement"
              text="Le règlement"
              hoverText="Lire les règles"
              variant="ghost"
              animateIn={false}
              className="h-auto min-w-0 rounded-none border-iron-line px-5 py-3 font-tech text-[11px] uppercase tracking-[0.22em] text-steel-light hover:border-ember hover:text-bone md:min-w-0"
            />
          </div>
        </div>
      </div>
    </section>
  );
}
