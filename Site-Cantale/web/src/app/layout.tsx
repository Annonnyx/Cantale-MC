import type { Metadata } from "next";
import { fontVariables } from "@/lib/fonts";
import { SiteHeader } from "@/components/layout/site-header";
import { SiteFooter } from "@/components/layout/site-footer";
import { ScrollStability } from "@/components/layout/scroll-stability";
import { CookieNotice } from "@/components/legal/cookie-notice";
import { RevealObserver } from "@/components/ui/reveal-observer";
import { SmoothScroll } from "@/components/motion/smooth-scroll";
import { PressMotion } from "@/components/motion/press-motion";
import { JsonLd } from "@/components/seo/json-ld";
import {
  DEFAULT_DESCRIPTION,
  DEFAULT_TITLE,
  SITE_NAME,
  SITE_TAGLINE,
  SITE_URL,
  siteGraphJsonLd,
} from "@/lib/site-seo";
import "./globals.css";

export const metadata: Metadata = {
  metadataBase: new URL(SITE_URL),
  title: {
    default: DEFAULT_TITLE,
    template: `%s — ${SITE_NAME}`,
  },
  description: DEFAULT_DESCRIPTION,
  applicationName: SITE_NAME,
  category: "games",
  keywords: [
    "CANTALE",
    "serveur Minecraft",
    "serveur Minecraft français",
    "Minecraft royaumes",
    "serveur survie",
    "Minecraft Bedrock",
    "play.cantale.world",
    "claims",
    "Cantox",
    "Couronnes",
    "items forgés",
  ],
  authors: [{ name: SITE_NAME, url: SITE_URL }],
  creator: SITE_NAME,
  publisher: SITE_NAME,
  openGraph: {
    siteName: SITE_NAME,
    locale: "fr_FR",
    type: "website",
    url: SITE_URL,
    title: DEFAULT_TITLE,
    description: DEFAULT_DESCRIPTION,
    images: [{ url: `${SITE_URL}/opengraph-image`, width: 1200, height: 630, alt: `${SITE_NAME} — ${SITE_TAGLINE}` }],
  },
  twitter: {
    card: "summary_large_image",
    title: DEFAULT_TITLE,
    description: DEFAULT_DESCRIPTION,
    images: [`${SITE_URL}/opengraph-image`],
  },
  robots: {
    index: true,
    follow: true,
  },
};

export default function RootLayout({ children }: LayoutProps<"/">) {
  return (
    <html lang="fr" className={`${fontVariables} da-oriflamme h-full antialiased`}>
      <body className="flex min-h-full flex-col bg-ash font-sans text-bone">
        <JsonLd data={siteGraphJsonLd()} />
        <SmoothScroll />
        <ScrollStability />
        <RevealObserver />
        <PressMotion />
        <SiteHeader />
        <div className="flex flex-1 flex-col">{children}</div>
        <SiteFooter />
        <CookieNotice />
      </body>
    </html>
  );
}
