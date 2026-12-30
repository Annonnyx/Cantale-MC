import net from "node:net";

/**
 * Publication Redis (RESP) vers le plugin Minecraft.
 * Canaux alignés sur `RedisChannels` côté Java.
 * Variables : CANTALE_REDIS_HOST, CANTALE_REDIS_PORT, CANTALE_REDIS_PASSWORD.
 * Aucun secret n'est écrit dans les logs. Si Redis est absent, l'INSERT SQL reste l'archive
 * et ce module n'invente pas de polling.
 */

const CHAT_WEB_TO_MC = "cantale:chat:web2mc";
const ADMIN_ACTIONS = "cantale:admin:actions";

function readEnv(name: string): string | null {
  const value = process.env[name];
  if (typeof value !== "string") return null;
  const trimmed = value.trim();
  return trimmed.length > 0 ? trimmed : null;
}

function encode(parts: string[]): Buffer {
  const buffers: Buffer[] = [Buffer.from(`*${parts.length}\r\n`)];
  for (const part of parts) {
    const body = Buffer.from(part, "utf8");
    buffers.push(Buffer.from(`$${body.length}\r\n`));
    buffers.push(body);
    buffers.push(Buffer.from("\r\n"));
  }
  return Buffer.concat(buffers);
}

export type WebChatPublish = {
  id: number;
  playerUuid: string;
  playerName: string;
  message: string;
  factionId: number | null;
};

export type AdminActionPublish = {
  id: number;
  type: string;
  targetUuid: string | null;
  targetName: string | null;
  payload: string | null;
  actorDiscordId: string;
};

export function publishWebChat(body: WebChatPublish): Promise<void> {
  return publish(CHAT_WEB_TO_MC, JSON.stringify(body));
}

export function publishAdminAction(body: AdminActionPublish): Promise<void> {
  return publish(ADMIN_ACTIONS, JSON.stringify(body));
}

function publish(channel: string, message: string): Promise<void> {
  const host = readEnv("CANTALE_REDIS_HOST");
  if (!host) throw new Error("Relais Redis non configuré");
  const port = Number(readEnv("CANTALE_REDIS_PORT") ?? 6379);
  if (!Number.isInteger(port) || port < 1 || port > 65535) throw new Error("Port Redis invalide");
  const password = readEnv("CANTALE_REDIS_PASSWORD");

  return new Promise((resolve, reject) => {
    const socket = net.connect({ host, port });
    let settled = false;
    let authenticating = Boolean(password);
    let response = "";
    const finish = (error?: string) => {
      if (settled) return;
      settled = true;
      clearTimeout(timer);
      socket.destroy();
      if (error) reject(new Error(error));
      else resolve();
    };
    const timer = setTimeout(() => finish("Délai du relais Redis dépassé"), 1500);
    const send = () => socket.write(encode(["PUBLISH", channel, message]));
    socket.on("error", () => finish("Relais Redis indisponible"));
    socket.on("close", () => finish("Réponse Redis incomplète"));
    socket.on("connect", () => {
      if (password) socket.write(encode(["AUTH", password]));
      else send();
    });
    socket.setEncoding("utf8");
    socket.on("data", (chunk) => {
      response += chunk;
      if (response.length > 1024) return finish("Réponse Redis invalide");
      if (!response.endsWith("\r\n")) return;
      if (authenticating) {
        if (response !== "+OK\r\n") return finish("Authentification Redis refusée");
        authenticating = false;
        response = "";
        send();
        return;
      }
      // PUBLISH renvoie le nombre de clients abonnés. Zéro signifie que le message est perdu.
      if (!/^:[1-9][0-9]*\r\n$/.test(response)) return finish("Aucun relais Redis confirmé");
      finish();
    });
  });
}
