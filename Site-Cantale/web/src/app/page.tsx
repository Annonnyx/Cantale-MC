import type { Metadata } from "next";
import { Hero } from "@/components/home/hero";
import { RegistreStrip } from "@/components/home/registre-strip";
import { Concept } from "@/components/home/concept";
import { Mondes } from "@/components/home/mondes";
import { Histoire } from "@/components/home/histoire";
import { Gallery } from "@/components/home/gallery";
import { CmsHome } from "@/components/home/cms-home";
import { JoinCta } from "@/components/home/join-cta";
import { DEFAULT_DESCRIPTION, publicPageMetadata } from "@/lib/site-seo";

export const revalidate = 30;

export const metadata: Metadata = publicPageMetadata({
  description: DEFAULT_DESCRIPTION,
  path: "/",
});

export default function Home() {
  return (
    <main>
      <Hero />
      <RegistreStrip />
      <Concept />
      <Mondes />
      <Histoire />
      <CmsHome />
      <Gallery />
      <JoinCta />
    </main>
  );
}
