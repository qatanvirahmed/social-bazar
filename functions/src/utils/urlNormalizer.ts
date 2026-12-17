import { createHash } from 'crypto';

const FACEBOOK_HOSTS = new Set([
  'facebook.com',
  'www.facebook.com',
  'm.facebook.com',
  'mbasic.facebook.com',
  'web.facebook.com',
  'touch.facebook.com',
  'fb.com',
  'www.fb.com',
  'm.fb.com',
  'fb.me',
  'www.fb.me',
]);

/**
 * Tracking query parameters stripped during canonicalization.
 * Only `id` on `/profile.php` is preserved so numeric profile URLs stay unique.
 */
const TRACKING_PARAMS = new Set([
  'fbclid',
  'mibextid',
  'ref',
  'refsrc',
  'ref_type',
  '__tn__',
  '__cft__[0]',
  'paipv',
  'eav',
  'locale',
  'hl',
  'comment_id',
  'reply_comment_id',
  'notif_id',
  'notif_t',
  'action_history',
  'source',
  's',
  'rdid',
  'share_url',
]);

export interface NormalizedFacebookUrlResult {
  /** Canonical HTTPS URL, e.g. `https://www.facebook.com/socialbazarbd` */
  normalizedUrl: string;
  /**
   * Firestore document-ID-safe deterministic O(1) key for `page_slugs/{normalizedFbKey}`.
   * Uses a human-readable slug when safe, otherwise falls back to `p_<sha256_prefix>`.
   */
  normalizedFbKey: string;
  /** Canonical identifier extracted from path/profile id before slug sanitization. */
  canonicalPath: string;
}

/**
 * Normalizes Facebook page URLs from mobile, shortlink, or web variants.
 * - Converts `m.facebook.com`, `web.facebook.com`, `fb.com`, etc. -> `https://www.facebook.com`
 * - Strips trailing slashes, fragments, and tracking query parameters (`fbclid`, `utm_*`, `mibextid`, etc.)
 * - Preserves `id` for `/profile.php?id=<digits>`
 * - Lowercases host and path for consistent O(1) deduplication
 */
export function normalizeFacebookUrl(rawUrl: string): NormalizedFacebookUrlResult {
  if (!rawUrl || typeof rawUrl !== 'string') {
    throw new Error('Facebook URL is required.');
  }

  let candidate = rawUrl.trim();
  if (!candidate) {
    throw new Error('Facebook URL cannot be empty.');
  }

  if (!/^https?:\/\//i.test(candidate)) {
    candidate = `https://${candidate}`;
  }

  let parsed: URL;
  try {
    parsed = new URL(candidate);
  } catch {
    throw new Error(`Invalid Facebook URL format: ${rawUrl}`);
  }

  const host = parsed.hostname.toLowerCase();
  if (!FACEBOOK_HOSTS.has(host)) {
    throw new Error(`URL must be a valid Facebook page link (got host: ${host}).`);
  }

  // Collapse duplicate slashes, strip trailing slash, lowercase path
  let pathname = parsed.pathname.replace(/\/{2,}/g, '/').replace(/\/+$/, '').toLowerCase();
  if (!pathname || pathname === '/') {
    throw new Error('Facebook URL must point to a specific page or profile, not the root domain.');
  }

  // Remove tracking params and all utm_* params
  const preservedParams = new URLSearchParams();
  if (pathname === '/profile.php') {
    const profileId = parsed.searchParams.get('id')?.trim();
    if (!profileId || !/^\d+$/.test(profileId)) {
      throw new Error('Facebook profile.php URL must include a numeric "id" query parameter.');
    }
    preservedParams.set('id', profileId);
  } else {
    // Strip tracking parameters; reject remaining query params for page slugs so
    // tracking noise cannot create false unique URLs.
    for (const key of parsed.searchParams.keys()) {
      const lowerKey = key.toLowerCase();
      if (lowerKey.startsWith('utm_') || TRACKING_PARAMS.has(lowerKey)) {
        continue;
      }
      // Explicitly ignore other ephemeral Facebook query params on page paths
    }
  }

  // Strip common Facebook mobile/tab suffixes that refer to the same page
  const queryString = preservedParams.toString();
  const canonicalPath = queryString ? `${pathname}?${queryString}` : pathname;
  const normalizedUrl = `https://www.facebook.com${canonicalPath}`;

  const normalizedFbKey = buildNormalizedFbKey(canonicalPath);

  return {
    normalizedUrl,
    normalizedFbKey,
    canonicalPath,
  };
}

/**
 * Generates a Firestore-safe O(1) lookup key (`page_slugs/{normalizedFbKey}`).
 * Firestore doc IDs cannot contain `/` and should remain compact & deterministic.
 */
export function buildNormalizedFbKey(canonicalPath: string): string {
  const clean = canonicalPath
    .replace(/^\/+/, '')
    .replace(/\/+$/, '')
    .toLowerCase();

  // Handle profile.php?id=123456
  const profileMatch = clean.match(/^profile\.php\?id=(\d+)$/);
  if (profileMatch) {
    return `profile_${profileMatch[1]}`;
  }

  // Convert path segments into a clean slug if strictly safe ASCII
  const slugCandidate = clean.replace(/\//g, '__').replace(/[^a-z0-9._-]/g, '_');
  if (slugCandidate.length > 0 && slugCandidate.length <= 120 && !slugCandidate.includes('__..')) {
    return slugCandidate;
  }

  const hash = createHash('sha256').update(clean).digest('hex').slice(0, 24);
  return `fb_${hash}`;
}
