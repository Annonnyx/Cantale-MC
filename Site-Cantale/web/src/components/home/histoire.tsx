import SlideTextButton from "@/components/kokonutui/slide-text-button";

export function Histoire() {
  return (
    <section aria-labelledby="histoire-title" className="border-t border-iron-line/60 bg-ash-deep">
      <div className="mx-auto grid w-full max-w-7xl gap-12 px-5 py-24 sm:px-8 sm:py-32 lg:grid-cols-[1fr_1.6fr]">
        <div className="reveal flex flex-col gap-4">
          <span className="font-tech text-[10px] uppercase tracking-[0.3em] text-ember-glow">
            Cantale
          </span>
          <h2 id="histoire-title" className="font-display text-4xl font-semibold leading-[1.05] text-bone sm:text-5xl">
            À propos
          </h2>
        </div>

        <div className="reveal flex flex-col gap-6 text-base leading-relaxed text-steel">
          <p>
            Cantale est un serveur Minecraft de survie francophone. On a développé notre
            propre plugin pour gérer les royaumes, les quêtes et les guerres.
          </p>
          <p>
            La première saison dure 90 jours. Tu peux passer la soirée à construire
            avec tes amis pendant que les autres se battent en Warzone. Si ton
            royaume entre en guerre, les sièges ont lieu entre 18 h et 22 h, heure de Paris.
          </p>
          <p>
            Les joueurs Java et Bedrock peuvent rejoindre le même royaume. Aucun mod
            n’est obligatoire. Sur Java, le mod Fabric de Cantale ajoute une mini-carte.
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
