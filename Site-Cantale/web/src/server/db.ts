import mysql from "mysql2/promise";
import { resolveDatabaseConfig } from "./env";

let pool: mysql.Pool | null = null;

/** Timeout par requête : une MySQL distante muette ne doit pas geler le rendu serveur. */
const QUERY_TIMEOUT_MS = 8_000;

function getPool(): mysql.Pool {
  if (!pool) {
    const config = resolveDatabaseConfig();
    if (!config) {
      throw new Error(
        "Base de données non configurée : définir DATABASE_URL, ou DB_HOST + DB_USER + DB_PASSWORD + DB_NAME",
      );
    }

    const shared = {
      connectionLimit: 4,
      connectTimeout: 5_000,
      waitForConnections: true,
      // Plusieurs pages publiques lancent simultanément leurs agrégats et la carte.
      queueLimit: 64,
      enableKeepAlive: true,
      keepAliveInitialDelay: 0,
      namedPlaceholders: true,
      supportBigNumbers: true,
    } as const;

    pool =
      config.mode === "uri"
        ? mysql.createPool({ uri: config.uri, ...shared })
        : mysql.createPool({
            host: config.host,
            port: config.port,
            user: config.user,
            password: config.password,
            database: config.database,
            ...shared,
          });
  }
  return pool;
}

/** Les écritures liées utilisent la même connexion jusqu'à la validation. */
export async function inTransaction<T>(work: (connection: mysql.PoolConnection) => Promise<T>): Promise<T> {
  const connection = await getPool().getConnection();
  try {
    await connection.beginTransaction();
    const result = await work(connection);
    await connection.commit();
    return result;
  } catch (error) {
    try {
      await connection.rollback();
    } catch {
      connection.destroy();
    }
    throw error;
  } finally {
    connection.release();
  }
}

export type SqlValue = string | number | bigint | boolean | Date | Buffer | null;

/**
 * Accès partagé aux tables du plugin et aux files du site.
 * Règle d'or /f secret : une faction secrète reste visible (nom, page,
 * membres, stats) ; seuls ses CLAIMS sont exclus de la carte — au niveau SQL
 * (`secret_until > UNIX_TIMESTAMP()` dans repo/map.ts), jamais côté client.
 *
 * `timeoutMs` : les écritures média (BLOB) peuvent dépasser le timeout SSR
 * par défaut ; les lectures publiques gardent 8 s.
 */
export async function query<T>(
  sql: string,
  params: Record<string, SqlValue> = {},
  timeoutMs: number = QUERY_TIMEOUT_MS,
): Promise<T[]> {
  const pool = getPool();
  let expired = false;
  let timer: ReturnType<typeof setTimeout> | undefined;
  const deadline = new Promise<never>((_, reject) => {
    timer = setTimeout(() => {
      expired = true;
      reject(new Error("MySQL query timeout"));
    }, timeoutMs);
  });
  const work = pool.getConnection().then(async (connection) => {
    try {
      // Une écriture restée dans la file après expiration ne doit plus partir.
      if (expired) throw new Error("MySQL queue timeout");
      const [rows] = await connection.execute({ sql, timeout: timeoutMs }, params);
      return rows as T[];
    } finally {
      connection.release();
    }
  });
  try {
    return await Promise.race([work, deadline]);
  } finally {
    clearTimeout(timer);
  }
}
