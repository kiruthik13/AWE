export const ACTIVITY_STATUSES = [
  'UPCOMING',
  'READY',
  'IN_PROGRESS',
  'PAUSED',
  'IN_REVIEW',
  'CHANGES_REQUESTED',
  'APPROVED',
  'COMPLETED',
  'CANCELLED',
  'FAILED',
] as const;

export const STORAGE_KEYS = {
  token: 'awe_token',
  user: 'awe_user',
} as const;
