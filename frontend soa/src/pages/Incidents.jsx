import React, { useState, useEffect, useCallback } from 'react';
import {
  AlertOctagon,
  Plus,
  RefreshCw,
  Search,
  Eye,
  Edit2,
  Trash2,
  Clock,
  MapPin,
  X,
  CheckCircle,
  AlertCircle,
  Activity,
  History,
} from 'lucide-react';
import incidentService from '../services/incidentService';
import Loading from '../components/Loading';
import ErrorMessage from '../components/ErrorMessage';
import { useAuth } from '../context/AuthContext';

export const Incidents = () => {
  const { role } = useAuth();
  const userRole = (role || '').replace('ROLE_', '').toUpperCase();
  const canModify = userRole === 'ADMIN' || userRole === 'EMERGENCY_OFFICIAL';

  // State
  const [incidents, setIncidents] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);
  const [successMessage, setSuccessMessage] = useState('');

  // Filtering & Search
  const [searchTerm, setSearchTerm] = useState('');
  const [statusFilter, setStatusFilter] = useState('ALL');
  const [severityFilter, setSeverityFilter] = useState('ALL');

  // Modals state
  const [isCreateOpen, setIsCreateOpen] = useState(false);
  const [isEditOpen, setIsEditOpen] = useState(false);
  const [isDetailsOpen, setIsDetailsOpen] = useState(false);
  const [isStatusOpen, setIsStatusOpen] = useState(false);
  const [isDeleteOpen, setIsDeleteOpen] = useState(false);

  // Selected incident for action
  const [selectedIncident, setSelectedIncident] = useState(null);
  const [incidentHistory, setIncidentHistory] = useState([]);
  const [loadingHistory, setLoadingHistory] = useState(false);

  // Form State
  const [formData, setFormData] = useState({
    location: '',
    description: '',
    severity: 'MEDIUM',
    priority: 'MEDIUM',
    status: 'REPORTED',
  });
  const [newStatus, setNewStatus] = useState('');
  const [formErrors, setFormErrors] = useState({});
  const [submitting, setSubmitting] = useState(false);

  // Load Incidents
  const fetchIncidents = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      const data = await incidentService.getAllIncidents();
      setIncidents(Array.isArray(data) ? data : []);
    } catch (err) {
      setError(err.userMessage || 'Failed to load incidents. Please check API Gateway.');
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    fetchIncidents();
  }, [fetchIncidents]);

  // Dismiss success banner
  useEffect(() => {
    if (successMessage) {
      const timer = setTimeout(() => setSuccessMessage(''), 5000);
      return () => clearTimeout(timer);
    }
  }, [successMessage]);

  // Valid status transitions per backend IncidentStatus enum
  const getValidNextStatuses = (current) => {
    switch (current) {
      case 'REPORTED':
        return ['VERIFIED', 'CLOSED'];
      case 'VERIFIED':
        return ['ACTIVE', 'CLOSED'];
      case 'ACTIVE':
        return ['RESOLVED', 'CLOSED'];
      case 'RESOLVED':
        return ['CLOSED'];
      case 'IN_PROGRESS':
        return ['ACTIVE', 'RESOLVED', 'CLOSED'];
      case 'CLOSED':
      default:
        return [];
    }
  };

  // Open Create Modal
  const openCreateModal = () => {
    setFormData({
      location: '',
      description: '',
      severity: 'MEDIUM',
      priority: 'MEDIUM',
      status: 'REPORTED',
    });
    setFormErrors({});
    setIsCreateOpen(true);
  };

  // Open Edit Modal
  const openEditModal = (inc) => {
    setSelectedIncident(inc);
    setFormData({
      location: inc.location || '',
      description: inc.description || '',
      severity: inc.severity || 'MEDIUM',
      priority: inc.priority || 'MEDIUM',
      status: inc.status || 'REPORTED',
    });
    setFormErrors({});
    setIsEditOpen(true);
  };

  // Open Details Modal
  const openDetailsModal = async (inc) => {
    setSelectedIncident(inc);
    setIsDetailsOpen(true);
    setLoadingHistory(true);
    setIncidentHistory([]);
    try {
      const history = await incidentService.getIncidentHistory(inc.incidentId);
      setIncidentHistory(history);
    } catch {
      // Optional history display
    } finally {
      setLoadingHistory(false);
    }
  };

  // Open Status Update Modal
  const openStatusModal = (inc) => {
    setSelectedIncident(inc);
    const valid = getValidNextStatuses(inc.status);
    setNewStatus(valid.length > 0 ? valid[0] : '');
    setIsStatusOpen(true);
  };

  // Open Delete Confirmation
  const openDeleteModal = (inc) => {
    setSelectedIncident(inc);
    setIsDeleteOpen(true);
  };

  // Form Validation
  const validateForm = () => {
    const errs = {};
    if (!formData.location.trim()) {
      errs.location = 'Incident location is required';
    }
    if (!formData.description.trim()) {
      errs.description = 'Incident description is required';
    }
    if (!formData.severity) {
      errs.severity = 'Severity must be selected';
    }
    setFormErrors(errs);
    return Object.keys(errs).length === 0;
  };

  // Handle Create Submit
  const handleCreateSubmit = async (e) => {
    e.preventDefault();
    if (!validateForm()) return;

    setSubmitting(true);
    try {
      await incidentService.createIncident({
        location: formData.location.trim(),
        description: formData.description.trim(),
        severity: formData.severity,
        priority: formData.priority,
      });
      setSuccessMessage('Incident successfully reported and logged.');
      setIsCreateOpen(false);
      await fetchIncidents();
    } catch (err) {
      setFormErrors({ submit: err.userMessage || 'Failed to create incident.' });
    } finally {
      setSubmitting(false);
    }
  };

  // Handle Edit Submit
  const handleEditSubmit = async (e) => {
    e.preventDefault();
    if (!validateForm()) return;

    setSubmitting(true);
    try {
      await incidentService.updateIncident(selectedIncident.incidentId, {
        location: formData.location.trim(),
        description: formData.description.trim(),
        severity: formData.severity,
        priority: formData.priority,
        status: formData.status,
      });
      setSuccessMessage(`Incident #${selectedIncident.incidentId} updated successfully.`);
      setIsEditOpen(false);
      await fetchIncidents();
    } catch (err) {
      setFormErrors({ submit: err.userMessage || 'Failed to update incident.' });
    } finally {
      setSubmitting(false);
    }
  };

  // Handle Status Update Submit
  const handleStatusSubmit = async (e) => {
    e.preventDefault();
    if (!newStatus) return;

    setSubmitting(true);
    try {
      await incidentService.updateIncidentStatus(selectedIncident.incidentId, newStatus);
      setSuccessMessage(
        `Incident #${selectedIncident.incidentId} status transitioned to ${newStatus}.`
      );
      setIsStatusOpen(false);
      await fetchIncidents();
    } catch (err) {
      alert(err.userMessage || 'Failed to transition status.');
    } finally {
      setSubmitting(false);
    }
  };

  // Handle Delete Submit
  const handleDeleteSubmit = async () => {
    setSubmitting(true);
    try {
      await incidentService.deleteIncident(selectedIncident.incidentId);
      setSuccessMessage(`Incident #${selectedIncident.incidentId} removed from registry.`);
      setIsDeleteOpen(false);
      await fetchIncidents();
    } catch (err) {
      alert(err.userMessage || 'Failed to delete incident.');
    } finally {
      setSubmitting(false);
    }
  };

  // Filtered list
  const filteredIncidents = incidents.filter((inc) => {
    const matchesSearch =
      String(inc.incidentId || '').includes(searchTerm) ||
      (inc.location || '').toLowerCase().includes(searchTerm.toLowerCase()) ||
      (inc.description || '').toLowerCase().includes(searchTerm.toLowerCase());

    const matchesStatus =
      statusFilter === 'ALL' || (inc.status || '').toUpperCase() === statusFilter;

    const matchesSeverity =
      severityFilter === 'ALL' || (inc.severity || '').toUpperCase() === severityFilter;

    return matchesSearch && matchesStatus && matchesSeverity;
  });

  // Severity badge helper
  const getSeverityBadgeClass = (sev) => {
    switch ((sev || '').toUpperCase()) {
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

  // Status badge helper
  const getStatusBadgeClass = (stat) => {
    switch ((stat || '').toUpperCase()) {
      case 'ACTIVE':
      case 'IN_PROGRESS':
        return 'badge-active';
      case 'REPORTED':
        return 'badge-reported';
      case 'VERIFIED':
        return 'badge-verified';
      case 'RESOLVED':
        return 'badge-resolved';
      case 'CLOSED':
        return 'badge-closed';
      default:
        return 'badge-active';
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
          <h2 className="dashboard-title">Incident Management</h2>
          <p className="dashboard-subtitle">
            Log, verify, track severity, and update emergency situations across dispatch zones
          </p>
        </div>
        <div className="dashboard-actions">
          <button
            className="btn btn-secondary"
            onClick={fetchIncidents}
            disabled={loading}
            title="Refresh incidents"
          >
            <RefreshCw
              size={15}
              style={{ animation: loading ? 'spin 1s linear infinite' : 'none' }}
            />
            <span>Refresh</span>
          </button>
          <button className="btn btn-primary" onClick={openCreateModal}>
            <Plus size={16} />
            <span>Report Incident</span>
          </button>
        </div>
      </div>

      {/* Success banner */}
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
            placeholder="Search by ID, location, or description..."
            value={searchTerm}
            onChange={(e) => setSearchTerm(e.target.value)}
          />
        </div>

        <select
          className="filter-select"
          value={severityFilter}
          onChange={(e) => setSeverityFilter(e.target.value)}
        >
          <option value="ALL">All Severities</option>
          <option value="CRITICAL">Critical</option>
          <option value="HIGH">High</option>
          <option value="MEDIUM">Medium</option>
          <option value="LOW">Low</option>
        </select>

        <select
          className="filter-select"
          value={statusFilter}
          onChange={(e) => setStatusFilter(e.target.value)}
        >
          <option value="ALL">All Statuses</option>
          <option value="REPORTED">Reported</option>
          <option value="VERIFIED">Verified</option>
          <option value="ACTIVE">Active</option>
          <option value="RESOLVED">Resolved</option>
          <option value="CLOSED">Closed</option>
        </select>
      </div>

      {/* Main Table Content */}
      <div className="dashboard-section">
        {loading && !incidents.length ? (
          <Loading message="Loading incident records..." />
        ) : error ? (
          <ErrorMessage
            title="Unable to Load Incidents"
            message={error}
            onRetry={fetchIncidents}
          />
        ) : filteredIncidents.length === 0 ? (
          <div className="empty-state">
            <AlertOctagon size={40} color="var(--color-text-muted)" />
            <p style={{ fontWeight: 600, color: 'var(--color-text)' }}>
              No incidents match your filter criteria
            </p>
            <p style={{ fontSize: '13px' }}>
              Try adjusting your search terms or report a new emergency incident.
            </p>
          </div>
        ) : (
          <div className="table-responsive">
            <table className="data-table">
              <thead>
                <tr>
                  <th>Incident ID</th>
                  <th>Location</th>
                  <th>Description</th>
                  <th>Severity</th>
                  <th>Priority</th>
                  <th>Status</th>
                  <th>Reported Date</th>
                  <th>Actions</th>
                </tr>
              </thead>
              <tbody>
                {filteredIncidents.map((inc) => (
                  <tr key={inc.incidentId}>
                    <td className="incident-id-cell">#{inc.incidentId}</td>
                    <td>
                      <span style={{ display: 'inline-flex', alignItems: 'center', gap: '4px' }}>
                        <MapPin size={13} color="var(--color-text-muted)" />
                        {inc.location || 'Unknown'}
                      </span>
                    </td>
                    <td className="incident-desc-cell" title={inc.description}>
                      {inc.description}
                    </td>
                    <td>
                      <span className={`badge ${getSeverityBadgeClass(inc.severity)}`}>
                        {inc.severity || 'MEDIUM'}
                      </span>
                    </td>
                    <td>
                      <span style={{ fontSize: '12px', fontWeight: 600, color: 'var(--color-text-secondary)' }}>
                        {inc.priority || 'MEDIUM'}
                      </span>
                    </td>
                    <td>
                      <span className={`badge ${getStatusBadgeClass(inc.status)}`}>
                        {inc.status || 'REPORTED'}
                      </span>
                    </td>
                    <td style={{ fontSize: '13px', color: 'var(--color-text-secondary)' }}>
                      {formatDate(inc.createdAt)}
                    </td>
                    <td>
                      <div className="table-actions">
                        <button
                          className="btn-icon"
                          title="View Details & History"
                          onClick={() => openDetailsModal(inc)}
                        >
                          <Eye size={14} />
                        </button>
                        {canModify && (
                          <>
                            <button
                              className="btn-icon"
                              title="Update Status"
                              onClick={() => openStatusModal(inc)}
                            >
                              <Activity size={14} />
                            </button>
                            <button
                              className="btn-icon"
                              title="Edit Incident"
                              onClick={() => openEditModal(inc)}
                            >
                              <Edit2 size={14} />
                            </button>
                            {userRole === 'ADMIN' && (
                              <button
                                className="btn-icon danger"
                                title="Delete Incident"
                                onClick={() => openDeleteModal(inc)}
                              >
                                <Trash2 size={14} />
                              </button>
                            )}
                          </>
                        )}
                      </div>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </div>

      {/* CREATE MODAL */}
      {isCreateOpen && (
        <div className="modal-backdrop" onClick={() => setIsCreateOpen(false)}>
          <div className="modal-dialog" onClick={(e) => e.stopPropagation()}>
            <div className="modal-header">
              <h3 className="modal-title">
                <AlertOctagon size={18} color="var(--color-secondary)" />
                Report New Emergency Incident
              </h3>
              <button className="modal-close-btn" onClick={() => setIsCreateOpen(false)}>
                <X size={18} />
              </button>
            </div>
            <form onSubmit={handleCreateSubmit}>
              <div className="modal-body">
                {formErrors.submit && (
                  <div className="alert alert-danger">
                    <AlertCircle size={16} />
                    <span>{formErrors.submit}</span>
                  </div>
                )}
                <div className="form-group">
                  <label className="form-label">
                    Incident Location *
                  </label>
                  <input
                    type="text"
                    className={`form-input ${formErrors.location ? 'error' : ''}`}
                    placeholder="e.g. Sector 4, North River Bridge, Downtown"
                    value={formData.location}
                    onChange={(e) => setFormData({ ...formData, location: e.target.value })}
                  />
                  {formErrors.location && (
                    <span className="form-error-text">{formErrors.location}</span>
                  )}
                </div>

                <div className="form-group">
                  <label className="form-label">
                    Description & Situation Report *
                  </label>
                  <textarea
                    rows={3}
                    className={`form-input ${formErrors.description ? 'error' : ''}`}
                    placeholder="Describe the emergency, casualties, hazards, or immediate requirements..."
                    value={formData.description}
                    onChange={(e) => setFormData({ ...formData, description: e.target.value })}
                    style={{ paddingLeft: '14px' }}
                  />
                  {formErrors.description && (
                    <span className="form-error-text">{formErrors.description}</span>
                  )}
                </div>

                <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: '12px' }}>
                  <div className="form-group">
                    <label className="form-label">Severity Level *</label>
                    <select
                      className="form-input"
                      value={formData.severity}
                      onChange={(e) => setFormData({ ...formData, severity: e.target.value })}
                      style={{ paddingLeft: '14px' }}
                    >
                      <option value="LOW">LOW</option>
                      <option value="MEDIUM">MEDIUM</option>
                      <option value="HIGH">HIGH</option>
                      <option value="CRITICAL">CRITICAL</option>
                    </select>
                  </div>

                  <div className="form-group">
                    <label className="form-label">Dispatch Priority</label>
                    <select
                      className="form-input"
                      value={formData.priority}
                      onChange={(e) => setFormData({ ...formData, priority: e.target.value })}
                      style={{ paddingLeft: '14px' }}
                    >
                      <option value="LOW">LOW</option>
                      <option value="MEDIUM">MEDIUM</option>
                      <option value="HIGH">HIGH</option>
                    </select>
                  </div>
                </div>
              </div>

              <div className="modal-footer">
                <button
                  type="button"
                  className="btn btn-secondary"
                  onClick={() => setIsCreateOpen(false)}
                  disabled={submitting}
                >
                  Cancel
                </button>
                <button type="submit" className="btn btn-primary" disabled={submitting}>
                  {submitting ? 'Submitting...' : 'Log Incident'}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}

      {/* EDIT MODAL */}
      {isEditOpen && selectedIncident && (
        <div className="modal-backdrop" onClick={() => setIsEditOpen(false)}>
          <div className="modal-dialog" onClick={(e) => e.stopPropagation()}>
            <div className="modal-header">
              <h3 className="modal-title">
                <Edit2 size={18} color="var(--color-secondary)" />
                Edit Incident #{selectedIncident.incidentId}
              </h3>
              <button className="modal-close-btn" onClick={() => setIsEditOpen(false)}>
                <X size={18} />
              </button>
            </div>
            <form onSubmit={handleEditSubmit}>
              <div className="modal-body">
                {formErrors.submit && (
                  <div className="alert alert-danger">
                    <AlertCircle size={16} />
                    <span>{formErrors.submit}</span>
                  </div>
                )}
                <div className="form-group">
                  <label className="form-label">Location *</label>
                  <input
                    type="text"
                    className="form-input"
                    value={formData.location}
                    onChange={(e) => setFormData({ ...formData, location: e.target.value })}
                  />
                </div>

                <div className="form-group">
                  <label className="form-label">Description *</label>
                  <textarea
                    rows={3}
                    className="form-input"
                    value={formData.description}
                    onChange={(e) => setFormData({ ...formData, description: e.target.value })}
                    style={{ paddingLeft: '14px' }}
                  />
                </div>

                <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: '12px' }}>
                  <div className="form-group">
                    <label className="form-label">Severity</label>
                    <select
                      className="form-input"
                      value={formData.severity}
                      onChange={(e) => setFormData({ ...formData, severity: e.target.value })}
                      style={{ paddingLeft: '14px' }}
                    >
                      <option value="LOW">LOW</option>
                      <option value="MEDIUM">MEDIUM</option>
                      <option value="HIGH">HIGH</option>
                      <option value="CRITICAL">CRITICAL</option>
                    </select>
                  </div>

                  <div className="form-group">
                    <label className="form-label">Priority</label>
                    <select
                      className="form-input"
                      value={formData.priority}
                      onChange={(e) => setFormData({ ...formData, priority: e.target.value })}
                      style={{ paddingLeft: '14px' }}
                    >
                      <option value="LOW">LOW</option>
                      <option value="MEDIUM">MEDIUM</option>
                      <option value="HIGH">HIGH</option>
                    </select>
                  </div>
                </div>
              </div>

              <div className="modal-footer">
                <button
                  type="button"
                  className="btn btn-secondary"
                  onClick={() => setIsEditOpen(false)}
                  disabled={submitting}
                >
                  Cancel
                </button>
                <button type="submit" className="btn btn-primary" disabled={submitting}>
                  {submitting ? 'Saving...' : 'Save Changes'}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}

      {/* STATUS TRANSITION MODAL */}
      {isStatusOpen && selectedIncident && (
        <div className="modal-backdrop" onClick={() => setIsStatusOpen(false)}>
          <div className="modal-dialog" onClick={(e) => e.stopPropagation()}>
            <div className="modal-header">
              <h3 className="modal-title">
                <Activity size={18} color="var(--color-secondary)" />
                Transition Incident #{selectedIncident.incidentId} Status
              </h3>
              <button className="modal-close-btn" onClick={() => setIsStatusOpen(false)}>
                <X size={18} />
              </button>
            </div>
            <form onSubmit={handleStatusSubmit}>
              <div className="modal-body">
                <p style={{ fontSize: '14px', color: 'var(--color-text-secondary)' }}>
                  Current Status: <strong>{selectedIncident.status}</strong>
                </p>

                {getValidNextStatuses(selectedIncident.status).length === 0 ? (
                  <div className="alert alert-danger">
                    <span>This incident is in a terminal status and cannot be transitioned further.</span>
                  </div>
                ) : (
                  <div className="form-group">
                    <label className="form-label">Permitted Next Status *</label>
                    <select
                      className="form-input"
                      value={newStatus}
                      onChange={(e) => setNewStatus(e.target.value)}
                      style={{ paddingLeft: '14px' }}
                    >
                      {getValidNextStatuses(selectedIncident.status).map((st) => (
                        <option key={st} value={st}>
                          {st}
                        </option>
                      ))}
                    </select>
                  </div>
                )}
              </div>

              <div className="modal-footer">
                <button
                  type="button"
                  className="btn btn-secondary"
                  onClick={() => setIsStatusOpen(false)}
                  disabled={submitting}
                >
                  Cancel
                </button>
                <button
                  type="submit"
                  className="btn btn-primary"
                  disabled={submitting || getValidNextStatuses(selectedIncident.status).length === 0}
                >
                  {submitting ? 'Updating...' : 'Update Status'}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}

      {/* DETAILS & HISTORY MODAL */}
      {isDetailsOpen && selectedIncident && (
        <div className="modal-backdrop" onClick={() => setIsDetailsOpen(false)}>
          <div className="modal-dialog modal-lg" onClick={(e) => e.stopPropagation()}>
            <div className="modal-header">
              <h3 className="modal-title">
                <Eye size={18} color="var(--color-secondary)" />
                Incident #{selectedIncident.incidentId} Details
              </h3>
              <button className="modal-close-btn" onClick={() => setIsDetailsOpen(false)}>
                <X size={18} />
              </button>
            </div>
            <div className="modal-body">
              <div className="detail-grid">
                <div className="detail-item">
                  <span className="detail-label">Location</span>
                  <span className="detail-value">{selectedIncident.location}</span>
                </div>
                <div className="detail-item">
                  <span className="detail-label">Status</span>
                  <span className={`badge ${getStatusBadgeClass(selectedIncident.status)}`} style={{ alignSelf: 'flex-start' }}>
                    {selectedIncident.status}
                  </span>
                </div>
                <div className="detail-item">
                  <span className="detail-label">Severity</span>
                  <span className={`badge ${getSeverityBadgeClass(selectedIncident.severity)}`} style={{ alignSelf: 'flex-start' }}>
                    {selectedIncident.severity}
                  </span>
                </div>
                <div className="detail-item">
                  <span className="detail-label">Priority</span>
                  <span className="detail-value">{selectedIncident.priority || 'MEDIUM'}</span>
                </div>
                <div className="detail-item">
                  <span className="detail-label">Logged At</span>
                  <span className="detail-value">{formatDate(selectedIncident.createdAt)}</span>
                </div>
                <div className="detail-item">
                  <span className="detail-label">Resolved At</span>
                  <span className="detail-value">{formatDate(selectedIncident.resolvedAt)}</span>
                </div>
              </div>

              <div className="detail-item" style={{ marginTop: '8px' }}>
                <span className="detail-label">Full Description</span>
                <p style={{ fontSize: '14px', lineHeight: 1.6, color: 'var(--color-text)' }}>
                  {selectedIncident.description}
                </p>
              </div>

              {/* History Timeline */}
              <div style={{ marginTop: '16px' }}>
                <h4 style={{ fontSize: '14px', fontWeight: 700, marginBottom: '8px', display: 'flex', alignItems: 'center', gap: '6px' }}>
                  <History size={15} />
                  Status Transition History
                </h4>
                {loadingHistory ? (
                  <span style={{ fontSize: '13px', color: 'var(--color-text-muted)' }}>Loading history trail...</span>
                ) : incidentHistory.length === 0 ? (
                  <span style={{ fontSize: '13px', color: 'var(--color-text-muted)' }}>No status transition events logged yet.</span>
                ) : (
                  <div style={{ display: 'flex', flexDirection: 'column', gap: '8px' }}>
                    {incidentHistory.map((h, idx) => (
                      <div
                        key={idx}
                        style={{
                          padding: '8px 12px',
                          backgroundColor: 'var(--color-bg)',
                          borderRadius: 'var(--radius-sm)',
                          fontSize: '13px',
                          display: 'flex',
                          justifyContent: 'space-between',
                        }}
                      >
                        <span>
                          <strong>{h.previousStatus || 'INIT'}</strong> → <strong>{h.newStatus}</strong>
                          {h.changedBy && <span style={{ color: 'var(--color-text-muted)' }}> by {h.changedBy}</span>}
                        </span>
                        <span style={{ color: 'var(--color-text-muted)', fontSize: '12px' }}>
                          {formatDate(h.changedAt || h.timestamp)}
                        </span>
                      </div>
                    ))}
                  </div>
                )}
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

      {/* DELETE CONFIRMATION MODAL */}
      {isDeleteOpen && selectedIncident && (
        <div className="modal-backdrop" onClick={() => setIsDeleteOpen(false)}>
          <div className="modal-dialog" onClick={(e) => e.stopPropagation()}>
            <div className="modal-header">
              <h3 className="modal-title" style={{ color: 'var(--color-critical)' }}>
                <Trash2 size={18} />
                Confirm Incident Deletion
              </h3>
              <button className="modal-close-btn" onClick={() => setIsDeleteOpen(false)}>
                <X size={18} />
              </button>
            </div>
            <div className="modal-body">
              <p style={{ fontSize: '14px', lineHeight: 1.5 }}>
                Are you sure you want to permanently delete <strong>Incident #{selectedIncident.incidentId}</strong> ({selectedIncident.location})?
              </p>
              <div className="alert alert-danger" style={{ marginTop: '8px' }}>
                <AlertCircle size={16} />
                <span>This action is destructive and will remove all associated dispatch records.</span>
              </div>
            </div>
            <div className="modal-footer">
              <button
                type="button"
                className="btn btn-secondary"
                onClick={() => setIsDeleteOpen(false)}
                disabled={submitting}
              >
                Cancel
              </button>
              <button
                type="button"
                className="btn btn-danger"
                onClick={handleDeleteSubmit}
                disabled={submitting}
              >
                {submitting ? 'Deleting...' : 'Confirm Delete'}
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
};

export default Incidents;
