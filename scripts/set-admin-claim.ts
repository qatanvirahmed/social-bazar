/**
 * CLI helper to grant or revoke the `admin: true` Firebase Auth Custom Claim.
 * Never store admin roles in Firestore documents — Security Rules check Custom Claims only.
 *
 * Usage:
 *   export GOOGLE_APPLICATION_CREDENTIALS="/path/to/serviceAccountKey.json"
 *   npx ts-node scripts/set-admin-claim.ts <USER_UID> grant
 *   npx ts-node scripts/set-admin-claim.ts <USER_UID> revoke
 */
import { initializeApp, applicationDefault } from 'firebase-admin/app';
import { getAuth } from 'firebase-admin/auth';

async function main() {
  const [, , uid, action = 'grant'] = process.argv;
  if (!uid || (action !== 'grant' && action !== 'revoke')) {
    console.error('Usage: npx ts-node scripts/set-admin-claim.ts <USER_UID> <grant|revoke>');
    process.exit(1);
  }

  initializeApp({ credential: applicationDefault() });
  const auth = getAuth();

  const user = await auth.getUser(uid);
  const existingClaims = user.customClaims ?? {};
  const nextClaims = {
    ...existingClaims,
    admin: action === 'grant',
  };

  await auth.setCustomUserClaims(uid, nextClaims);
  console.log(`Success: ${action}ed admin claim for ${user.email ?? uid}`);
  console.log('NOTE: The user must sign out and sign back in (or call getIdToken(true)) to refresh their token.');
}

main().catch((err) => {
  console.error(err);
  process.exit(1);
});
