import React, { useState, useEffect, useCallback } from 'react';
import {
  Bell,
  CheckCircle,
  Clock,
  RefreshCw,
  Search,
  Send,
  AlertTriangle,
  Check,
  X,
  Filter,
  AlertCircle,
  Eye,
  Info,
} from 'lucide-react';
import notificationService from '../services/notificationService';
import Loading from '../components/Loading';
import ErrorMessage from '../components/ErrorMessage';
import { useAuth } from '../context/AuthContext';

export const Notifications = () => {
  const { user, role } = useAuth();
  const userRole = (role || '').replace('ROLE_', '').toUpperCase();
  const canBroadcast = userRole === 'ADMIN' || userRole === 'EMERGENCY_OFFICIAL';

  // State
  const [notifications, setNotifications] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);
  const [successMessage, setSuccessMessage] = useState('');

  // Filtering & Search
  const [searchTerm, setSearchTerm] = useState('');
  const [statusFilter, setStatusFilter] = useState('ALL');
  const [priorityFilter, setPriorityFilter] = useState('ALL');

  // Modals
  const [isBroadcastOpen, setIsBroadcastOpen] = useState(false);
  const [selectedNotification, setSelectedNotification] = useState(null);
  const [isDetailsOpen, setIsDetailsOpen] = useState(false);

  // Broadcast Form State
  const [formData, setFormData] = useState({
    title: '',
    message: '',
    type: 'SYSTEM_ALERT',
    priority: 'HIGH',
    recipient: 'ALL',
    recipientRole: 'ALL',
  });
  const [formErrors, setFormErrors] = useState({});
  const [submitting, setSubmitting] = useState(false);

  // Fetch Notifications
  const fetchNotifications = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      const data = await notificationService.getNotifications({ size: 50 });
      setNotifications(Array.isArray(data.content) ? data.content : []);
    } catch (err) {
      setError(err.userMessage || 'Failed to fetch notifications from the Notification Service.');
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    fetchNotifications();
  }, [fetchNotifications]);

  useEffect(() => {
    if (successMessage) {
      const timer = setTimeout(() => setSuccessMessage(''), 5000);
      return () => clearTimeout(timer);
    }
  }, [successMessage]);

  // Mark notification as READ
  const handleMarkAsRead = async (id, e) => {
    if (e) e.stopPropagation();
    try {
      await notificationService.markAsRead(id);
      setNotifications((prev) =>
        prev.map((n) => (n.id === id ? { ...n, status: 'READ', readAt: new Date().toISOString() } : n))
      );
      setSuccessMessage(`Notification #${id} marked as read.`);
    } catch (err) {
      alert(err.userMessage || 'Failed to mark notification as read.');
    }
  };

  // Open Broadcast Modal
  const openBroadcastModal = () => {
    setFormData({
      title: '',
      message: '',
      type: 'SYSTEM_ALERT',
      priority: 'HIGH',
      recipient: 'ALL',
      recipientRole: 'ALL',
    });
    setFormErrors({});
    setIsBroadcastOpen(true);
  };

  // Submit Broadcast
  const handleBroadcastSubmit = async (e) => {
    e.preventDefault();
    const errs = {};
    if (!formData.title.trim()) errs.title = 'Title is required';
    if (!formData.message.trim()) errs.message = 'Message is required';
    if (Object.keys(errs).length > 0) {
      setFormErrors(errs);
      return;
    }

    setSubmitting(true);
    try {
      await notificationService.createNotification({
        title: formData.title.trim(),
        message: formData.message.trim(),
        type: formData.type,
        priority: formData.priority,
        recipient: formData.recipient.trim() || 'ALL',
        recipientRole: formData.recipientRole || null,
      });
      setSuccessMessage('Emergency broadcast sent to responders.');
      setIsBroadcastOpen(false);
      await fetchNotifications();
    } catch (err) {
      setFormErrors({ submit: err.userMessage || 'Failed to dispatch broadcast.' });
    } finally {
      setSubmitting(false);
    }
  };

  // Filtered Notifications
  const filteredNotifications = notifications.filter((n) => {
    const title = (n.title || '').toLowerCase();
    const message = (n.message || '').toLowerCase();
    const recipient = (n.recipient || '').toLowerCase();
    const term = searchTerm.toLowerCase();

    const matchesSearch = title.includes(term) || message.includes(term) || recipient.includes(term);

    const matchesStatus =
      statusFilter === 'ALL'
        ? true
        : statusFilter === 'UNREAD'
        ? n.status === 'SENT' || n.status === 'PENDING'
        : n.status === statusFilter;

    const matchesPriority =
      priorityFilter === 'ALL' || (n.priority || '').toUpperCase() === priorityFilter;

    return matchesSearch && matchesStatus && matchesPriority;
  });

  const getPriorityBadge = (p) => {
    switch ((p || '').toUpperCase()) {
      case 'CRITICAL':
        return 'badge-critical';
      case 'HIGH':
        return 'badge-high';
      case 'MEDIUM':
        return 'badge-medium';
      case 'LOW':
        return 'badge-low';
      default:
        return 'badge-medium';
    }
  };

  const formatDate = (dateStr) => {
    if (!dateStr) return 'N/A';
    try {
      const d = new Date(dateStr);
      return isNaN(d.getTime()) ? dateStr : d.toLocaleString();
    } catch {
      return dateStr;
    }
  };

  return (
    <div className="dashboard-page">
      {/* Header */}
      <div className="dashboard-header">
        <div className="dashboard-heading">
          <h2 className="dashboard-title">Notifications & Alerts</h2>
          <p className="dashboard-subtitle">
            Real-time emergency broadcast announcements and microservice event telemetry
          </p>
        </div>
        <div className="dashboard-actions">
          <button
            className="btn btn-secondary"
            onClick={fetchNotifications}
            disabled={loading}
            title="Refresh notifications"
          >
            <RefreshCw
              size={15}
              style={{ animation: loading ? 'spin 1s linear infinite' : 'none' }}
            />
            <span>Refresh</span>
          </button>
          {canBroadcast && (
            <button className="btn btn-primary" onClick={openBroadcastModal}>
              <Send size={15} />
              <span>Broadcast Alert</span>
            </button>
          )}
        </div>
      </div>

      {/* Success Banner */}
      {successMessage && (
        <div className="alert-banner success">
          <div style={{ display: 'flex', alignItems: 'center', gap: '8px' }}>
            <CheckCircle size={16} />
            <span>{successMessage}</span>
          </div>
          <button
            onClick={() => setSuccessMessage('')}
            style={{ background: 'none', border: 'none', cursor: 'pointer', color: 'inherit' }}
          >
            <X size={14} />
          </button>
        </div>
      )}

      {/* Filter and Search Bar */}
      <div className="filter-bar">
        <div className="search-box">
          <Search size={15} className="search-icon" />
          <input
            type="text"
            className="search-input"
            placeholder="Search notifications by title, content, or recipient..."
            value={searchTerm}
            onChange={(e) => setSearchTerm(e.target.value)}
          />
        </div>

        <select
          className="filter-select"
          value={statusFilter}
          onChange={(e) => setStatusFilter(e.target.value)}
        >
          <option value="ALL">All Read Statuses</option>
          <option value="UNREAD">Unread Only</option>
          <option value="READ">Read Only</option>
        </select>

        <select
          className="filter-select"
          value={priorityFilter}
          onChange={(e) => setPriorityFilter(e.target.value)}
        >
          <option value="ALL">All Priorities</option>
          <option value="CRITICAL">Critical</option>
          <option value="HIGH">High</option>
          <option value="MEDIUM">Medium</option>
          <option value="LOW">Low</option>
        </select>
      </div>

      {/* Main List */}
      <div className="dashboard-section">
        {loading && !notifications.length ? (
          <Loading message="Fetching alerts and system notifications..." />
        ) : error ? (
          <ErrorMessage
            title="Notification Service Unavailable"
            message={error}
            onRetry={fetchNotifications}
          />
        ) : filteredNotifications.length === 0 ? (
          <div className="empty-state">
            <Bell size={40} color="var(--color-text-muted)" />
            <p style={{ fontWeight: 600, color: 'var(--color-text)' }}>
              No notifications at this time
            </p>
            <p style={{ fontSize: '13px' }}>
              Your emergency alert inbox is up to date. Broadcasts and system triggers will show here.
            </p>
          </div>
        ) : (
          <div style={{ display: 'flex', flexDirection: 'column', gap: '10px' }}>
            {filteredNotifications.map((n) => {
              const isUnread = n.status === 'SENT' || n.status === 'PENDING';
              return (
                <div
                  key={n.id}
                  className={`notification-card ${isUnread ? 'unread' : ''}`}
                  onClick={() => {
                    setSelectedNotification(n);
                    setIsDetailsOpen(true);
                  }}
                  style={{ cursor: 'pointer' }}
                >
                  <div
                    style={{
                      width: '36px',
                      height: '36px',
                      borderRadius: 'var(--radius-sm)',
                      backgroundColor: isUnread ? '#eff6ff' : 'var(--color-bg)',
                      color: isUnread ? 'var(--color-secondary)' : 'var(--color-text-muted)',
                      display: 'flex',
                      alignItems: 'center',
                      justifyContent: 'center',
                      flexShrink: 0,
                    }}
                  >
                    <Bell size={18} />
                  </div>

                  <div className="notification-content">
                    <div className="notification-header">
                      <div style={{ display: 'flex', alignItems: 'center', gap: '8px' }}>
                        <span className="notification-title">{n.title || 'Emergency Notification'}</span>
                        <span className={`badge ${getPriorityBadge(n.priority)}`}>
                          {n.priority || 'MEDIUM'}
                        </span>
                        <span
                          style={{
                            fontSize: '11px',
                            fontWeight: 600,
                            color: 'var(--color-text-secondary)',
                            backgroundColor: 'var(--color-bg)',
                            padding: '2px 6px',
                            borderRadius: '4px',
                          }}
                        >
                          {n.type?.replace(/_/g, ' ')}
                        </span>
                      </div>

                      <div style={{ display: 'flex', alignItems: 'center', gap: '8px' }}>
                        {isUnread && (
                          <button
                            className="btn btn-secondary btn-sm"
                            onClick={(e) => handleMarkAsRead(n.id, e)}
                            title="Mark as Read"
                            style={{ padding: '3px 8px', fontSize: '11px' }}
                          >
                            <Check size={12} />
                            <span>Mark as Read</span>
                          </button>
                        )}
                        <span style={{ fontSize: '12px', color: 'var(--color-text-muted)' }}>
                          {formatDate(n.createdAt)}
                        </span>
                      </div>
                    </div>

                    <p className="notification-message">{n.message}</p>

                    <div className="notification-meta">
                      <span>Recipient: <strong>{n.recipient || 'ALL'}</strong></span>
                      {n.relatedIncidentId && <span>Incident: #{n.relatedIncidentId}</span>}
                      {n.relatedResourceId && <span>Resource: #{n.relatedResourceId}</span>}
                      {n.relatedResponseId && <span>Response: #{n.relatedResponseId}</span>}
                      {n.readAt && <span>Read: {formatDate(n.readAt)}</span>}
                    </div>
                  </div>
                </div>
              );
            })}
          </div>
        )}
      </div>

      {/* BROADCAST ALERT MODAL */}
      {isBroadcastOpen && (
        <div className="modal-backdrop" onClick={() => setIsBroadcastOpen(false)}>
          <div className="modal-dialog" onClick={(e) => e.stopPropagation()}>
            <div className="modal-header">
              <h3 className="modal-title">
                <Send size={18} color="var(--color-secondary)" />
                Dispatch Emergency Broadcast Alert
              </h3>
              <button className="modal-close-btn" onClick={() => setIsBroadcastOpen(false)}>
                <X size={18} />
              </button>
            </div>
            <form onSubmit={handleBroadcastSubmit}>
              <div className="modal-body">
                {formErrors.submit && (
                  <div className="alert alert-danger">
                    <AlertCircle size={16} />
                    <span>{formErrors.submit}</span>
                  </div>
                )}

                <div className="form-group">
                  <label className="form-label">Alert Headline / Title *</label>
                  <input
                    type="text"
                    className={`form-input ${formErrors.title ? 'error' : ''}`}
                    placeholder="e.g. Severe Flood Warning Sector 3 - All Units on High Alert"
                    value={formData.title}
                    onChange={(e) => setFormData({ ...formData, title: e.target.value })}
                  />
                  {formErrors.title && (
                    <span className="form-error-text">{formErrors.title}</span>
                  )}
                </div>

                <div className="form-group">
                  <label className="form-label">Broadcast Content / Instructions *</label>
                  <textarea
                    rows={3}
                    className={`form-input ${formErrors.message ? 'error' : ''}`}
                    placeholder="Provide operational directives, staging areas, or immediate actions..."
                    value={formData.message}
                    onChange={(e) => setFormData({ ...formData, message: e.target.value })}
                    style={{ paddingLeft: '14px' }}
                  />
                  {formErrors.message && (
                    <span className="form-error-text">{formErrors.message}</span>
                  )}
                </div>

                <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: '12px' }}>
                  <div className="form-group">
                    <label className="form-label">Alert Priority</label>
                    <select
                      className="form-input"
                      value={formData.priority}
                      onChange={(e) => setFormData({ ...formData, priority: e.target.value })}
                      style={{ paddingLeft: '14px' }}
                    >
                      <option value="CRITICAL">CRITICAL</option>
                      <option value="HIGH">HIGH</option>
                      <option value="MEDIUM">MEDIUM</option>
                      <option value="LOW">LOW</option>
                    </select>
                  </div>

                  <div className="form-group">
                    <label className="form-label">Target Role Filter</label>
                    <select
                      className="form-input"
                      value={formData.recipientRole}
                      onChange={(e) => setFormData({ ...formData, recipientRole: e.target.value })}
                      style={{ paddingLeft: '14px' }}
                    >
                      <option value="ALL">All Roles</option>
                      <option value="EMERGENCY_OFFICIAL">Emergency Officials</option>
                      <option value="FIELD_RESPONDER">Field Responders</option>
                      <option value="ADMIN">Administrators</option>
                    </select>
                  </div>
                </div>

                <div className="form-group">
                  <label className="form-label">Target Recipient (Username or ALL)</label>
                  <input
                    type="text"
                    className="form-input"
                    placeholder="ALL (or specific username)"
                    value={formData.recipient}
                    onChange={(e) => setFormData({ ...formData, recipient: e.target.value })}
                  />
                </div>
              </div>

              <div className="modal-footer">
                <button
                  type="button"
                  className="btn btn-secondary"
                  onClick={() => setIsBroadcastOpen(false)}
                  disabled={submitting}
                >
                  Cancel
                </button>
                <button type="submit" className="btn btn-primary" disabled={submitting}>
                  {submitting ? 'Transmitting...' : 'Send Broadcast'}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}

      {/* DETAILS MODAL */}
      {isDetailsOpen && selectedNotification && (
        <div className="modal-backdrop" onClick={() => setIsDetailsOpen(false)}>
          <div className="modal-dialog" onClick={(e) => e.stopPropagation()}>
            <div className="modal-header">
              <h3 className="modal-title">
                <Info size={18} color="var(--color-secondary)" />
                Notification #{selectedNotification.id} Details
              </h3>
              <button className="modal-close-btn" onClick={() => setIsDetailsOpen(false)}>
                <X size={18} />
              </button>
            </div>
            <div className="modal-body">
              <div className="detail-grid">
                <div className="detail-item">
                  <span className="detail-label">Type</span>
                  <span className="detail-value">{selectedNotification.type?.replace(/_/g, ' ')}</span>
                </div>
                <div className="detail-item">
                  <span className="detail-label">Priority</span>
                  <span className={`badge ${getPriorityBadge(selectedNotification.priority)}`} style={{ alignSelf: 'flex-start' }}>
                    {selectedNotification.priority}
                  </span>
                </div>
                <div className="detail-item">
                  <span className="detail-label">Recipient</span>
                  <span className="detail-value">{selectedNotification.recipient}</span>
                </div>
                <div className="detail-item">
                  <span className="detail-label">Delivery Status</span>
                  <span className="detail-value">{selectedNotification.status}</span>
                </div>
                <div className="detail-item">
                  <span className="detail-label">Created At</span>
                  <span className="detail-value">{formatDate(selectedNotification.createdAt)}</span>
                </div>
                <div className="detail-item">
                  <span className="detail-label">Read At</span>
                  <span className="detail-value">{formatDate(selectedNotification.readAt)}</span>
                </div>
              </div>

              <div className="detail-item" style={{ marginTop: '12px' }}>
                <span className="detail-label">Title</span>
                <p style={{ fontWeight: 600, fontSize: '15px', color: 'var(--color-primary)' }}>
                  {selectedNotification.title}
                </p>
              </div>

              <div className="detail-item">
                <span className="detail-label">Message</span>
                <p style={{ fontSize: '14px', lineHeight: 1.6, color: 'var(--color-text)' }}>
                  {selectedNotification.message}
                </p>
              </div>

              {selectedNotification.correlationId && (
                <div className="detail-item">
                  <span className="detail-label">Trace Correlation ID</span>
                  <span style={{ fontFamily: 'monospace', fontSize: '12px', color: 'var(--color-text-muted)' }}>
                    {selectedNotification.correlationId}
                  </span>
                </div>
              )}
            </div>
            <div className="modal-footer">
              {(selectedNotification.status === 'SENT' || selectedNotification.status === 'PENDING') && (
                <button
                  className="btn btn-primary"
                  onClick={() => {
                    handleMarkAsRead(selectedNotification.id);
                    setIsDetailsOpen(false);
                  }}
                >
                  <Check size={14} />
                  <span>Mark as Read</span>
                </button>
              )}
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

export default Notifications;
