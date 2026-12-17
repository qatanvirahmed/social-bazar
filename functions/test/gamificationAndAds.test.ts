import { getDhakaDateString, getDhakaMonthKey, getPreviousDhakaMonthKey } from '../src/utils/dateUtils';
import {
  calculateLevel,
  evaluateBadges,
  evaluateRewardedAdClaim,
  evaluateUnconfirmedReviewPoints,
} from '../src/utils/gamification';

describe('Asia/Dhaka Rewarded Ad Daily Cap & Gamification', () => {
  test('formats UTC timestamp accurately into Asia/Dhaka (UTC+6) date string', () => {
    // 2026-12-16 17:59:59 UTC = 2026-12-16 23:59:59 Asia/Dhaka
    expect(getDhakaDateString(new Date('2026-12-16T17:59:59.000Z'))).toBe('2026-12-16');
    // 2026-12-16 18:00:00 UTC = 2026-12-17 00:00:00 Asia/Dhaka (rollover!)
    expect(getDhakaDateString(new Date('2026-12-16T18:00:00.000Z'))).toBe('2026-12-17');
    expect(getDhakaMonthKey(new Date('2026-12-31T18:00:00.000Z'))).toBe('2027-01');
    expect(getPreviousDhakaMonthKey(new Date('2026-12-31T18:00:00.000Z'))).toBe('2026-12');
  });

  test('allows ads 1, 2, 3 (+5 pts each) and strictly blocks the 4th ad on the same Dhaka date', () => {
    const dhakaDate = '2026-12-17';

    const first = evaluateRewardedAdClaim(0, dhakaDate);
    expect(first.allowed).toBe(true);
    expect(first.newCount).toBe(1);
    expect(first.pointsToAward).toBe(5);

    const second = evaluateRewardedAdClaim(1, dhakaDate);
    expect(second.allowed).toBe(true);
    expect(second.newCount).toBe(2);
    expect(second.pointsToAward).toBe(5);

    const third = evaluateRewardedAdClaim(2, dhakaDate);
    expect(third.allowed).toBe(true);
    expect(third.newCount).toBe(3);
    expect(third.pointsToAward).toBe(5);

    const fourth = evaluateRewardedAdClaim(3, dhakaDate);
    expect(fourth.allowed).toBe(false);
    expect(fourth.pointsToAward).toBe(0);
    expect(fourth.reason).toContain(dhakaDate);
  });

  test('caps unconfirmed review points at 5 reviews/day', () => {
    expect(evaluateUnconfirmedReviewPoints(0)).toBe(5);
    expect(evaluateUnconfirmedReviewPoints(4)).toBe(5);
    expect(evaluateUnconfirmedReviewPoints(5)).toBe(0);
    expect(evaluateUnconfirmedReviewPoints(12)).toBe(0);
  });

  test('calculates levels L1 through L5 accurately', () => {
    expect(calculateLevel(0)).toEqual({ level: 1, label: 'L1' });
    expect(calculateLevel(99)).toEqual({ level: 1, label: 'L1' });
    expect(calculateLevel(100)).toEqual({ level: 2, label: 'L2' });
    expect(calculateLevel(299)).toEqual({ level: 2, label: 'L2' });
    expect(calculateLevel(300)).toEqual({ level: 3, label: 'L3' });
    expect(calculateLevel(699)).toEqual({ level: 3, label: 'L3' });
    expect(calculateLevel(700)).toEqual({ level: 4, label: 'L4' });
    expect(calculateLevel(1499)).toEqual({ level: 4, label: 'L4' });
    expect(calculateLevel(1500)).toEqual({ level: 5, label: 'L5' });
  });

  test('evaluates Trusted Reviewer and Top Contributor badges', () => {
    expect(
      evaluateBadges({
        verifiedReviewsCount: 5,
        rejectedProofsCount: 0,
        approvedPagesCount: 2,
        isTop10Contributor: false,
      }),
    ).toEqual(['Trusted Reviewer']);

    expect(
      evaluateBadges({
        verifiedReviewsCount: 6,
        rejectedProofsCount: 1,
        approvedPagesCount: 5,
        isTop10Contributor: false,
      }),
    ).toEqual(['Top Contributor']);

    expect(
      evaluateBadges({
        verifiedReviewsCount: 5,
        rejectedProofsCount: 0,
        approvedPagesCount: 0,
        isTop10Contributor: true,
      }),
    ).toEqual(['Trusted Reviewer', 'Top Contributor']);
  });
});
