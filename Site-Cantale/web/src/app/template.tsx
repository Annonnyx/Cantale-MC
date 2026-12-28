import { TitleMotion } from "@/components/motion/title-motion";

/**
 * Remonte à chaque navigation App Router → rejoue l'entrée de page.
 * Fade + léger slide Y (~250ms). Désactivé via prefers-reduced-motion.
 * TitleMotion vit ici et attend que `main` soit hydraté avant de découper les titres.
 */
export default function Template({ children }: { children: React.ReactNode }) {
  return (
    <div className="page-enter">
      <TitleMotion />
      {children}
    </div>
  );
}
