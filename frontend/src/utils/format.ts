export function formatDateTime(value?: string | null): string {
  if (!value) return '—';
  return new Date(value).toLocaleString();
}

export function getStatusBadgeClass(status: string): string {
  switch (status) {
    case 'COMPLETED':
    case 'APPROVED':
    case 'PUBLISHED':
    case 'SENT':
      return 'bg-emerald-50 text-emerald-700 border border-emerald-200';
    case 'IN_PROGRESS':
    case 'RUNNING':
      return 'bg-blue-50 text-blue-700 border border-blue-200';
    case 'IN_REVIEW':
    case 'DRAFT':
    case 'PENDING':
    case 'READY':
      return 'bg-amber-50 text-amber-700 border border-amber-200';
    case 'CHANGES_REQUESTED':
    case 'CANCELLED':
    case 'FAILED':
    case 'REJECTED':
      return 'bg-red-50 text-red-700 border border-red-200';
    default:
      return 'bg-gray-100 text-gray-700 border border-gray-200';
  }
}
