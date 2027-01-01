import Link from "next/link";
import { CONTACT_EMAIL, DISCORD_URL } from "@/lib/site-seo";
import { CopyIp } from "./copy-ip";

const FOOTER_LINKS = [
  {
    title: "Jouer",
    links: [
      { href: "/#rejoindre", label: "Rejoindre" },
      { href: "/vote", label: "Voter" },
      { href: "/reglement", label: "Règlement" },
      { href: "/wiki", label: "Wiki" },
      { href: "/boutique", label: "Boutique" },
    ],
  },
  {
    title: "Serveur",
    links: [
      { href: "/a-propos", label: "À propos" },
      { href: "/royaumes", label: "Royaumes" },
      { href: "/classements", label: "Classements" },
      { href: "/stats", label: "Statistiques" },
      { href: "/carte", label: "Carte" },
      { href: "/chat", label: "Chat" },
      { href: "/saison", label: "Saison 1" },
      { href: "/actualites", label: "Actualités" },
    ],
  },
  {
    title: "Communauté",
    links: [
      { href: "/recrutement", label: "Recrutement" },
      { href: "/partenariats", label: "Partenariats" },
      { href: "/newsletter", label: "Newsletter" },
      { href: "/connexion", label: "Connexion" },
      { href: "/discord", label: "Discord" },
      { href: DISCORD_URL, label: "Rejoindre le Discord", external: true },
    ],
  },
  {
    title: "Légal",
    links: [
      { href: "/mentions-legales", label: "Mentions & CGU" },
      { href: "/confidentialite", label: "Confidentialité" },
      { href: "/cookies", label: "Cookies" },
    ],
  },
];

export function SiteFooter() {
  return (
    <footer className="site-chrome border-t border-iron-line/60 bg-ash-deep">
      <div className="mx-auto grid max-w-7xl gap-10 px-5 py-14 sm:px-8 md:grid-cols-[1.4fr_repeat(4,1fr)]">
        <div className="flex flex-col gap-4">
          <span className="font-hero text-2xl tracking-[0.18em] text-bone">CANTALE</span>
          <p className="max-w-xs text-sm leading-relaxed text-steel-light">
            Cantale est un serveur Minecraft de survie francophone pour Java et Bedrock.
          </p>
          <CopyIp />
        </div>

        {FOOTER_LINKS.map((group) => (
          <nav key={group.title} aria-label={group.title} className="flex flex-col gap-3">
            <span className="font-tech text-[10px] uppercase tracking-[0.28em] text-ember-glow">
              {group.title}
            </span>
            {group.links.map((link) =>
              "external" in link && link.external ? (
                <a
                  key={link.href}
                  href={link.href}
                  target="_blank"
                  rel="noopener noreferrer"
                  className="nav-link w-fit text-sm text-steel-light hover:text-bone"
                >
                  {link.label}
                </a>
              ) : (
                <Link
                  key={link.href}
                  href={link.href}
                  className="nav-link w-fit text-sm text-steel-light hover:text-bone"
                >
                  {link.label}
                </Link>
              ),
            )}
          </nav>
        ))}
      </div>

      <div className="border-t border-iron-line/40">
        <div className="mx-auto flex max-w-7xl flex-col gap-2 px-5 py-5 font-tech text-[10px] uppercase tracking-[0.22em] text-steel-light sm:flex-row sm:items-center sm:justify-between sm:px-8">
          <span>CANTALE — L&apos;effort crée les forts</span>
          <span className="flex flex-wrap gap-x-4 gap-y-1">
            <Link href="/mentions-legales" className="hover:text-bone">
              Mentions
            </Link>
            <Link href="/confidentialite" className="hover:text-bone">
              RGPD
            </Link>
            <Link href="/cookies" className="hover:text-bone">
              Cookies
            </Link>
            <a href={`mailto:${CONTACT_EMAIL}`} className="hover:text-bone">
              {CONTACT_EMAIL}
            </a>
            <span>Non affilié à Mojang ni Microsoft</span>
          </span>
        </div>
      </div>
    </footer>
  );
}
