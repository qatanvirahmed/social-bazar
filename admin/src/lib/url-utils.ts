export interface NormalizedFacebookUrl {
  valid: boolean;
  normalizedUrl: string;
  slug: string;
  error?: string;
}

const FACEBOOK_HOSTS = new Set([
  "facebook.com",
  "www.facebook.com",
  "m.facebook.com",
  "mbasic.facebook.com",
  "web.facebook.com",
  "fb.com",
  "www.fb.com",
]);

/**
 * Normalizes Facebook page URLs into a canonical URL and O(1) page_slugs key.
 * Preserves numeric `id` on profile.php while stripping tracking query params.
 */
export function normalizeFacebookUrl(rawInput: string): NormalizedFacebookUrl {
  const trimmed = rawInput.trim();
  if (!trimmed) {
    return { valid: false, normalizedUrl: "", slug: "", error: "Empty URL" };
  }

  let candidate = trimmed;
  if (!/^https?:\/\//i.test(candidate)) {
    candidate = `https://${candidate}`;
  }

  let parsed: URL;
  try {
    parsed = new URL(candidate);
  } catch {
    return { valid: false, normalizedUrl: "", slug: "", error: "Malformed URL" };
  }

  const host = parsed.hostname.toLowerCase();
  if (!FACEBOOK_HOSTS.has(host)) {
    return {
      valid: false,
      normalizedUrl: "",
      slug: "",
      error: "Not a Facebook domain",
    };
  }

  const cleanPath = parsed.pathname.replace(/\/+/g, "/").replace(/^\/|\/$/g, "");
  if (!cleanPath) {
    return {
      valid: false,
      normalizedUrl: "",
      slug: "",
      error: "Missing Facebook page path",
    };
  }

  if (cleanPath.toLowerCase() === "profile.php") {
    const numericId = parsed.searchParams.get("id")?.trim();
    if (!numericId || !/^\d+$/.test(numericId)) {
      return {
        valid: false,
        normalizedUrl: "",
        slug: "",
        error: "profile.php requires a numeric id parameter",
      };
    }
    return {
      valid: true,
      normalizedUrl: `https://www.facebook.com/profile.php?id=${numericId}`,
      slug: `id_${numericId}`,
    };
  }

  // Handle /pages/<name>/<id> URL format
  const segments = cleanPath.split("/");
  let slugSource = segments[0];
  if (segments[0].toLowerCase() === "pages" && segments.length >= 3) {
    slugSource = `pages_${segments[2]}`;
  }

  const slug = slugSource
    .toLowerCase()
    .replace(/[^a-z0-9._-]+/g, "_")
    .replace(/^_+|_+$/g, "");

  if (!slug || slug === "share" || slug === "groups" || slug === "watch") {
    return {
      valid: false,
      normalizedUrl: "",
      slug: "",
      error: "Unsupported Facebook URL path",
    };
  }

  return {
    valid: true,
    normalizedUrl: `https://www.facebook.com/${segments[0]}`,
    slug,
  };
}
