import { CSV_BATCH_SIZE } from '../config/constants';
import { normalizeFacebookUrl } from './urlNormalizer';

export interface CsvPageRow {
  rowNumber: number;
  name: string;
  category: string;
  facebookUrl: string;
  description?: string;
  phone?: string;
  location?: string;
  isSponsored: boolean;
  isEmerging: boolean;
}

export interface ParsedCsvRowResult {
  rowNumber: number;
  status: 'valid' | 'invalid' | 'duplicate_in_csv';
  error?: string;
  data?: CsvPageRow;
  normalizedUrl?: string;
  normalizedFbKey?: string;
}

/**
 * Minimal RFC-4180 CSV parser supporting quoted fields and escaped quotes ("").
 */
export function parseCsvLines(csvContent: string): string[][] {
  const rows: string[][] = [];
  let currentRow: string[] = [];
  let currentField = '';
  let inQuotes = false;

  for (let i = 0; i < csvContent.length; i++) {
    const ch = csvContent[i];
    const next = csvContent[i + 1];

    if (inQuotes) {
      if (ch === '"' && next === '"') {
        currentField += '"';
        i++;
      } else if (ch === '"') {
        inQuotes = false;
      } else {
        currentField += ch;
      }
      continue;
    }

    if (ch === '"') {
      inQuotes = true;
    } else if (ch === ',') {
      currentRow.push(currentField.trim());
      currentField = '';
    } else if (ch === '\r' && next === '\n') {
      currentRow.push(currentField.trim());
      rows.push(currentRow);
      currentRow = [];
      currentField = '';
      i++;
    } else if (ch === '\n' || ch === '\r') {
      currentRow.push(currentField.trim());
      rows.push(currentRow);
      currentRow = [];
      currentField = '';
    } else {
      currentField += ch;
    }
  }

  if (currentField.length > 0 || currentRow.length > 0) {
    currentRow.push(currentField.trim());
    rows.push(currentRow);
  }

  return rows.filter((row) => row.some((cell) => cell.length > 0));
}

function parseBooleanCell(raw: string | undefined): boolean {
  if (!raw) return false;
  const val = raw.trim().toLowerCase();
  return val === 'true' || val === '1' || val === 'yes' || val === 'y';
}

/**
 * Parses and validates CSV rows for bulk page import, detecting in-file duplicates
 * via `normalizeFacebookUrl`.
 */
export function parsePagesCsv(csvContent: string): ParsedCsvRowResult[] {
  const rows = parseCsvLines(csvContent);
  if (rows.length < 2) {
    return [];
  }

  const headers = rows[0].map((h) => h.toLowerCase().trim());
  const indexOf = (name: string) => headers.indexOf(name);

  const nameIdx = indexOf('name');
  const categoryIdx = indexOf('category');
  const urlIdx = indexOf('facebookurl') !== -1 ? indexOf('facebookurl') : indexOf('facebook_url');
  const descIdx = indexOf('description');
  const phoneIdx = indexOf('phone');
  const locationIdx = indexOf('location');
  const sponsoredIdx = indexOf('issponsored') !== -1 ? indexOf('issponsored') : indexOf('is_sponsored');
  const emergingIdx = indexOf('isemerging') !== -1 ? indexOf('isemerging') : indexOf('is_emerging');

  if (nameIdx === -1 || categoryIdx === -1 || urlIdx === -1) {
    throw new Error('CSV must contain required headers: name, category, facebookUrl (or facebook_url).');
  }

  const seenKeys = new Set<string>();
  const results: ParsedCsvRowResult[] = [];

  for (let i = 1; i < rows.length; i++) {
    const row = rows[i];
    const rowNumber = i + 1;
    const name = row[nameIdx]?.trim() ?? '';
    const category = row[categoryIdx]?.trim() ?? '';
    const facebookUrl = row[urlIdx]?.trim() ?? '';

    if (!name || !category || !facebookUrl) {
      results.push({
        rowNumber,
        status: 'invalid',
        error: 'Missing required field (name, category, or facebookUrl).',
      });
      continue;
    }

    let normalized;
    try {
      normalized = normalizeFacebookUrl(facebookUrl);
    } catch (err) {
      results.push({
        rowNumber,
        status: 'invalid',
        error: err instanceof Error ? err.message : 'Invalid Facebook URL.',
      });
      continue;
    }

    if (seenKeys.has(normalized.normalizedFbKey)) {
      results.push({
        rowNumber,
        status: 'duplicate_in_csv',
        normalizedUrl: normalized.normalizedUrl,
        normalizedFbKey: normalized.normalizedFbKey,
        error: `Duplicate Facebook URL inside CSV (key: ${normalized.normalizedFbKey}).`,
      });
      continue;
    }

    seenKeys.add(normalized.normalizedFbKey);

    results.push({
      rowNumber,
      status: 'valid',
      normalizedUrl: normalized.normalizedUrl,
      normalizedFbKey: normalized.normalizedFbKey,
      data: {
        rowNumber,
        name,
        category,
        facebookUrl,
        description: descIdx !== -1 ? row[descIdx]?.trim() || undefined : undefined,
        phone: phoneIdx !== -1 ? row[phoneIdx]?.trim() || undefined : undefined,
        location: locationIdx !== -1 ? row[locationIdx]?.trim() || undefined : undefined,
        isSponsored: sponsoredIdx !== -1 ? parseBooleanCell(row[sponsoredIdx]) : false,
        isEmerging: emergingIdx !== -1 ? parseBooleanCell(row[emergingIdx]) : false,
      },
    });
  }

  return results;
}

/**
 * Splits an array into chunks of max size (default 400 for Firestore batch writes).
 */
export function chunkArray<T>(items: T[], chunkSize: number = CSV_BATCH_SIZE): T[][] {
  if (chunkSize <= 0) {
    throw new Error('chunkSize must be greater than 0.');
  }
  const chunks: T[][] = [];
  for (let i = 0; i < items.length; i += chunkSize) {
    chunks.push(items.slice(i, i + chunkSize));
  }
  return chunks;
}
