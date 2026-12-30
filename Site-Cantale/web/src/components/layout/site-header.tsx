import Link from "next/link";
import { DISCORD_URL } from "@/lib/site-seo";
import { AuthEntry } from "./auth-entry";
import { DesktopMoreMenu } from "./desktop-more-menu";
import { HeaderJoin } from "./header-join";
import { LiveCounter } from "./live-counter";
import { MobileMenu } from "./mobile-menu";

const NAV_LINKS = [
  { href: "/royaumes", label: "Royaumes" },
  { href: "/classements", label: "Classements" },
  { href: "/carte", label: "Carte" },
  { href: "/actualites", label: "Actualités" },
  { href: "/boutique", label: "Boutique" },
  { href: "/vote", label: "Vote" },
];

/** Découverte secondaire — footer + section « Plus » du menu. */
const EXTRA_LINKS = [
  { href: "/wiki/items", label: "Items" },
  { href: "/wiki", label: "Wiki" },
  { href: "/chat", label: "Chat" },
  { href: "/recrutement", label: "Recrutement" },
  { href: "/partenariats", label: "Partenariats" },
  { href: "/a-propos", label: "À propos" },
  { href: "/reglement", label: "Règlement" },
  { href: "/stats", label: "Statistiques" },
  { href: "/saison", label: "Saison 1" },
  { href: "/newsletter", label: "Newsletter" },
];

const DISCORD_LINK = { href: DISCORD_URL, label: "Discord", external: true as const };

export function SiteHeader() {
  return (
    <header className="site-chrome fixed inset-x-0 top-0 z-50 border-b border-iron-line/40 bg-ash-deep/95 backdrop-blur-md">
      <div aria-hidden className="h-[5px] w-full bg-ember" />
      <div className="mx-auto flex h-16 max-w-7xl items-center justify-between px-5 sm:px-8">
        <Link
          href="/"
          className="font-hero text-xl tracking-[0.18em] text-steel-light transition-colors hover:text-bone"
        >
          CANTALE
        </Link>

        <nav aria-label="Principal" className="hidden items-center gap-5 xl:flex">
          {NAV_LINKS.map((link) => (
            <Link
              key={link.href}
              href={link.href}
              className="nav-link font-tech text-[11px] uppercase tracking-[0.22em] text-steel-light hover:text-bone"
            >
              {link.label}
            </Link>
          ))}
          <a
            href={DISCORD_URL}
            target="_blank"
            rel="noopener noreferrer"
            className="nav-link font-tech text-[11px] uppercase tracking-[0.22em] text-steel-light hover:text-bone"
          >
            Discord
          </a>
          <DesktopMoreMenu links={EXTRA_LINKS} />
        </nav>

        <div className="flex items-center gap-4">
          <LiveCounter />
          <span className="hidden lg:inline-block">
            <AuthEntry />
          </span>
          <span className="hidden sm:inline-flex">
            <HeaderJoin />
          </span>
          <MobileMenu
            links={[...NAV_LINKS, DISCORD_LINK]}
            extraLinks={EXTRA_LINKS}
            authLink={{ href: "/connexion", label: "Connexion / Profil" }}
          />
        </div>
      </div>
    </header>
  );
}
