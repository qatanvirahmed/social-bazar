import { HttpsError } from 'firebase-functions/v2/https';

export function assertNonEmptyString(value: unknown, fieldName: string): string {
  if (typeof value !== 'string' || !value.trim()) {
    throw new HttpsError('invalid-argument', `${fieldName} must be a non-empty string.`);
  }
  return value.trim();
}

export function assertValidRating(value: unknown): number {
  if (typeof value !== 'number' || !Number.isInteger(value) || value < 1 || value > 5) {
    throw new HttpsError('invalid-argument', 'rating must be an integer between 1 and 5.');
  }
  return value;
}

export function assertValidSha256(value: unknown): string {
  const hash = assertNonEmptyString(value, 'proofSha256').toLowerCase();
  if (!/^[a-f0-9]{64}$/.test(hash)) {
    throw new HttpsError('invalid-argument', 'proofSha256 must be a valid 64-character hex SHA-256 hash.');
  }
  return hash;
}
