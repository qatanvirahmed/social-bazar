import { DHAKA_TIMEZONE } from '../config/constants';

/**
 * Formats a Date into `YYYY-MM-DD` strictly in the `Asia/Dhaka` timezone (UTC+6).
 * Uses `formatToParts` so output is guaranteed ISO `YYYY-MM-DD` regardless of OS/ICU locale defaults.
 * Used for server-side daily caps (e.g. Rewarded Ads 3/day and unconfirmed reviews 5/day).
 */
export function getDhakaDateString(date: Date = new Date()): string {
  const formatter = new Intl.DateTimeFormat('en-US', {
    timeZone: DHAKA_TIMEZONE,
    year: 'numeric',
    month: '2-digit',
    day: '2-digit',
  });
  const parts = formatter.formatToParts(date);
  const year = parts.find((p) => p.type === 'year')?.value;
  const month = parts.find((p) => p.type === 'month')?.value;
  const day = parts.find((p) => p.type === 'day')?.value;
  if (!year || !month || !day) {
    throw new Error('Failed to format date in Asia/Dhaka timezone.');
  }
  return `${year}-${month}-${day}`;
}

/**
 * Formats a Date into `YYYY-MM` in the `Asia/Dhaka` timezone.
 * Used for monthly leaderboard keys and proof storage folders (`proofs/{YYYY-MM}/{reviewId}.webp`).
 */
export function getDhakaMonthKey(date: Date = new Date()): string {
  return getDhakaDateString(date).slice(0, 7);
}

/**
 * Returns the previous month key (`YYYY-MM`) relative to a given date in `Asia/Dhaka`.
 */
export function getPreviousDhakaMonthKey(date: Date = new Date()): string {
  const [yearStr, monthStr] = getDhakaMonthKey(date).split('-');
  const year = Number(yearStr);
  const month = Number(monthStr);
  if (month === 1) {
    return `${year - 1}-12`;
  }
  return `${year}-${String(month - 1).padStart(2, '0')}`;
}
