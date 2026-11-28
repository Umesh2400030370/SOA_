import React from 'react';
import { Loader2, AlertCircle } from 'lucide-react';

export const StatCard = ({
  label,
  value,
  icon: Icon,
  subtitle,
  variant = 'default',
  loading = false,
  error = null,
}) => {
  return (
    <div className={`stat-card ${variant}`}>
      <div className="stat-card-header">
        <span className="stat-card-label">{label}</span>
        {Icon && (
          <div className="stat-card-icon">
            <Icon size={18} />
          </div>
        )}
      </div>

      <div className="stat-card-body">
        {loading ? (
          <div className="stat-card-loading">
            <Loader2 size={16} style={{ animation: 'spin 1s linear infinite' }} />
            <span>Loading...</span>
          </div>
        ) : error ? (
          <div className="stat-card-error" title={error}>
            <AlertCircle size={16} />
            <span>Unavailable</span>
          </div>
        ) : (
          <>
            <span className="stat-card-value">
              {value !== undefined && value !== null ? value : '--'}
            </span>
            {subtitle && <span className="stat-card-subtitle">{subtitle}</span>}
          </>
        )}
      </div>
    </div>
  );
};

export default StatCard;

