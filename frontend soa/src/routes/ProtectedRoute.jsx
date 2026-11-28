import React from 'react';
import { Navigate, useLocation } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';
import Loading from '../components/Loading';
import { ShieldAlert } from 'lucide-react';

export const ProtectedRoute = ({ children, allowedRoles }) => {
  const { isAuthenticated, loading, role } = useAuth();
  const location = useLocation();

  if (loading) {
    return <Loading fullScreen message="Authenticating session..." />;
  }

  if (!isAuthenticated) {
    return <Navigate to="/login" state={{ from: location }} replace />;
  }

  // Check roles if specified
  if (allowedRoles && allowedRoles.length > 0) {
    const currentRole = (role || '').replace('ROLE_', '').toUpperCase();
    const hasPermission = allowedRoles.some(
      (r) => r.toUpperCase() === currentRole
    );

    if (!hasPermission) {
      return (
        <div className="placeholder-page" style={{ margin: '40px auto', maxWidth: '600px' }}>
          <div className="placeholder-icon" style={{ backgroundColor: '#fee2e2', color: '#ef4444' }}>
            <ShieldAlert size={32} />
          </div>
          <h2 className="placeholder-title">Access Restricted</h2>
          <p className="placeholder-desc">
            Your current role (<strong>{currentRole || 'UNKNOWN'}</strong>) does not have sufficient administrative privileges to view this section.
          </p>
        </div>
      );
    }
  }

  return children;
};

export default ProtectedRoute;

