import React from 'react';
import { AlertTriangle, RefreshCw } from 'lucide-react';

export const ErrorMessage = ({ message, onRetry, title = 'Error Loading Data' }) => {
  return (
    <div
      style={{
        display: 'flex',
        flexDirection: 'column',
        alignItems: 'center',
        justifyContent: 'center',
        padding: '24px',
        backgroundColor: 'var(--color-error-bg)',
        border: '1px solid var(--color-error-border)',
        borderRadius: 'var(--radius-md)',
        textAlign: 'center',
        gap: '12px',
        color: '#991b1b',
      }}
      role="alert"
    >
      <div style={{ display: 'flex', alignItems: 'center', gap: '8px' }}>
        <AlertTriangle size={20} color="var(--color-critical)" />
        <h4 style={{ margin: 0, fontSize: '15px', fontWeight: 600 }}>{title}</h4>
      </div>
      <p style={{ margin: 0, fontSize: '13px', maxWidth: '450px', color: '#7f1d1d' }}>
        {message || 'Unable to complete request. Please verify connection to backend services.'}
      </p>
      {onRetry && (
        <button
          onClick={onRetry}
          className="btn btn-secondary btn-sm"
          style={{ marginTop: '4px' }}
        >
          <RefreshCw size={14} />
          Retry
        </button>
      )}
    </div>
  );
};

export default ErrorMessage;

