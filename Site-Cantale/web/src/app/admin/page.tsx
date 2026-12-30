import type { Metadata } from "next";
import { redirect } from "next/navigation";
import { canAccessSiteAdmin, getSessionUser } from "@/server/session";
import { AdminConsole } from "./admin-console";

export const dynamic = "force-dynamic";

export const metadata: Metadata = {
  title: "Admin",
  robots: { index: false, follow: false },
};

export default async function AdminPage() {
  const session = await getSessionUser();

  if (!session.discordUser) {
    redirect("/connexion");
  }
  if (!(await canAccessSiteAdmin(session))) {
    redirect("/");
  }

  return (
    <main className="mx-auto w-full max-w-7xl px-5 pb-24 pt-28 sm:px-8">
      <span className="font-tech text-[10px] uppercase tracking-[0.3em] text-ember-glow">
        Accès restreint
      </span>
      <h1 className="mt-3 font-display text-4xl font-semibold text-bone">Admin</h1>
      <p className="mt-4 max-w-2xl text-sm text-steel-light">
        Contenu public du site (rubriques, médias, annonces, vidéos), newsletter
        (abonnés confirmés, envoi depuis contact@cantale.world) puis liste des joueurs
        (online / offline). Clique un pseudo pour ouvrir son profil : lecture publique pour tous,
        outils Direction (inspect inventaire / EC / PC, edits) si tu es admin. Badges online via{" "}
        <code className="text-ember-glow">server_status.online_json</code>.
      </p>
      <AdminConsole />
    </main>
  );
}
