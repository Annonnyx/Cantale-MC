/** True si MySQL signale une table ou une colonne absente (schéma S1 pas encore migré). */
export function isMissingSqlObject(error: unknown): boolean {
  const message = error instanceof Error ? error.message.toLowerCase() : String(error).toLowerCase();
  return (
    message.includes("doesn't exist") ||
    message.includes("unknown table") ||
    message.includes("unknown column") ||
    message.includes("no such table") ||
    message.includes("er_no_such_table") ||
    message.includes("er_bad_field_error")
  );
}
