import { AppUser, CsvImportRow } from "./types";
import { normalizeFacebookUrl } from "./url-utils";

/**
 * Pure RFC-4180 CSV parser supporting quoted commas, escaped quotes, CRLF/LF, and BOM.
 */
export function parseCsvMatrix(rawText: string): string[][] {
  const text = rawText.replace(/^\uFEFF/, "");
  const rows: string[][] = [];
  let row: string[] = [];
  let field = "";
  let inQuotes = false;

  for (let i = 0; i < text.length; i++) {
    const char = text[i];
    const next = text[i + 1];

    if (inQuotes) {
      if (char === '"' && next === '"') {
        field += '"';
        i++;
      } else if (char === '"') {
        inQuotes = false;
      } else {
        field += char;
      }
    } else {
      if (char === '"') {
        inQuotes = true;
      } else if (char === ",") {
        row.push(field.trim());
        field = "";
      } else if (char === "\r" && next === "\n") {
        row.push(field.trim());
        if (row.some((c) => c.length > 0)) rows.push(row);
        row = [];
        field = "";
        i++;
      } else if (char === "\n" || char === "\r") {
        row.push(field.trim());
        if (row.some((c) => c.length > 0)) rows.push(row);
        row = [];
        field = "";
      } else {
        field += char;
      }
    }
  }

  row.push(field.trim());
  if (row.some((c) => c.length > 0)) rows.push(row);
  return rows;
}

export function buildBulkPreview(
  rawCsv: string,
  existingSlugs: Set<string>
): CsvImportRow[] {
  const matrix = parseCsvMatrix(rawCsv);
  if (matrix.length < 2) return [];

  const headers = matrix[0].map((h) => h.toLowerCase().trim());
  const idx = (names: string[]) => headers.findIndex((h) => names.includes(h));

  const nameCol = idx(["name", "page_name", "pagename", "title"]);
  const urlCol = idx(["facebook_url", "url", "fb_url", "facebook"]);
  const catCol = idx(["category", "cat"]);
  const subCatCol = idx(["sub_category", "subcategory", "subcat"]);
  const tagsCol = idx(["tags", "tag", "micro_tags"]);

  const seenInCsv = new Set<string>();
  const results: CsvImportRow[] = [];

  for (let i = 1; i < matrix.length; i++) {
    const line = matrix[i];
    const name = nameCol >= 0 ? line[nameCol] ?? "" : line[0] ?? "";
    const rawUrl = urlCol >= 0 ? line[urlCol] ?? "" : line[1] ?? "";
    const category = catCol >= 0 ? line[catCol] ?? "" : line[2] ?? "Uncategorized";
    const subCategory = subCatCol >= 0 ? line[subCatCol] ?? "" : line[3] ?? "General";
    const rawTags = tagsCol >= 0 ? line[tagsCol] ?? "" : line[4] ?? "";
    const tags = rawTags
      .split(/[;|]/)
      .map((t) => t.trim())
      .filter(Boolean);

    const normalized = normalizeFacebookUrl(rawUrl);

    if (!name.trim()) {
      results.push({
        rowNumber: i + 1,
        name: "(Missing name)",
        rawUrl,
        normalizedUrl: normalized.normalizedUrl,
        slug: normalized.slug,
        category,
        subCategory,
        tags,
        status: "invalid",
        issue: "Page name is required",
      });
      continue;
    }

    if (!normalized.valid) {
      results.push({
        rowNumber: i + 1,
        name,
        rawUrl,
        normalizedUrl: "",
        slug: "",
        category,
        subCategory,
        tags,
        status: "invalid",
        issue: normalized.error ?? "Invalid Facebook URL",
      });
      continue;
    }

    if (existingSlugs.has(normalized.slug)) {
      results.push({
        rowNumber: i + 1,
        name,
        rawUrl,
        normalizedUrl: normalized.normalizedUrl,
        slug: normalized.slug,
        category,
        subCategory,
        tags,
        status: "duplicate_db",
        issue: `Slug "${normalized.slug}" already exists in page_slugs`,
      });
      continue;
    }

    if (seenInCsv.has(normalized.slug)) {
      results.push({
        rowNumber: i + 1,
        name,
        rawUrl,
        normalizedUrl: normalized.normalizedUrl,
        slug: normalized.slug,
        category,
        subCategory,
        tags,
        status: "duplicate_csv",
        issue: `Duplicate URL inside this CSV`,
      });
      continue;
    }

    seenInCsv.add(normalized.slug);
    results.push({
      rowNumber: i + 1,
      name,
      rawUrl,
      normalizedUrl: normalized.normalizedUrl,
      slug: normalized.slug,
      category: category || "Uncategorized",
      subCategory: subCategory || "General",
      tags,
      status: "valid",
    });
  }

  return results;
}

export function chunkArray<T>(items: T[], chunkSize = 400): T[][] {
  const chunks: T[][] = [];
  for (let i = 0; i < items.length; i += chunkSize) {
    chunks.push(items.slice(i, i + chunkSize));
  }
  return chunks;
}

function escapeCsvCell(value: string | number | boolean): string {
  const str = String(value);
  if (/[",\n\r]/.test(str)) {
    return `"${str.replace(/"/g, '""')}"`;
  }
  return str;
}

export function exportUsersToCsv(users: AppUser[]): void {
  const headers = [
    "UID",
    "Display Name",
    "Email",
    "Status",
    "Level",
    "Points",
    "Badges",
    "Verified Reviews",
    "Rejected Proofs",
    "Approved Pages",
    "Anonymized Content Count",
    "Joined At",
  ];
  const rows = users.map((u) => [
    u.uid,
    u.displayName,
    u.isDeleted ? "redacted" : u.email,
    u.isDeleted ? "Deleted User" : "Active",
    `L${u.level}`,
    u.points,
    u.badges.join(" | "),
    u.verifiedReviews,
    u.rejectedProofs,
    u.approvedPages,
    u.anonymizedContentCount,
    u.joinedAt,
  ]);

  const csvContent = [headers, ...rows]
    .map((r) => r.map(escapeCsvCell).join(","))
    .join("\n");

  const blob = new Blob([csvContent], { type: "text/csv;charset=utf-8;" });
  const url = URL.createObjectURL(blob);
  const anchor = document.createElement("a");
  anchor.href = url;
  anchor.download = `social-bazar-users-${new Date().toISOString().slice(0, 10)}.csv`;
  document.body.appendChild(anchor);
  anchor.click();
  document.body.removeChild(anchor);
  URL.revokeObjectURL(url);
}

export const SAMPLE_CSV_TEMPLATE = `name,facebook_url,category,sub_category,tags
KnitCraft BD,https://m.facebook.com/knitcraftbd?ref=share,Fashion,Women's Apparel,"saree;jamdani;handloom"
FreshMango Rajshahi,https://www.facebook.com/profile.php?id=100089451203,Food & Grocery,Seasonal Fruits,"mango;rajshahi;organic"
Dhaka Gadget Hub,https://facebook.com/dhakagadgethub,Electronics,Accessories,"chargers;cables;cod"
KnitCraft Duplicate,https://web.facebook.com/knitcraftbd/,Fashion,Women's Apparel,"duplicate"
Broken Entry,https://instagram.com/notfacebook,Beauty,Skincare,"invalid"`;
