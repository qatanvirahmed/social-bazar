import { normalizeFacebookUrl } from '../src/utils/urlNormalizer';

describe('normalizeFacebookUrl', () => {
  test('canonicalizes m.facebook.com, web.facebook.com, and fb.com to identical slug key', () => {
    const a = normalizeFacebookUrl('https://m.facebook.com/SocialBazarBD/?fbclid=abc123&mibextid=xyz');
    const b = normalizeFacebookUrl('http://fb.com/socialbazarbd/');
    const c = normalizeFacebookUrl('https://web.facebook.com/SOCIALBAZARBD?utm_source=fb&utm_medium=cpc&ref=page');
    const d = normalizeFacebookUrl('www.facebook.com/socialbazarbd');

    expect(a.normalizedUrl).toBe('https://www.facebook.com/socialbazarbd');
    expect(b.normalizedUrl).toBe(a.normalizedUrl);
    expect(c.normalizedUrl).toBe(a.normalizedUrl);
    expect(d.normalizedUrl).toBe(a.normalizedUrl);

    expect(a.normalizedFbKey).toBe('socialbazarbd');
    expect(b.normalizedFbKey).toBe('socialbazarbd');
    expect(c.normalizedFbKey).toBe('socialbazarbd');
    expect(d.normalizedFbKey).toBe('socialbazarbd');
  });

  test('preserves numeric id on profile.php URLs and strips tracking params', () => {
    const res = normalizeFacebookUrl(
      'https://m.facebook.com/profile.php?id=100089123456789&mibextid=ZbWKwL&fbclid=test',
    );
    expect(res.normalizedUrl).toBe('https://www.facebook.com/profile.php?id=100089123456789');
    expect(res.normalizedFbKey).toBe('profile_100089123456789');
  });

  test('rejects non-Facebook domains', () => {
    expect(() => normalizeFacebookUrl('https://instagram.com/socialbazar')).toThrow();
  });

  test('rejects root domain without a page path', () => {
    expect(() => normalizeFacebookUrl('https://www.facebook.com/')).toThrow();
  });

  test('rejects profile.php without a numeric id', () => {
    expect(() => normalizeFacebookUrl('https://www.facebook.com/profile.php?ref=share')).toThrow();
  });
});
