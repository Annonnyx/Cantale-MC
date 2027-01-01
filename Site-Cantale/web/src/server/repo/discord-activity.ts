import { aggregateActivity, datesForPeriod, parisDay, type DailyRow } from "@/lib/discord-activity";
import { env, DISCORD_ROLES } from "../env";
import { listGuildMembers } from "../discord";
import { getSessionDiscordUser } from "../session";
import { query } from "../db";
import { cachedQuery } from "../cache";

type Status = { since_ms: number; updated_ms: number; in_voice: number };
type Guild = {
  approximate_presence_count?: number;
  approximate_member_count?: number;
  premium_subscription_count?: number;
  roles?: Array<{ id: string; managed: boolean }>;
};

async function guildOverview(id: string) {
  const token = env.discordBotToken;
  if (!token) return null;
  const response = await fetch(`https://discord.com/api/v10/guilds/${id}?with_counts=true`, {
    headers: { Authorization: `Bot ${token}` },
    cache: "no-store",
    signal: AbortSignal.timeout(4000),
  });
  if (!response.ok) return null;
  const data = (await response.json()) as Guild;
  return {
    online: data.approximate_presence_count,
    accounts: data.approximate_member_count,
    boosts: data.premium_subscription_count,
    roles: data.roles?.filter((role) => role.id !== id && !role.managed).length,
  };
}

async function counts(guild: string, start: string, end: string) {
  const [status] = await query<Status>(
    "SELECT since_ms, updated_ms, in_voice FROM discord_activity_status WHERE guild_id=:guild",
    { guild },
  );
  if (!status) return null;
  const rows = await query<DailyRow>(
    `SELECT member_id, DATE_FORMAT(activity_day, '%Y-%m-%d') AS day, messages, voice_ms, attempts, correct
       FROM discord_activity_daily
      WHERE guild_id=:guild AND activity_day BETWEEN :start AND :end`,
    { guild, start, end },
  );
  return { rows, status };
}

// Rôles publics de l’équipe, des royaumes et du menu de notifications Discord.
function publicRoles() {
  return [
    { key: "fondateur", label: "Fondateur", id: DISCORD_ROLES.fondateur },
    { key: "cofondateur", label: "Co-fondateur", id: DISCORD_ROLES.coFondateur },
    { key: "direction", label: "Direction", id: DISCORD_ROLES.directeur },
    { key: "admin", label: "Administration", id: env.discordRoleAdmin },
    { key: "moderation", label: "Modération", id: env.discordRoleModo },
    { key: "dev", label: "Développement", id: env.discordRoleDeveloppeur },
    { key: "support", label: "Support", id: env.discordRoleSupport },
    { key: "build", label: "Builders", id: env.discordRoleBuilder },
    { key: "graphisme", label: "Graphistes", id: env.discordRoleGraphiste },
    { key: "montage", label: "Montage", id: env.discordRoleMonteur },
    { key: "creation", label: "Créateurs", id: env.discordRoleCreator },
    { key: "partenaires", label: "Partenaires", id: env.discordRolePartenaire },
    { key: "chefs", label: "Chefs de royaume", id: DISCORD_ROLES.leader },
    { key: "annonces", label: "Annonces", id: "1504910684998074459" },
    { key: "events", label: "Événements", id: "1504910718338597089" },
    { key: "tournois", label: "Tournois", id: "1504910922479833309" },
    { key: "nouveautes", label: "Mises à jour", id: "1504910823406174522" },
    { key: "royaumes", label: "Membres de royaumes", id: DISCORD_ROLES.hasFaction },
  ];
}

export async function getCommunity(days: number) {
  const guild = env.discordGuildId;
  const dates = datesForPeriod(days, new Date());
  const first = dates[0];
  const last = dates[dates.length - 1];
  // La session et les droits restent hors du cache partagé.
  const [viewer, roster, overview, activity] = await Promise.all([
    getSessionDiscordUser(),
    listGuildMembers(),
    guild
      ? cachedQuery(["discord-guild", guild], 60, () => guildOverview(guild)).catch(() => null)
      : null,
    guild
      ? cachedQuery(["discord-activity", guild, first, last], 30, () =>
          counts(guild, first, last),
        ).catch(() => null)
      : null,
  ]);
  const people = roster.filter((m) => !m.bot);
  const members = new Map(people.map((m) => [m.id, m]));
  const me = viewer ? members.get(viewer.id) : undefined;
  const roles = publicRoles()
    .flatMap(({ key, label, id }) => {
      if (!id) return [];
      const count = people.filter((m) => m.roles.includes(id)).length;
      return count ? [{ key, label, id, count }] : [];
    })
    .sort((a, b) => b.count - a.count);
  const arrivals = people.filter((m) => m.joinedAt && parisDay(new Date(m.joinedAt)) >= first).length;
  return {
    authenticated: !!viewer,
    me,
    roles,
    members,
    overview,
    arrivals,
    bots: roster.length - people.length,
    ready: roster.length > 0,
    status: activity?.status,
    fresh: !!activity && Date.now() - activity.status.updated_ms < 150_000,
    dates,
    activity:
      activity && roster.length
        ? aggregateActivity(activity.rows, new Set(members.keys()), dates)
        : null,
  };
}
