import Link from "next/link";
import { DiscordAvatar } from "./discord-avatar";
import { ActivityChart } from "./activity-chart";
import {
  ArrowUpRight,
  Users,
  MessageSquare,
  Headphones,
  Trophy,
  CalendarDays,
  Search,
  ChevronLeft,
  ChevronRight,
  Shield,
  Sparkles,
} from "lucide-react";
import { FaDiscord } from "react-icons/fa6";
import { GuideHero } from "../wiki/illustrations";
import { getCommunity } from "@/server/repo/discord-activity";
import { discordAvatarUrl, type GuildMemberSnapshot } from "@/server/discord";
import { DISCORD_URL, publicPageMetadata } from "@/lib/site-seo";
import { ranking, emptyActivity, type Score } from "@/lib/discord-activity";
import { Refresh } from "./refresh";

export const dynamic = "force-dynamic";
export const metadata = publicPageMetadata({
  title: "Discord",
  path: "/discord",
  description:
    "Rejoins le Discord de Cantale. Retrouve les membres, les rôles et ton rang en vocal, en messages et au quiz.",
});

const metrics = {
  messages: { label: "Messages", unit: "messages", icon: MessageSquare },
  voice: { label: "Vocal", unit: "temps en vocal", icon: Headphones },
  correct: { label: "Quiz", unit: "bonnes réponses", icon: Trophy },
  days: { label: "Assiduité", unit: "jours actifs", icon: CalendarDays },
};
type Metric = keyof typeof metrics;
const tabs = Object.keys(metrics) as Metric[];
const fmt = new Intl.NumberFormat("fr-FR");
const dayFmt = new Intl.DateTimeFormat("fr-FR", {
  timeZone: "Europe/Paris",
  day: "numeric",
  month: "short",
});
const number = (n?: number) => (n == null ? "—" : fmt.format(n));
function amount(key: Score, n?: number) {
  if (key !== "voice" || n == null) return number(n);
  const minutes = Math.floor(n / 60000);
  if (minutes < 1) return n ? "< 1 min" : "0 min";
  return minutes < 60
    ? minutes + " min"
    : number(Math.floor(minutes / 60)) + " h " + String(minutes % 60).padStart(2, "0");
}
const nameOf = (member: GuildMemberSnapshot) => member.globalName || member.username;
const tag = "font-tech text-[11px] uppercase tracking-[.15em] text-steel-light";
const auth = "/api/auth/discord?from=discord";

function Avatar({ member }: { member: GuildMemberSnapshot }) {
  return <DiscordAvatar avatar={discordAvatarUrl(member, 64)} name={nameOf(member)} />;
}

type Params = Record<string, string | string[] | undefined>;
export default async function DiscordPage({ searchParams }: { searchParams: Promise<Params> }) {
  const params = await searchParams;
  const period = [1, 7, 30, 90].find((n) => String(n) === params.periode) ?? 7;
  const metric = tabs.find((key) => key === params.tri) ?? "messages";
  const { members, roles, authenticated, me, status, fresh, overview, activity, arrivals, bots, ready } =
    await getCommunity(period);
  const rankings = tabs.map((key) => ({ key, list: ranking(activity?.members ?? new Map(), key) }));
  const board = rankings[tabs.indexOf(metric)].list;
  const own = me && activity?.members.get(me.id);
  const myRank = me ? board.find((r) => r.id === me.id) : undefined;
  const dir = params.tri === "membres" && !!me;
  const role = me && roles.find((r) => r.key === params.role);
  const q = me && typeof params.q === "string" ? params.q.trim().slice(0, 48) : "";
  const matches = (m: GuildMemberSnapshot) =>
    (!role || m.roles.includes(role.id)) &&
    [nameOf(m), m.username].some((s) => s.toLowerCase().includes(q.toLowerCase()));
  const directory = dir
    ? [...members.values()].filter(matches).sort((a, b) => nameOf(a).localeCompare(nameOf(b), "fr"))
    : [];
  const filtered = me ? board.filter((row) => matches(members.get(row.id)!)) : board;
  const pageSize = 10;
  const count = dir ? directory.length : filtered.length;
  const pages = Math.ceil(count / pageSize);
  const page = Math.max(1, Math.min(Number.parseInt(String(params.page), 10) || 1, pages));
  const offset = (page - 1) * pageSize;
  function link(change: Record<string, string | number>, anchor = "classement") {
    const query = new URLSearchParams({ periode: String(period), tri: dir ? "membres" : metric });
    if (q) query.set("q", q);
    if (me && role) query.set("role", role.key);
    for (const [k, v] of Object.entries(change)) {
      if (v === "") query.delete(k);
      else query.set(k, String(v));
    }
    return "/discord?" + query.toString() + "#" + anchor;
  }
  const scores = activity?.totals;
  const trend = [...(activity?.series.entries() ?? [])];
  const hasTrend = trend.some(([, row]) => row[metric] > 0);
  const unit = metric === "days" ? "membres actifs" : metrics[metric].unit;
  const latest = status
    ? dayFmt.format(status.updated_ms) +
      " à " +
      new Date(status.updated_ms).toLocaleTimeString("fr-FR", {
        hour: "2-digit",
        minute: "2-digit",
        timeZone: "Europe/Paris",
      })
    : "";
  const cards = [
    {
      icon: Users,
      name: ready ? "Membres" : "Comptes",
      value: number(ready ? members.size : overview?.accounts),
      note: ready
        ? `+${number(arrivals)} sur la période · ${number(bots)} ${bots === 1 ? "bot exclu" : "bots exclus"}`
        : "Effectif Discord estimé",
    },
    {
      icon: MessageSquare,
      name: "Messages",
      value: number(scores?.messages),
      note: activity
        ? `${number(activity.members.size)} ${activity.members.size === 1 ? "membre actif" : "membres actifs"}`
        : "Salons publics",
    },
    {
      icon: Headphones,
      name: "Temps en vocal",
      value: amount("voice", scores?.voice),
      note: fresh && status ? `${number(status.in_voice)} en vocal maintenant` : "Hors salon AFK",
    },
    {
      icon: Trophy,
      name: "Quiz réussis",
      value: number(scores?.correct),
      note: scores?.attempts
        ? `${number(scores.attempts)} réponses · ${Math.round((100 * scores.correct) / scores.attempts)} % de réussite`
        : "Joue avec /quiz sur Discord",
    },
  ];

  return (
    <main className="mx-auto max-w-7xl px-5 pb-24 pt-24 sm:px-8 sm:pt-28">
      <Refresh />
      <GuideHero eyebrow="Communauté · Saison 1" title="Discord Cantale">
        <div className="mt-4 flex flex-wrap items-center gap-x-5 gap-y-2 text-sm text-bone">
          {overview?.online != null && (
            <span className="flex items-center gap-2">
              <span className="size-2 rounded-full bg-[#91cc94]" />≈ {number(overview.online)} en ligne
            </span>
          )}
          <span className="flex items-center gap-2">
            <Shield size={15} className="text-gold" />
            {number(overview?.roles)} rôles
          </span>
          <span className="flex items-center gap-2">
            <Sparkles size={15} className="text-gold" />
            {number(overview?.boosts)} boosts
          </span>
        </div>
        <div className="mt-7 flex flex-wrap items-center gap-x-6 gap-y-4">
          <a
            href={DISCORD_URL}
            target="_blank"
            rel="noopener noreferrer"
            className="pressable inline-flex items-center gap-3 bg-ember px-5 py-3 font-semibold text-white hover:bg-[#af3d17]"
          >
            <FaDiscord size={22} /> Rejoindre le Discord <ArrowUpRight size={17} />
          </a>
          {authenticated ? (
            <a href="#classement" className="text-bone underline underline-offset-4">
              Voir le classement
            </a>
          ) : (
            <a href={auth} className="text-bone underline underline-offset-4">
              Me connecter pour voir mon rang
            </a>
          )}
        </div>
      </GuideHero>

      <section id="activite" aria-label="Activité du serveur" className="mt-8">
        <div className="mb-4 flex flex-wrap items-center justify-between gap-3">
          <h2 className="font-display text-2xl font-semibold">Activité du serveur</h2>
          <nav aria-label="Période" className="flex border border-iron-line bg-iron">
            {[1, 7, 30, 90].map((n) => (
              <Link
                key={n}
                prefetch={false}
                aria-current={period === n ? "true" : undefined}
                className={`px-3 py-2 text-sm font-semibold sm:px-4 ${period === n ? "bg-bone text-ash" : "hover:bg-iron-light"}`}
                href={link({ periode: n }, "activite")}
              >
                {n === 1 ? "Aujourd’hui" : n + " j"}
              </Link>
            ))}
          </nav>
        </div>
        <div className="grid grid-cols-2 gap-px border border-iron-line bg-iron-line lg:grid-cols-4">
          {cards.map(({ icon: Icon, name, value, note }) => (
            <article key={name} className="bg-iron p-4 sm:p-6">
              <h3 className="flex items-center gap-2 text-sm font-medium text-bone">
                <Icon size={17} className="shrink-0 text-ember-glow" />
                {name}
              </h3>
              <div className="mt-3 font-display text-[clamp(1.45rem,3.2vw,2.4rem)] font-semibold leading-tight tabular-nums">
                {value}
              </div>
              <p className="mt-1 text-[13px] text-[#c2b9a9]">{note}</p>
            </article>
          ))}
        </div>
        <p className="mt-3 text-sm text-[#b8ae9e]" role="status">
          {!ready
            ? "La liste des membres est momentanément indisponible."
            : !status
              ? "Les statistiques seront disponibles dès que le bot aura envoyé ses premières données."
              : `Suivi depuis le ${dayFmt.format(status.since_ms)} · ${fresh ? "Mise à jour" : "Suivi interrompu, dernière mise à jour"} le ${latest} (Paris).`}
        </p>
      </section>

      {me && (
        <section
          className="mt-6 border border-gold/35 bg-iron p-5 sm:flex sm:items-center sm:gap-8"
          aria-label="Mon classement"
        >
          <div className="flex min-w-0 items-center gap-3 sm:w-1/4">
            <Avatar member={me} />
            <div className="min-w-0">
              <div className="truncate text-lg font-bold">{nameOf(me)}</div>
              <span className="text-sm text-gold">Mes classements</span>
            </div>
          </div>
          <div className="mt-4 grid flex-1 grid-cols-2 gap-4 sm:mt-0 lg:grid-cols-4">
            {rankings.map(({ key, list }) => {
              const position = list.find((r) => r.id === me.id);
              return (
                <Link
                  key={key}
                  prefetch={false}
                  href={link({ tri: key, q: "", role: "" })}
                  className="hover:text-gold"
                >
                  <div className={tag}>{metrics[key].label}</div>
                  <strong>{position ? "#" + number(position.rank) : "—"}</strong>
                  <span className="ml-2 text-sm">
                    {activity ? amount(key, (own ?? emptyActivity())[key]) : "Indisponible"}
                    {key === "correct" && own ? " / " + own.attempts : ""}
                  </span>
                </Link>
              );
            })}
          </div>
        </section>
      )}

      <div
        id="classement"
        className="mt-9 grid items-start gap-6 lg:grid-cols-[minmax(0,1.9fr)_minmax(0,1fr)]"
      >
        <section className="min-w-0 border border-iron-line bg-iron">
          <div className="flex flex-wrap items-center justify-between gap-3 p-5 sm:px-6">
            <h2 className="font-display text-2xl font-semibold">{dir ? "Membres" : "Classements"}</h2>
            {me && (
              <Link
                prefetch={false}
                href={link({ tri: dir ? "messages" : "membres", q: "", role: "" })}
                className="inline-flex items-center gap-2 text-sm text-gold hover:underline"
              >
                {dir ? <Trophy size={16} /> : <Users size={16} />}{" "}
                {dir ? "Classements" : "Annuaire des membres"}
              </Link>
            )}
          </div>
          {!dir && (
            <nav
              aria-label="Classements"
              className="grid grid-cols-2 border-y border-iron-line sm:grid-cols-4"
            >
              {tabs.map((key) => {
                const { label, icon: Icon } = metrics[key];
                return (
                  <Link
                    key={key}
                    prefetch={false}
                    aria-current={key === metric ? "page" : undefined}
                    href={link({ tri: key })}
                    className={`flex items-center justify-center gap-2 border-b-2 py-3 text-sm font-semibold ${key === metric ? "border-ember-glow bg-iron-light text-bone" : "border-transparent text-[#c2b9a9] hover:bg-iron-light"}`}
                  >
                    <Icon size={16} />
                    {label}
                  </Link>
                );
              })}
            </nav>
          )}
          {me ? (
            <form action="/discord#classement" className="flex flex-wrap gap-2 p-4">
              <input type="hidden" name="tri" value={dir ? "membres" : metric} />
              <input type="hidden" name="periode" value={period} />
              <input
                aria-label="Chercher un membre"
                name="q"
                maxLength={48}
                defaultValue={q}
                key={q}
                placeholder="Chercher un membre"
                className="min-w-0 flex-auto border border-iron-line bg-ash px-3 py-2"
              />
              <select
                aria-label="Filtrer par rôle"
                name="role"
                key={role?.key ?? ""}
                defaultValue={role?.key}
                className="max-w-full border border-iron-line bg-ash px-3 py-2"
              >
                <option value="">Tous les rôles</option>
                {roles.map((r) => (
                  <option key={r.key} value={r.key}>
                    {r.label}
                  </option>
                ))}
              </select>
              <button
                type="submit"
                className="border border-iron-line bg-iron-light px-4 py-2 hover:text-gold"
                aria-label="Rechercher"
              >
                <Search size={18} />
              </button>
              {(q || role) && (
                <Link href={link({ role: "", q: "" })} className="self-center text-sm text-gold">
                  Effacer
                </Link>
              )}
            </form>
          ) : (
            <p className="bg-ash/60 px-5 py-4 text-sm text-[#c2b9a9]">
              {authenticated ? (
                "Les pseudos et l’annuaire sont réservés aux membres du serveur Discord."
              ) : (
                <>
                  <a href={auth} className="text-gold underline underline-offset-4">
                    Connecte-toi avec Discord
                  </a>{" "}
                  pour voir les membres et ta place dans chaque classement.
                </>
              )}
            </p>
          )}
          {myRank && !dir && (
            <div className="border-y border-gold/25 bg-gold/5 px-5 py-3 text-sm text-gold">
              Ton rang global · <strong>#{myRank.rank}</strong> sur {number(board.length)} ·{" "}
              {amount(metric, myRank.values[metric])} {metric !== "voice" && metrics[metric].unit}
            </div>
          )}
          {count > 0 ? (
            <div>
              <div className={`flex justify-between px-5 py-3 ${tag}`}>
                <span>{dir ? "Membre" : "Rang global"}</span>
                <span>{dir ? "Rôles publics" : metrics[metric].unit}</span>
              </div>
              {dir
                ? directory.slice(offset, offset + pageSize).map((member) => (
                    <div
                      className="flex items-center gap-3 border-t border-iron-line px-5 py-3"
                      key={member.id}
                    >
                      <Avatar member={member} />
                      <div className="min-w-0 flex-1 truncate">
                        <b>{nameOf(member)}</b>
                        <div className="truncate text-sm text-[#c2b9a9]">@{member.username}</div>
                      </div>
                      <span className="max-w-[42%] text-right text-sm">
                        {roles
                          .filter((r) => member.roles.includes(r.id))
                          .map((r) => r.label)
                          .join(" · ") || "Membre"}
                      </span>
                    </div>
                  ))
                : filtered.slice(offset, offset + pageSize).map(({ id, rank, values }, index) => {
                    const member = me && members.get(id);
                    return (
                      <div
                        key={offset + index}
                        className={`flex items-center gap-2 border-t border-iron-line px-4 py-3 sm:gap-4 sm:px-6 ${id === me?.id ? "bg-gold/5" : ""}`}
                      >
                        <strong
                          className={`min-w-9 font-tech ${rank <= 3 ? "text-gold" : "text-steel-light"}`}
                        >
                          #{rank}
                        </strong>
                        {member ? (
                          <Avatar member={member} />
                        ) : (
                          <Users size={17} className="text-steel-light" />
                        )}
                        <span className="min-w-0 flex-1 truncate">
                          {member ? nameOf(member) : "Membre"}
                          {id === me?.id && <span className="text-gold"> · toi</span>}
                        </span>
                        <span className="text-right font-tech tabular-nums">
                          {amount(metric, values[metric])}
                          {metric === "correct" && (
                            <span className="block text-xs text-[#c2b9a9]">
                              {Math.round((100 * values.correct) / values.attempts)} %
                            </span>
                          )}
                        </span>
                      </div>
                    );
                  })}
              {pages > 1 && (
                <div className="flex items-center justify-center gap-4 border-t border-iron-line p-4">
                  {page > 1 && (
                    <Link prefetch={false} aria-label="Page précédente" href={link({ page: page - 1 })}>
                      <ChevronLeft />
                    </Link>
                  )}
                  {page} / {pages}
                  {page < pages && (
                    <Link prefetch={false} aria-label="Page suivante" href={link({ page: page + 1 })}>
                      <ChevronRight />
                    </Link>
                  )}
                </div>
              )}
            </div>
          ) : (
            <div className="px-5 py-10 text-center">
              <Trophy size={28} className="mx-auto mb-4 text-gold" />
              <p className="font-display text-xl font-semibold">
                {q || role
                  ? "Aucun membre trouvé"
                  : activity
                    ? "Le classement est encore vide"
                    : "Classement indisponible"}
              </p>
              <p className="mx-auto mt-2 max-w-md text-[#c2b9a9]">
                {q || role
                  ? "Modifie ta recherche ou efface les filtres."
                  : !activity
                    ? "Les scores apparaîtront dès la synchronisation du bot."
                    : {
                        messages: "Écris dans un salon public du Discord pour te classer.",
                        voice: "Rejoins un salon vocal public pour faire démarrer ton compteur.",
                        correct: "Lance /quiz sur Discord et trouve la bonne réponse.",
                        days: "Un message, une réponse au quiz ou un passage en vocal suffit pour participer.",
                      }[metric]}
              </p>
            </div>
          )}
        </section>
        <aside className="min-w-0 space-y-5">
          {!dir && period > 1 && hasTrend && (
            <ActivityChart
              key={metric + period}
              unit={unit}
              values={trend.map(([day, row]) => ({
                day: dayFmt.format(Date.parse(day)),
                score: row[metric],
                label: amount(metric, row[metric]),
              }))}
            />
          )}
          <section className="border border-iron-line bg-iron p-5">
            <h2 className="font-display text-xl font-semibold">Rôles publics</h2>
            <p className="mt-1 mb-5 text-sm text-[#c2b9a9]">Un membre peut avoir plusieurs rôles.</p>
            {roles.length ? (
              roles.map((r) => {
                const bar = (
                  <>
                    <span className="flex justify-between gap-4">
                      <span>{r.label}</span>
                      <b className="font-tech">{number(r.count)}</b>
                    </span>
                    <span className="mt-2 block h-1 bg-iron-line">
                      <span
                        className="block h-full bg-gold"
                        style={{ width: (100 * r.count) / roles[0].count + "%" }}
                      />
                    </span>
                  </>
                );
                return me ? (
                  <Link
                    key={r.key}
                    prefetch={false}
                    href={link({ tri: "membres", role: r.key, q: "" })}
                    className="mb-3 block text-sm hover:text-gold"
                  >
                    {bar}
                  </Link>
                ) : (
                  <div key={r.key} className="mb-3 text-sm">
                    {bar}
                  </div>
                );
              })
            ) : (
              <p className="text-sm">
                {ready ? "Aucun rôle public attribué." : "Répartition indisponible."}
              </p>
            )}
          </section>
        </aside>
      </div>
      <details className="mt-6 border-y border-iron-line py-5 text-sm text-[#c2b9a9]">
        <summary className="cursor-pointer font-semibold text-bone">
          Comment sont calculés les classements ?
        </summary>
        <div className="mt-3 max-w-3xl space-y-2 leading-relaxed">
          <p>
            Les jours suivent l’heure de Paris, aujourd’hui inclus. Seuls les membres actuels comptent.
            Les ex æquo partagent le même rang. Les filtres conservent le rang global.
          </p>
          <p>
            Le bot compte les messages acceptés des salons texte publics et la durée de présence dans les
            vocaux publics. Les bots, les tickets, le compteur, les espaces privés et le salon AFK sont
            exclus. L’audio et les textes ne sont pas enregistrés par ces compteurs.
          </p>
          <p>
            Chaque bonne réponse à /quiz vaut un point. Le pourcentage indique la part de bonnes réponses
            parmi toutes tes tentatives. Chaque jour avec un message, une présence vocale ou une réponse
            au quiz compte une fois pour l’assiduité.
          </p>
          <p>
            Les rôles du serveur excluent les intégrations et @everyone. Seuls les rôles publics
            attribués figurent dans la répartition.{" "}
            <Link className="text-gold" href="/confidentialite">
              Confidentialité
            </Link>
          </p>
        </div>
      </details>
    </main>
  );
}
