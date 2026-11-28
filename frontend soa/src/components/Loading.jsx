import React from 'react';
import { Loader2 } from 'lucide-react';

export const Loading = ({ message = 'Loading...', fullScreen = false, size = 24 }) => {
  const containerStyle = fullScreen
    ? {
        minHeight: '100vh',
        display: 'flex',
        flexDirection: 'column',
        alignItems: 'center',
        justifyContent: 'center',
        gap: '12px',
        backgroundColor: 'var(--color-bg)',
      }
    : {
        display: 'flex',
        alignItems: 'center',
        justifyContent: 'center',
        gap: '8px',
        padding: '24px',
        color: 'var(--color-text-secondary)',
      };

  return (
    <div style={containerStyle} role="status" aria-live="polite">
      <Loader2
        size={size}
        style={{
          animation: 'spin 1s linear infinite',
          color: 'var(--color-secondary)',
        }}
      />
      <span style={{ fontSize: '14px', fontWeight: 500 }}>{message}</span>
      <style>{`
        @keyframes spin {
          from { transform: rotate(0deg); }
          to { transform: rotate(360deg); }
        }
      `}</style>
    </div>
  );
};

export default Loading;

