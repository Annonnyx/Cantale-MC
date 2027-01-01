import type { ResultSetHeader } from "mysql2/promise";
import { unstable_cache } from "next/cache";
import {
  CMS_BLOCKS_PER_SECTION_MAX,
  CMS_SECTIONS_MAX,
  isCmsBlockType,
  parseCmsPayload,
  slugifyCmsTitle,
  type CmsBlock,
  type CmsBlockPayload,
  type CmsBlockType,
  type CmsSection,
} from "@/lib/cms";
import { query, type SqlValue } from "../db";

/**
 * CMS vitrine — tables web-only, créées paresseusement comme
 * `web_faction_settings`. Le plugin les recrée aussi au boot MySQL.
 */

const CREATE_SECTIONS = `
  CREATE TABLE IF NOT EXISTS web_cms_sections (
    id INT NOT NULL AUTO_INCREMENT,
    title VARCHAR(180) NOT NULL,
    slug VARCHAR(180) NOT NULL,
    published TINYINT(1) NOT NULL DEFAULT 0,
    show_on_home TINYINT(1) NOT NULL DEFAULT 1,
    sort_order INT NOT NULL DEFAULT 0,
    created_at INT NOT NULL,
    updated_at INT NOT NULL,
    created_by VARCHAR(32) NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uq_cms_sections_slug (slug),
    KEY idx_cms_sections_pub_order (published, sort_order)
  ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
`;

const CREATE_BLOCKS = `
  CREATE TABLE IF NOT EXISTS web_cms_blocks (
    id INT NOT NULL AUTO_INCREMENT,
    section_id INT NOT NULL,
    block_type VARCHAR(24) NOT NULL,
    sort_order INT NOT NULL DEFAULT 0,
    payload_json TEXT NOT NULL,
    created_at INT NOT NULL,
    updated_at INT NOT NULL,
    PRIMARY KEY (id),
    KEY idx_cms_blocks_section_order (section_id, sort_order),
    CONSTRAINT fk_cms_blocks_section
      FOREIGN KEY (section_id) REFERENCES web_cms_sections(id) ON DELETE CASCADE
  ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
`;

const CREATE_MEDIA = `
  CREATE TABLE IF NOT EXISTS web_cms_media (
    id INT NOT NULL AUTO_INCREMENT,
    mime VARCHAR(64) NOT NULL,
    filename VARCHAR(180) NOT NULL,
    bytes MEDIUMBLOB NOT NULL,
    byte_size INT NOT NULL,
    created_at INT NOT NULL,
    created_by VARCHAR(32) NULL,
    PRIMARY KEY (id)
  ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
`;

export const CMS_CACHE_TAG = "cms-public";
const MEDIA_QUERY_TIMEOUT_MS = 20_000;

let tablesReady: Promise<void> | null = null;

async function execute(sql: string, params: Record<string, SqlValue> = {}, timeoutMs?: number) {
  return (await query<never>(sql, params, timeoutMs)) as unknown as ResultSetHeader;
}

function ensureCmsTables(): Promise<void> {
  if (!tablesReady) {
    tablesReady = (async () => {
      await execute(CREATE_SECTIONS);
      await execute(CREATE_BLOCKS);
      await execute(CREATE_MEDIA);
    })().catch((error) => {
      tablesReady = null;
      throw error;
    });
  }
  return tablesReady;
}

type SectionRow = {
  id: number;
  title: string;
  slug: string;
  published: number;
  show_on_home: number;
  sort_order: number;
  created_at: number;
  updated_at: number;
};

type BlockRow = {
  id: number;
  section_id: number;
  block_type: string;
  sort_order: number;
  payload_json: string;
};

function parseStoredPayload(type: CmsBlockType, raw: string): CmsBlockPayload | null {
  try {
    const parsed = parseCmsPayload(type, JSON.parse(raw) as unknown);
    return parsed.ok ? parsed.payload : null;
  } catch {
    return null;
  }
}

function toBlock(row: BlockRow): CmsBlock | null {
  if (!isCmsBlockType(row.block_type)) return null;
  const payload = parseStoredPayload(row.block_type, row.payload_json);
  if (!payload) return null;
  return {
    id: Number(row.id),
    sectionId: Number(row.section_id),
    type: row.block_type,
    sortOrder: Number(row.sort_order),
    payload,
  };
}

function toSection(row: SectionRow, blocks: CmsBlock[]): CmsSection {
  return {
    id: Number(row.id),
    title: row.title,
    slug: row.slug,
    published: Number(row.published) === 1,
    showOnHome: Number(row.show_on_home) === 1,
    sortOrder: Number(row.sort_order),
    createdAt: Number(row.created_at),
    updatedAt: Number(row.updated_at),
    blocks,
  };
}

async function loadBlocksForSections(sectionIds: number[]): Promise<Map<number, CmsBlock[]>> {
  const map = new Map<number, CmsBlock[]>();
  if (sectionIds.length === 0) return map;
  const keys = sectionIds.map((_, i) => `:id${i}`);
  const params: Record<string, SqlValue> = {};
  sectionIds.forEach((id, i) => {
    params[`id${i}`] = id;
  });
  const rows = await query<BlockRow>(
    `SELECT id, section_id, block_type, sort_order, payload_json
     FROM web_cms_blocks
     WHERE section_id IN (${keys.join(", ")})
     ORDER BY sort_order ASC, id ASC`,
    params,
  );
  for (const row of rows) {
    const block = toBlock(row);
    if (!block) continue;
    const list = map.get(block.sectionId) ?? [];
    list.push(block);
    map.set(block.sectionId, list);
  }
  return map;
}

async function loadSections(publishedOnly: boolean): Promise<CmsSection[]> {
  await ensureCmsTables();
  const rows = await query<SectionRow>(
    publishedOnly
      ? `SELECT id, title, slug, published, show_on_home, sort_order, created_at, updated_at
         FROM web_cms_sections
         WHERE published = 1
         ORDER BY sort_order ASC, id ASC`
      : `SELECT id, title, slug, published, show_on_home, sort_order, created_at, updated_at
         FROM web_cms_sections
         ORDER BY sort_order ASC, id ASC`,
  );
  const blocks = await loadBlocksForSections(rows.map((row) => Number(row.id)));
  return rows.map((row) => toSection(row, blocks.get(Number(row.id)) ?? []));
}

export async function listCmsSectionsForAdmin(): Promise<CmsSection[]> {
  return loadSections(false);
}

async function loadPublishedSections(): Promise<CmsSection[]> {
  return loadSections(true);
}

export function listPublishedCmsSections(): Promise<CmsSection[]> {
  return unstable_cache(loadPublishedSections, ["cms-published-sections"], {
    tags: [CMS_CACHE_TAG],
    revalidate: 30,
  })();
}

export async function listPublishedHomeCmsSections(): Promise<CmsSection[]> {
  const sections = await listPublishedCmsSections();
  return sections.filter((section) => section.showOnHome);
}

async function uniqueSlug(base: string, excludeId?: number): Promise<string> {
  const root = slugifyCmsTitle(base);
  for (let i = 0; i < 50; i += 1) {
    const slug = i === 0 ? root : `${root}-${i + 1}`;
    const rows = await query<{ id: number }>(
      excludeId
        ? `SELECT id FROM web_cms_sections WHERE slug = :slug AND id <> :excludeId LIMIT 1`
        : `SELECT id FROM web_cms_sections WHERE slug = :slug LIMIT 1`,
      excludeId ? { slug, excludeId } : { slug },
    );
    if (rows.length === 0) return slug;
  }
  return `${root}-${Date.now()}`;
}

export async function createCmsSection(input: {
  title: string;
  showOnHome: boolean;
  createdBy: string | null;
}): Promise<CmsSection> {
  await ensureCmsTables();
  const countRows = await query<{ n: number }>(`SELECT COUNT(*) AS n FROM web_cms_sections`);
  if (Number(countRows[0]?.n ?? 0) >= CMS_SECTIONS_MAX) {
    throw new Error(`Maximum ${CMS_SECTIONS_MAX} rubriques.`);
  }
  const title = input.title.trim();
  const slug = await uniqueSlug(title);
  const orderRows = await query<{ m: number | null }>(
    `SELECT MAX(sort_order) AS m FROM web_cms_sections`,
  );
  const sortOrder = Number(orderRows[0]?.m ?? -1) + 1;
  const result = await execute(
    `INSERT INTO web_cms_sections
      (title, slug, published, show_on_home, sort_order, created_at, updated_at, created_by)
     VALUES
      (:title, :slug, 0, :showOnHome, :sortOrder, UNIX_TIMESTAMP(), UNIX_TIMESTAMP(), :createdBy)`,
    {
      title,
      slug,
      showOnHome: input.showOnHome ? 1 : 0,
      sortOrder,
      createdBy: input.createdBy,
    },
  );
  const id = Number(result.insertId);
  const sections = await listCmsSectionsForAdmin();
  const created = sections.find((section) => section.id === id);
  if (!created) throw new Error("Rubrique créée introuvable.");
  return created;
}

export async function updateCmsSection(
  id: number,
  patch: { title?: string; published?: boolean; showOnHome?: boolean },
): Promise<CmsSection | null> {
  await ensureCmsTables();
  const existing = await query<SectionRow>(
    `SELECT id, title, slug, published, show_on_home, sort_order, created_at, updated_at
     FROM web_cms_sections WHERE id = :id LIMIT 1`,
    { id },
  );
  if (!existing[0]) return null;

  const title = patch.title !== undefined ? patch.title.trim() : existing[0].title;
  const slug = patch.title !== undefined ? await uniqueSlug(title, id) : existing[0].slug;
  const published = patch.published !== undefined ? (patch.published ? 1 : 0) : existing[0].published;
  const showOnHome =
    patch.showOnHome !== undefined ? (patch.showOnHome ? 1 : 0) : existing[0].show_on_home;

  await execute(
    `UPDATE web_cms_sections
     SET title = :title, slug = :slug, published = :published, show_on_home = :showOnHome,
         updated_at = UNIX_TIMESTAMP()
     WHERE id = :id`,
    { id, title, slug, published, showOnHome },
  );
  const sections = await listCmsSectionsForAdmin();
  return sections.find((section) => section.id === id) ?? null;
}

export async function deleteCmsSection(id: number): Promise<boolean> {
  await ensureCmsTables();
  await execute(`DELETE FROM web_cms_blocks WHERE section_id = :id`, { id });
  const result = await execute(`DELETE FROM web_cms_sections WHERE id = :id`, { id });
  return result.affectedRows > 0;
}

export async function reorderCmsSections(ids: number[]): Promise<void> {
  await ensureCmsTables();
  for (let i = 0; i < ids.length; i += 1) {
    await execute(
      `UPDATE web_cms_sections SET sort_order = :sortOrder, updated_at = UNIX_TIMESTAMP() WHERE id = :id`,
      { id: ids[i], sortOrder: i },
    );
  }
}

export async function createCmsBlock(input: {
  sectionId: number;
  type: CmsBlockType;
  payload: CmsBlockPayload;
}): Promise<CmsBlock> {
  await ensureCmsTables();
  const section = await query<{ id: number }>(
    `SELECT id FROM web_cms_sections WHERE id = :id LIMIT 1`,
    { id: input.sectionId },
  );
  if (!section[0]) throw new Error("Rubrique introuvable.");
  const countRows = await query<{ n: number }>(
    `SELECT COUNT(*) AS n FROM web_cms_blocks WHERE section_id = :sectionId`,
    { sectionId: input.sectionId },
  );
  if (Number(countRows[0]?.n ?? 0) >= CMS_BLOCKS_PER_SECTION_MAX) {
    throw new Error(`Maximum ${CMS_BLOCKS_PER_SECTION_MAX} blocs par rubrique.`);
  }
  const orderRows = await query<{ m: number | null }>(
    `SELECT MAX(sort_order) AS m FROM web_cms_blocks WHERE section_id = :sectionId`,
    { sectionId: input.sectionId },
  );
  const sortOrder = Number(orderRows[0]?.m ?? -1) + 1;
  const result = await execute(
    `INSERT INTO web_cms_blocks
      (section_id, block_type, sort_order, payload_json, created_at, updated_at)
     VALUES
      (:sectionId, :type, :sortOrder, :payloadJson, UNIX_TIMESTAMP(), UNIX_TIMESTAMP())`,
    {
      sectionId: input.sectionId,
      type: input.type,
      sortOrder,
      payloadJson: JSON.stringify(input.payload),
    },
  );
  await execute(`UPDATE web_cms_sections SET updated_at = UNIX_TIMESTAMP() WHERE id = :id`, {
    id: input.sectionId,
  });
  return {
    id: Number(result.insertId),
    sectionId: input.sectionId,
    type: input.type,
    sortOrder,
    payload: input.payload,
  };
}

export async function updateCmsBlock(
  id: number,
  payload: CmsBlockPayload,
): Promise<CmsBlock | null> {
  await ensureCmsTables();
  const rows = await query<BlockRow>(
    `SELECT id, section_id, block_type, sort_order, payload_json
     FROM web_cms_blocks WHERE id = :id LIMIT 1`,
    { id },
  );
  const row = rows[0];
  if (!row || !isCmsBlockType(row.block_type)) return null;
  await execute(
    `UPDATE web_cms_blocks
     SET payload_json = :payloadJson, updated_at = UNIX_TIMESTAMP()
     WHERE id = :id`,
    { id, payloadJson: JSON.stringify(payload) },
  );
  await execute(`UPDATE web_cms_sections SET updated_at = UNIX_TIMESTAMP() WHERE id = :sectionId`, {
    sectionId: Number(row.section_id),
  });
  return {
    id,
    sectionId: Number(row.section_id),
    type: row.block_type,
    sortOrder: Number(row.sort_order),
    payload,
  };
}

export async function deleteCmsBlock(id: number): Promise<boolean> {
  await ensureCmsTables();
  const rows = await query<{ section_id: number }>(
    `SELECT section_id FROM web_cms_blocks WHERE id = :id LIMIT 1`,
    { id },
  );
  const result = await execute(`DELETE FROM web_cms_blocks WHERE id = :id`, { id });
  if (rows[0]) {
    await execute(`UPDATE web_cms_sections SET updated_at = UNIX_TIMESTAMP() WHERE id = :sectionId`, {
      sectionId: Number(rows[0].section_id),
    });
  }
  return result.affectedRows > 0;
}

export async function reorderCmsBlocks(sectionId: number, ids: number[]): Promise<void> {
  await ensureCmsTables();
  for (let i = 0; i < ids.length; i += 1) {
    await execute(
      `UPDATE web_cms_blocks
       SET sort_order = :sortOrder, updated_at = UNIX_TIMESTAMP()
       WHERE id = :id AND section_id = :sectionId`,
      { id: ids[i], sortOrder: i, sectionId },
    );
  }
  await execute(`UPDATE web_cms_sections SET updated_at = UNIX_TIMESTAMP() WHERE id = :sectionId`, {
    sectionId,
  });
}

export async function insertCmsMedia(input: {
  mime: string;
  filename: string;
  bytes: Buffer;
  createdBy: string | null;
}): Promise<{ id: number; url: string; mime: string }> {
  await ensureCmsTables();
  const result = await execute(
    `INSERT INTO web_cms_media (mime, filename, bytes, byte_size, created_at, created_by)
     VALUES (:mime, :filename, :bytes, :byteSize, UNIX_TIMESTAMP(), :createdBy)`,
    {
      mime: input.mime,
      filename: input.filename.slice(0, 180),
      bytes: input.bytes,
      byteSize: input.bytes.length,
      createdBy: input.createdBy,
    },
    MEDIA_QUERY_TIMEOUT_MS,
  );
  const id = Number(result.insertId);
  return { id, url: `/media/${id}`, mime: input.mime };
}

export async function getCmsMedia(
  id: number,
): Promise<{ mime: string; filename: string; bytes: Buffer } | null> {
  await ensureCmsTables();
  const rows = await query<{ mime: string; filename: string; bytes: Buffer }>(
    `SELECT mime, filename, bytes FROM web_cms_media WHERE id = :id LIMIT 1`,
    { id },
    MEDIA_QUERY_TIMEOUT_MS,
  );
  const row = rows[0];
  if (!row) return null;
  const bytes = Buffer.isBuffer(row.bytes) ? row.bytes : Buffer.from(row.bytes);
  return { mime: row.mime, filename: row.filename, bytes };
}

export async function getCmsBlockType(id: number): Promise<CmsBlockType | null> {
  await ensureCmsTables();
  const rows = await query<{ block_type: string }>(
    `SELECT block_type FROM web_cms_blocks WHERE id = :id LIMIT 1`,
    { id },
  );
  const type = rows[0]?.block_type;
  return isCmsBlockType(type) ? type : null;
}
