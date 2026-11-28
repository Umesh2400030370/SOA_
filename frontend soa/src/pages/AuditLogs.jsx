import React, { useState, useEffect, useCallback } from 'react';
import {
  FileText,
  RefreshCw,
  Search,
  Eye,
  Shield,
  Clock,
  User,
  Server,
  Filter,
  X,
  ShieldAlert,
  Code,
} from 'lucide-react';
import auditService from '../services/auditService';
import Loading from '../components/Loading';
import ErrorMessage from '../components/ErrorMessage';
import { useAuth } from '../context/AuthContext';

export const AuditLogs = () => {
  const { role } = useAuth();
  const userRole = (role || '').replace('ROLE_', '').toUpperCase();
  const isAuthorized = userRole === 'ADMIN' || userRole === 'EMERGENCY_OFFICIAL';

  // State
  const [logs, setLogs] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);

  // Filters & Search
  const [searchTerm, setSearchTerm] = useState('');
  const [serviceFilter, setServiceFilter] = useState('ALL');
  const [actionFilter, setActionFilter] = useState('ALL');

  // Details Modal
  const [selectedLog, setSelectedLog] = useState(null);
  const [isDetailsOpen, setIsDetailsOpen] = useState(false);

  // Fetch Audit Logs from /api/audits
  const fetchAuditLogs = useCallback(async () => {
    if (!isAuthorized) return;
    setLoading(true);
    setError(null);
    try {
      const data = await auditService.getAudits({ size: 100, sortBy: 'timestamp', sortDirection: 'desc' });
      setLogs(Array.isArray(data.content) ? data.content : []);
    } catch (err) {
      if (err.response?.status === 403) {
        setError('Access denied: Insufficient privileges to view security and audit records.');
      } else {
        setError(
          err.userMessage ||
            'Failed to retrieve audit trail from Audit Service (endpoint /api/audits via API Gateway).'
        );
      }
    } finally {
      setLoading(false);
    }
  }, [isAuthorized]);

  useEffect(() => {
    fetchAuditLogs();
  }, [fetchAuditLogs]);

  if (!isAuthorized) {
    return (
      <div className="placeholder-page" style={{ margin: '40px auto', maxWidth: '600px' }}>
        <div className="placeholder-icon" style={{ backgroundColor: '#fee2e2', color: '#ef4444' }}>
          <ShieldAlert size={32} />
        </div>
        <h2 className="placeholder-title">Access Restricted</h2>
        <p className="placeholder-desc">
          Audit log inspection is restricted to authorized administrative personnel.
        </p>
      </div>
    );
  }

  // Filtered Logs
  const filteredLogs = logs.filter((log) => {
    const term = searchTerm.toLowerCase();
    const action = (log.action || '').toLowerCase();
    const username = (log.username || '').toLowerCase();
    const details = (log.details || '').toLowerCase();
    const entityType = (log.entityType || '').toLowerCase();

    const matchesSearch =
      action.includes(term) ||
      username.includes(term) ||
      details.includes(term) ||
      entityType.includes(term) ||
      String(log.id || '').includes(term);

    const matchesService =
      serviceFilter === 'ALL' ||
      (log.serviceName || '').toLowerCase().includes(serviceFilter.toLowerCase());

    const matchesAction =
      actionFilter === 'ALL' ||
      (log.action || '').toUpperCase().includes(actionFilter.toUpperCase());

    return matchesSearch && matchesService && matchesAction;
  });

  const formatDate = (dateStr) => {
    if (!dateStr) return 'N/A';
    try {
      const d = new Date(dateStr);
      return isNaN(d.getTime()) ? dateStr : d.toLocaleString();
    } catch {
      return dateStr;
    }
  };

  const getActionBadgeClass = (action) => {
    const a = (action || '').toUpperCase();
    if (a.includes('CREATE') || a.includes('REGISTER') || a.includes('ALLOCATE')) {
      return 'badge-active';
    }
    if (a.includes('UPDATE') || a.includes('STATUS')) {
      return 'badge-medium';
    }
    if (a.includes('DELETE') || a.includes('REVOKE') || a.includes('FAIL')) {
      return 'badge-critical';
    }
    return 'badge-closed';
  };

  return (
    <div className="dashboard-page">
      {/* Header */}
      <div className="dashboard-header">
        <div className="dashboard-heading">
          <h2 className="dashboard-title">Security & Audit Logs</h2>
          <p className="dashboard-subtitle">
            Immutable chronological telemetry trail of microservice activity, transactions, and security actions
          </p>
        </div>
        <div className="dashboard-actions">
          <button
            className="btn btn-secondary"
            onClick={fetchAuditLogs}
            disabled={loading}
            title="Refresh audit trail"
          >
            <RefreshCw
              size={15}
              style={{ animation: loading ? 'spin 1s linear infinite' : 'none' }}
            />
            <span>Refresh Logs</span>
          </button>
        </div>
      </div>

      {/* Filter and Search Bar */}
      <div className="filter-bar">
        <div className="search-box">
          <Search size={15} className="search-icon" />
          <input
            type="text"
            className="search-input"
            placeholder="Search by action, actor, entity, or details..."
            value={searchTerm}
            onChange={(e) => setSearchTerm(e.target.value)}
          />
        </div>

        <select
          className="filter-select"
          value={serviceFilter}
          onChange={(e) => setServiceFilter(e.target.value)}
        >
          <option value="ALL">All Services</option>
          <option value="incident">Incident Service</option>
          <option value="resource">Resource Service</option>
          <option value="response">Response Service</option>
          <option value="auth">Auth Service</option>
          <option value="notification">Notification Service</option>
        </select>

        <select
          className="filter-select"
          value={actionFilter}
          onChange={(e) => setActionFilter(e.target.value)}
        >
          <option value="ALL">All Actions</option>
          <option value="CREATE">Creation Actions</option>
          <option value="UPDATE">Update Actions</option>
          <option value="DELETE">Deletion Actions</option>
          <option value="STATUS">Status Transitions</option>
        </select>
      </div>

      {/* Main Table */}
      <div className="dashboard-section">
        {loading && !logs.length ? (
          <Loading message="Querying audit records (/api/audits)..." />
        ) : error ? (
          <ErrorMessage
            title="Unable to Retrieve Audit Trail"
            message={error}
            onRetry={fetchAuditLogs}
          />
        ) : filteredLogs.length === 0 ? (
          <div className="empty-state">
            <FileText size={40} color="var(--color-text-muted)" />
            <p style={{ fontWeight: 600, color: 'var(--color-text)' }}>
              No audit records match the current filter
            </p>
            <p style={{ fontSize: '13px' }}>
              Actions performed in incident, resource, or response services will produce trace events here.
            </p>
          </div>
        ) : (
          <div className="table-responsive">
            <table className="data-table">
              <thead>
                <tr>
                  <th>Log ID</th>
                  <th>Timestamp</th>
                  <th>Actor / Role</th>
                  <th>Action</th>
                  <th>Service</th>
                  <th>Entity</th>
                  <th>IP Address</th>
                  <th>Details</th>
                </tr>
              </thead>
              <tbody>
                {filteredLogs.map((log) => (
                  <tr key={log.id}>
                    <td className="incident-id-cell">#{log.id}</td>
                    <td style={{ fontSize: '12px', whiteSpace: 'nowrap', color: 'var(--color-text-secondary)' }}>
                      {formatDate(log.timestamp)}
                    </td>
                    <td>
                      <span style={{ fontWeight: 600 }}>{log.username || 'system'}</span>
                      {log.userRole && (
                        <span style={{ display: 'block', fontSize: '11px', color: 'var(--color-text-muted)' }}>
                          {log.userRole.replace(/_/g, ' ')}
                        </span>
                      )}
                    </td>
                    <td>
                      <span className={`badge ${getActionBadgeClass(log.action)}`}>
                        {log.action}
                      </span>
                    </td>
                    <td>
                      <span
                        style={{
                          fontSize: '12px',
                          fontWeight: 500,
                          backgroundColor: 'var(--color-bg)',
                          padding: '2px 6px',
                          borderRadius: '4px',
                          color: 'var(--color-primary-light)',
                        }}
                      >
                        {log.serviceName || 'gateway'}
                      </span>
                    </td>
                    <td>
                      <span style={{ fontSize: '13px' }}>
                        {log.entityType ? `${log.entityType} #${log.entityId || ''}` : 'N/A'}
                      </span>
                    </td>
                    <td style={{ fontSize: '12px', color: 'var(--color-text-muted)', fontFamily: 'monospace' }}>
                      {log.ipAddress || '127.0.0.1'}
                    </td>
                    <td>
                      <button
                        className="btn-icon"
                        title="View Detailed Payload"
                        onClick={() => {
                          setSelectedLog(log);
                          setIsDetailsOpen(true);
                        }}
                      >
                        <Eye size={14} />
                      </button>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </div>

      {/* AUDIT DETAILS MODAL */}
      {isDetailsOpen && selectedLog && (
        <div className="modal-backdrop" onClick={() => setIsDetailsOpen(false)}>
          <div className="modal-dialog modal-lg" onClick={(e) => e.stopPropagation()}>
            <div className="modal-header">
              <h3 className="modal-title">
                <FileText size={18} color="var(--color-secondary)" />
                Audit Record #{selectedLog.id}
              </h3>
              <button className="modal-close-btn" onClick={() => setIsDetailsOpen(false)}>
                <X size={18} />
              </button>
            </div>
            <div className="modal-body">
              <div className="detail-grid">
                <div className="detail-item">
                  <span className="detail-label">Action</span>
                  <span className="detail-value">{selectedLog.action}</span>
                </div>
                <div className="detail-item">
                  <span className="detail-label">Originating Service</span>
                  <span className="detail-value">{selectedLog.serviceName}</span>
                </div>
                <div className="detail-item">
                  <span className="detail-label">Actor Username</span>
                  <span className="detail-value">{selectedLog.username}</span>
                </div>
                <div className="detail-item">
                  <span className="detail-label">Actor Role</span>
                  <span className="detail-value">{selectedLog.userRole}</span>
                </div>
                <div className="detail-item">
                  <span className="detail-label">Entity Type</span>
                  <span className="detail-value">{selectedLog.entityType || 'N/A'}</span>
                </div>
                <div className="detail-item">
                  <span className="detail-label">Entity Reference ID</span>
                  <span className="detail-value">{selectedLog.entityId || 'N/A'}</span>
                </div>
                <div className="detail-item">
                  <span className="detail-label">Recorded Timestamp</span>
                  <span className="detail-value">{formatDate(selectedLog.timestamp)}</span>
                </div>
                <div className="detail-item">
                  <span className="detail-label">Client IP Address</span>
                  <span className="detail-value">{selectedLog.ipAddress || 'Internal'}</span>
                </div>
              </div>

              {selectedLog.correlationId && (
                <div className="detail-item" style={{ marginTop: '8px' }}>
                  <span className="detail-label">Trace Correlation ID</span>
                  <span style={{ fontFamily: 'monospace', fontSize: '12px', color: 'var(--color-secondary)' }}>
                    {selectedLog.correlationId}
                  </span>
                </div>
              )}

              <div className="detail-item" style={{ marginTop: '8px' }}>
                <span className="detail-label">Payload & Change Details</span>
                <pre className="code-block">
                  {selectedLog.details || 'No additional payload serialized for this action.'}
                </pre>
              </div>
            </div>
            <div className="modal-footer">
              <button className="btn btn-secondary" onClick={() => setIsDetailsOpen(false)}>
                Close
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
};

export default AuditLogs;
