import { CallableRequest, HttpsError } from 'firebase-functions/v2/https';

export interface AuthContext {
  uid: string;
  name: string;
  email: string | null;
  isAdmin: boolean;
}

/**
 * Verifies the caller is authenticated via Firebase Auth.
 */
export function requireAuth(request: CallableRequest<unknown>): AuthContext {
  if (!request.auth) {
    throw new HttpsError('unauthenticated', 'Authentication is required for this action.');
  }

  const token = request.auth.token;
  return {
    uid: request.auth.uid,
    name: (typeof token.name === 'string' && token.name.trim()) || 'Social Bazar User',
    email: typeof token.email === 'string' ? token.email : null,
    isAdmin: token.admin === true,
  };
}

/**
 * Verifies the caller has the `admin: true` Custom Claim.
 * Never performs a Firestore document lookup for role checks.
 */
export function requireAdmin(request: CallableRequest<unknown>): AuthContext {
  const ctx = requireAuth(request);
  if (!ctx.isAdmin) {
    throw new HttpsError('permission-denied', 'Admin privileges (custom claim) are required.');
  }
  return ctx;
}
