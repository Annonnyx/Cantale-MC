import net from "node:net";
import { JAVA_PORT, SERVER_IP } from "@/lib/site-seo";

export type GameReachability = "open" | "offline" | "unreachable";

const PROBE_TIMEOUT_MS = 2_500;
const CACHE_TTL_MS = 10_000;

let cached: { at: number; value: GameReachability } | null = null;

function mapProbeError(code: string | undefined): GameReachability {
  if (code === "ECONNREFUSED" || code === "ECONNRESET") return "offline";
  return "unreachable";
}

/**
 * TCP vers le port Java public. Connection refused = process jeu absent.
 * Timeout / DNS / routage = injoignable depuis le site.
 */
export function probeGamePort(
  host = SERVER_IP,
  port = JAVA_PORT,
): Promise<GameReachability> {
  const now = Date.now();
  if (cached && now - cached.at < CACHE_TTL_MS) {
    return Promise.resolve(cached.value);
  }

  return new Promise((resolve) => {
    const socket = net.connect({ host, port });
    let settled = false;

    const finish = (value: GameReachability) => {
      if (settled) return;
      settled = true;
      socket.removeAllListeners();
      socket.destroy();
      cached = { at: Date.now(), value };
      resolve(value);
    };

    socket.setTimeout(PROBE_TIMEOUT_MS);
    socket.once("connect", () => finish("open"));
    socket.once("timeout", () => finish("unreachable"));
    socket.once("error", (error: NodeJS.ErrnoException) => {
      finish(mapProbeError(error.code));
    });
  });
}
