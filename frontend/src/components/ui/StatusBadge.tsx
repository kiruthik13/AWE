import React from 'react';
import { getStatusBadgeClass } from '../../utils/format';

export const StatusBadge: React.FC<{ status: string }> = ({ status }) => (
  <span className={`badge ${getStatusBadgeClass(status)}`}>
    {status.replace(/_/g, ' ')}
  </span>
);
