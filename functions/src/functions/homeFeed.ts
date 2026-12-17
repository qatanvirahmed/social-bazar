import { onCall } from 'firebase-functions/v2/https';
import { onSchedule } from 'firebase-functions/v2/scheduler';
import { DHAKA_TIMEZONE, HOME_FEED_SECTION_LIMIT, REGION } from '../config/constants';
import { recomputeHomeFeed } from '../services/homeFeedService';
import { requireAdmin } from '../utils/auth';

/**
 * Scheduled pre-computation of `meta/home_feed` every 30 minutes (Asia/Dhaka).
 * Keeps home screen Firestore cost to 1 single document read per client open.
 */
export const refreshHomeFeedScheduled = onSchedule(
  {
    schedule: 'every 30 minutes',
    timeZone: DHAKA_TIMEZONE,
    region: REGION,
    minInstances: 0,
  },
  async () => {
    await recomputeHomeFeed(HOME_FEED_SECTION_LIMIT);
  },
);

/**
 * Manual admin callable to immediately recompute `meta/home_feed`
 * (e.g. after toggling Sponsored / New Emerging ticks or completing a CSV import).
 */
export const refreshHomeFeed = onCall({ region: REGION, minInstances: 0 }, async (request) => {
  requireAdmin(request);
  const feed = await recomputeHomeFeed(HOME_FEED_SECTION_LIMIT);
  return {
    totalApprovedPages: feed.totalApprovedPages,
    globalMeanC: feed.globalMeanC,
    counts: {
      topRated: feed.topRated.length,
      mostLiked: feed.mostLiked.length,
      sponsored: feed.sponsored.length,
      newEmerging: feed.newEmerging.length,
      recommended: feed.recommended.length,
    },
  };
});
