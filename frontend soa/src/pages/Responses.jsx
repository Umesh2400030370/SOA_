import React, { useState, useEffect, useCallback } from 'react';
import {
  Activity,
  Plus,
  RefreshCw,
  Search,
  Eye,
  RotateCcw,
  CheckCircle2,
  Clock,
  MapPin,
  X,
  AlertCircle,
  Truck,
  AlertOctagon,
  Wand2,
  History,
} from 'lucide-react';
import responseService from '../services/responseService';
import incidentService from '../services/incidentService';
import resourceService from '../services/resourceService';
import Loading from '../components/Loading';
import ErrorMessage from '../components/ErrorMessage';
import { useAuth } from '../context/AuthContext';

export const Responses = () => {
  const { role } = useAuth();
  const userRole = (role || '').replace('ROLE_', '').toUpperCase();
  const canModify = userRole === 'ADMIN' || userRole === 'EMERGENCY_OFFICIAL';

  // State
  const [responses, setResponses] = useState([]);
  const [incidents, setIncidents] = useState([]);
  const [resources, setResources] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);
  const [successMessage, setSuccessMessage] = useState('');

  // Filtering & Search
  const [searchTerm, setSearchTerm] = useState('');
  const [statusFilter, setStatusFilter] = useState('ALL');

  // Modals
  const [isCreateOpen, setIsCreateOpen] = useState(false);
  const [isAutoAllocateOpen, setIsAutoAllocateOpen] = useState(false);
  const [isStatusOpen, setIsStatusOpen] = useState(false);
  const [isDetailsOpen, setIsDetailsOpen] = useState(false);

  // Selected Response
  const [selectedResponse, setSelectedResponse] = useState(null);
  const [responseHistory, setResponseHistory] = useState([]);
  const [loadingHistory, setLoadingHistory] = useState(false);

  // Form State
  const [formData, setFormData] = useState({
    incidentId: '',
    resourceId: '',
  });
  const [autoIncidentId, setAutoIncidentId] = useState('');
  const [newStatus, setNewStatus] = useState('');
  const [statusReason, setStatusReason] = useState('');
  const [formErrors, setFormErrors] = useState({});
  const [submitting, setSubmitting] = useState(false);

  // Fetch all responses and lookup data
  const fetchData = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      const [resps, incs, rscs] = await Promise.all([
        responseService.getAllResponses(),
        incidentService.getAllIncidents().catch(() => []),
        resourceService.getAllResources().catch(() => []),
      ]);
      setResponses(Array.isArray(resps) ? resps : []);
      setIncidents(Array.isArray(incs) ? incs : []);
      setResources(Array.isArray(rscs) ? rscs : []);
    } catch (err) {
      setError(err.userMessage || 'Failed to load dispatch and response records.');
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    fetchData();
  }, [fetchData]);

  useEffect(() => {
    if (successMessage) {
      const timer = setTimeout(() => setSuccessMessage(''), 5000);
      return () => clearTimeout(timer);
    }
  }, [successMessage]);

  // Valid next statuses per backend ResponseStatus enum
  const getValidNextStatuses = (current) => {
    switch (current) {
      case 'ASSIGNED':
        return ['DISPATCHED', 'IN_PROGRESS', 'CANCELLED'];
      case 'DISPATCHED':
        return ['IN_PROGRESS', 'CANCELLED'];
      case 'IN_PROGRESS':
        return ['COMPLETED', 'CANCELLED'];
      case 'COMPLETED':
      case 'CANCELLED':
      default:
        return [];
    }
  };

  // Open Create Modal
  const openCreateModal = () => {
    setFormData({
      incidentId: incidents.length > 0 ? String(incidents[0].incidentId) : '',
      resourceId: resources.length > 0 ? String(resources[0].resourceId) : '',
    });
    setFormErrors({});
    setIsCreateOpen(true);
  };

  // Open Auto Allocate Modal
  const openAutoAllocateModal = () => {
    // Select first active incident if available
    const activeInc = incidents.find(
      (i) => i.status === 'ACTIVE' || i.status === 'VERIFIED' || i.status === 'REPORTED'
    );
    setAutoIncidentId(activeInc ? String(activeInc.incidentId) : (incidents[0] ? String(incidents[0].incidentId) : ''));
    setFormErrors({});
    setIsAutoAllocateOpen(true);
  };

  // Open Status Modal
  const openStatusModal = (resp) => {
    setSelectedResponse(resp);
    const valid = getValidNextStatuses(resp.responseStatus || resp.status);
    setNewStatus(valid.length > 0 ? valid[0] : '');
    setStatusReason('');
    setIsStatusOpen(true);
  };

  // Open Details Modal
  const openDetailsModal = async (resp) => {
    setSelectedResponse(resp);
    setIsDetailsOpen(true);
    setLoadingHistory(true);
    setResponseHistory([]);
    try {
      const history = await responseService.getResponseHistory(resp.responseId);
      setResponseHistory(history);
    } catch {
      // Optional history
    } finally {
      setLoadingHistory(false);
    }
  };

  // Submit manual creation
  const handleCreateSubmit = async (e) => {
    e.preventDefault();
    const errs = {};
    if (!formData.incidentId) errs.incidentId = 'Select an incident';
    if (!formData.resourceId) errs.resourceId = 'Select a resource unit';
    if (Object.keys(errs).length > 0) {
      setFormErrors(errs);
      return;
    }

    setSubmitting(true);
    try {
      await responseService.createResponse({
        incidentId: Number(formData.incidentId),
        resourceId: Number(formData.resourceId),
      });
      setSuccessMessage('Response mission successfully created and resource assigned.');
      setIsCreateOpen(false);
      await fetchData();
    } catch (err) {
      setFormErrors({ submit: err.userMessage || 'Failed to allocate resource.' });
    } finally {
      setSubmitting(false);
    }
  };

  // Submit auto-allocation
  const handleAutoAllocateSubmit = async (e) => {
    e.preventDefault();
    if (!autoIncidentId) {
      setFormErrors({ auto: 'Select an incident for automated allocation' });
      return;
    }

    setSubmitting(true);
    try {
      const result = await responseService.allocateForIncident(Number(autoIncidentId));
      setSuccessMessage(
        result.message || `Automated dispatch complete: Resource assigned to Incident #${autoIncidentId}.`
      );
      setIsAutoAllocateOpen(false);
      await fetchData();
    } catch (err) {
      setFormErrors({ auto: err.userMessage || 'Automated allocation failed. No suitable resource available.' });
    } finally {
      setSubmitting(false);
    }
  };

  // Submit status update
  const handleStatusSubmit = async (e) => {
    e.preventDefault();
    if (!newStatus) return;

    setSubmitting(true);
    try {
      await responseService.updateStatus(
        selectedResponse.responseId,
        newStatus,
        statusReason.trim()
      );
      setSuccessMessage(
        `Response #${selectedResponse.responseId} mission transitioned to ${newStatus}.`
      );
      setIsStatusOpen(false);
      await fetchData();
    } catch (err) {
      alert(err.userMessage || 'Failed to update response status.');
    } finally {
      setSubmitting(false);
    }
  };

  // Filtered List
  const filteredResponses = responses.filter((resp) => {
    const id = String(resp.responseId || '');
    const incId = String(resp.incidentId || '');
    const resId = String(resp.resourceId || '');
    const status = (resp.responseStatus || resp.status || '').toUpperCase();

    const matchesSearch =
      id.includes(searchTerm) || incId.includes(searchTerm) || resId.includes(searchTerm);

    const matchesStatus = statusFilter === 'ALL' || status === statusFilter;

    return matchesSearch && matchesStatus;
  });

  // Badge helpers
  const getStatusBadgeClass = (stat) => {
    switch ((stat || '').toUpperCase()) {
      case 'ASSIGNED':
        return 'badge-medium';
      case 'DISPATCHED':
        return 'badge-active';
      case 'IN_PROGRESS':
        return 'badge-high';
      case 'COMPLETED':
        return 'badge-low';
      case 'CANCELLED':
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
          <h2 className="dashboard-title">Response Missions & Dispatch</h2>
          <p className="dashboard-subtitle">
            Coordinate rescue resource allocations, live mission dispatches, and arrival status
          </p>
        </div>
        <div className="dashboard-actions">
          <button
            className="btn btn-secondary"
            onClick={fetchData}
            disabled={loading}
            title="Refresh responses"
          >
            <RefreshCw
              size={15}
              style={{ animation: loading ? 'spin 1s linear infinite' : 'none' }}
            />
            <span>Refresh</span>
          </button>
          {canModify && (
            <>
              <button
                className="btn btn-secondary"
                onClick={openAutoAllocateModal}
                title="Use automated resource selection algorithm"
              >
                <Wand2 size={16} />
                <span>Auto-Allocate</span>
              </button>
              <button className="btn btn-primary" onClick={openCreateModal}>
                <Plus size={16} />
                <span>Assign Resource</span>
              </button>
            </>
          )}
        </div>
      </div>

      {/* Success banner */}
      {successMessage && (
        <div className="alert-banner success">
          <div style={{ display: 'flex', alignItems: 'center', gap: '8px' }}>
            <CheckCircle2 size={16} />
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
            placeholder="Search by Response ID, Incident ID, or Resource ID..."
            value={searchTerm}
            onChange={(e) => setSearchTerm(e.target.value)}
          />
        </div>

        <select
          className="filter-select"
          value={statusFilter}
          onChange={(e) => setStatusFilter(e.target.value)}
        >
          <option value="ALL">All Mission Statuses</option>
          <option value="ASSIGNED">Assigned</option>
          <option value="DISPATCHED">Dispatched</option>
          <option value="IN_PROGRESS">In Progress</option>
          <option value="COMPLETED">Completed</option>
          <option value="CANCELLED">Cancelled</option>
        </select>
      </div>

      {/* Main Table */}
      <div className="dashboard-section">
        {loading && !responses.length ? (
          <Loading message="Loading response missions..." />
        ) : error ? (
          <ErrorMessage
            title="Unable to Load Response Allocations"
            message={error}
            onRetry={fetchData}
          />
        ) : filteredResponses.length === 0 ? (
          <div className="empty-state">
            <Activity size={40} color="var(--color-text-muted)" />
            <p style={{ fontWeight: 600, color: 'var(--color-text)' }}>
              No response allocations found
            </p>
            <p style={{ fontSize: '13px' }}>
              Assign an available rescue unit to a reported emergency incident above.
            </p>
          </div>
        ) : (
          <div className="table-responsive">
            <table className="data-table">
              <thead>
                <tr>
                  <th>Response ID</th>
                  <th>Target Incident</th>
                  <th>Assigned Resource</th>
                  <th>Mission Status</th>
                  <th>Assigned At</th>
                  <th>Dispatched At</th>
                  <th>Completed At</th>
                  <th>Actions</th>
                </tr>
              </thead>
              <tbody>
                {filteredResponses.map((resp) => {
                  const status = resp.responseStatus || resp.status;
                  const inc = incidents.find((i) => i.incidentId === resp.incidentId);
                  const res = resources.find((r) => r.resourceId === resp.resourceId);

                  return (
                    <tr key={resp.responseId}>
                      <td className="incident-id-cell">#{resp.responseId}</td>
                      <td>
                        <span style={{ fontWeight: 600, color: 'var(--color-primary)' }}>
                          Incident #{resp.incidentId}
                        </span>
                        {inc && (
                          <span style={{ display: 'block', fontSize: '12px', color: 'var(--color-text-muted)' }}>
                            {inc.location} ({inc.severity})
                          </span>
                        )}
                      </td>
                      <td>
                        <span style={{ fontWeight: 600, color: 'var(--color-secondary)' }}>
                          Resource #{resp.resourceId}
                        </span>
                        {res && (
                          <span style={{ display: 'block', fontSize: '12px', color: 'var(--color-text-muted)' }}>
                            {res.type?.replace(/_/g, ' ')} • {res.location}
                          </span>
                        )}
                      </td>
                      <td>
                        <span className={`badge ${getStatusBadgeClass(status)}`}>
                          {status || 'ASSIGNED'}
                        </span>
                      </td>
                      <td style={{ fontSize: '13px', color: 'var(--color-text-secondary)' }}>
                        {formatDate(resp.assignedAt || resp.createdAt)}
                      </td>
                      <td style={{ fontSize: '13px', color: 'var(--color-text-secondary)' }}>
                        {formatDate(resp.dispatchedAt)}
                      </td>
                      <td style={{ fontSize: '13px', color: 'var(--color-text-secondary)' }}>
                        {formatDate(resp.completedAt)}
                      </td>
                      <td>
                        <div className="table-actions">
                          <button
                            className="btn-icon"
                            title="View Response Details"
                            onClick={() => openDetailsModal(resp)}
                          >
                            <Eye size={14} />
                          </button>
                          {canModify && getValidNextStatuses(status).length > 0 && (
                            <button
                              className="btn-icon"
                              title="Transition Mission Status"
                              onClick={() => openStatusModal(resp)}
                            >
                              <RotateCcw size={14} />
                            </button>
                          )}
                        </div>
                      </td>
                    </tr>
                  );
                })}
              </tbody>
            </table>
          </div>
        )}
      </div>

      {/* MANUAL ASSIGN MODAL */}
      {isCreateOpen && (
        <div className="modal-backdrop" onClick={() => setIsCreateOpen(false)}>
          <div className="modal-dialog" onClick={(e) => e.stopPropagation()}>
            <div className="modal-header">
              <h3 className="modal-title">
                <Activity size={18} color="var(--color-secondary)" />
                Manual Resource Allocation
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
                  <label className="form-label">Select Incident *</label>
                  <select
                    className="form-input"
                    value={formData.incidentId}
                    onChange={(e) => setFormData({ ...formData, incidentId: e.target.value })}
                    style={{ paddingLeft: '14px' }}
                  >
                    <option value="">-- Choose an active incident --</option>
                    {incidents.map((inc) => (
                      <option key={inc.incidentId} value={inc.incidentId}>
                        #{inc.incidentId} - {inc.location} [{inc.severity}] ({inc.status})
                      </option>
                    ))}
                  </select>
                  {formErrors.incidentId && (
                    <span className="form-error-text">{formErrors.incidentId}</span>
                  )}
                </div>

                <div className="form-group">
                  <label className="form-label">Select Resource Unit *</label>
                  <select
                    className="form-input"
                    value={formData.resourceId}
                    onChange={(e) => setFormData({ ...formData, resourceId: e.target.value })}
                    style={{ paddingLeft: '14px' }}
                  >
                    <option value="">-- Choose an available rescue resource --</option>
                    {resources.map((res) => (
                      <option key={res.resourceId} value={res.resourceId}>
                        #{res.resourceId} - {res.type?.replace(/_/g, ' ')} @ {res.location} [Status: {res.availability}]
                      </option>
                    ))}
                  </select>
                  {formErrors.resourceId && (
                    <span className="form-error-text">{formErrors.resourceId}</span>
                  )}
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
                  {submitting ? 'Assigning...' : 'Assign & Dispatch'}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}

      {/* AUTO-ALLOCATE MODAL */}
      {isAutoAllocateOpen && (
        <div className="modal-backdrop" onClick={() => setIsAutoAllocateOpen(false)}>
          <div className="modal-dialog" onClick={(e) => e.stopPropagation()}>
            <div className="modal-header">
              <h3 className="modal-title">
                <Wand2 size={18} color="var(--color-secondary)" />
                Automated Resource Selection Strategy
              </h3>
              <button className="modal-close-btn" onClick={() => setIsAutoAllocateOpen(false)}>
                <X size={18} />
              </button>
            </div>
            <form onSubmit={handleAutoAllocateSubmit}>
              <div className="modal-body">
                <p style={{ fontSize: '13px', color: 'var(--color-text-secondary)', lineHeight: 1.5 }}>
                  The backend allocation strategy matches the optimal available resource based on incident severity, resource type priority, and proximity.
                </p>

                {formErrors.auto && (
                  <div className="alert alert-danger" style={{ marginTop: '8px' }}>
                    <AlertCircle size={16} />
                    <span>{formErrors.auto}</span>
                  </div>
                )}

                <div className="form-group" style={{ marginTop: '12px' }}>
                  <label className="form-label">Target Incident *</label>
                  <select
                    className="form-input"
                    value={autoIncidentId}
                    onChange={(e) => setAutoIncidentId(e.target.value)}
                    style={{ paddingLeft: '14px' }}
                  >
                    <option value="">-- Select Incident --</option>
                    {incidents
                      .filter((i) => i.status !== 'CLOSED' && i.status !== 'RESOLVED')
                      .map((inc) => (
                        <option key={inc.incidentId} value={inc.incidentId}>
                          #{inc.incidentId} - {inc.location} ({inc.severity})
                        </option>
                      ))}
                  </select>
                </div>
              </div>

              <div className="modal-footer">
                <button
                  type="button"
                  className="btn btn-secondary"
                  onClick={() => setIsAutoAllocateOpen(false)}
                  disabled={submitting}
                >
                  Cancel
                </button>
                <button type="submit" className="btn btn-primary" disabled={submitting}>
                  {submitting ? 'Allocating...' : 'Trigger Auto-Allocation'}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}

      {/* STATUS UPDATE MODAL */}
      {isStatusOpen && selectedResponse && (
        <div className="modal-backdrop" onClick={() => setIsStatusOpen(false)}>
          <div className="modal-dialog" onClick={(e) => e.stopPropagation()}>
            <div className="modal-header">
              <h3 className="modal-title">
                <RotateCcw size={18} color="var(--color-secondary)" />
                Update Response #{selectedResponse.responseId} Status
              </h3>
              <button className="modal-close-btn" onClick={() => setIsStatusOpen(false)}>
                <X size={18} />
              </button>
            </div>
            <form onSubmit={handleStatusSubmit}>
              <div className="modal-body">
                <p style={{ fontSize: '14px', color: 'var(--color-text-secondary)' }}>
                  Current Status:{' '}
                  <span className={`badge ${getStatusBadgeClass(selectedResponse.responseStatus || selectedResponse.status)}`}>
                    {selectedResponse.responseStatus || selectedResponse.status}
                  </span>
                </p>

                <div className="form-group">
                  <label className="form-label">Target Next Status *</label>
                  <select
                    className="form-input"
                    value={newStatus}
                    onChange={(e) => setNewStatus(e.target.value)}
                    style={{ paddingLeft: '14px' }}
                  >
                    {getValidNextStatuses(selectedResponse.responseStatus || selectedResponse.status).map((st) => (
                      <option key={st} value={st}>
                        {st}
                      </option>
                    ))}
                  </select>
                </div>

                <div className="form-group">
                  <label className="form-label">Notes or Operational Reason</label>
                  <input
                    type="text"
                    className="form-input"
                    placeholder="e.g. Unit arrived on scene, Mission completed successfully"
                    value={statusReason}
                    onChange={(e) => setStatusReason(e.target.value)}
                    style={{ paddingLeft: '14px' }}
                  />
                </div>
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
                <button type="submit" className="btn btn-primary" disabled={submitting}>
                  {submitting ? 'Updating...' : 'Confirm Status Update'}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}

      {/* DETAILS & TIMELINE MODAL */}
      {isDetailsOpen && selectedResponse && (
        <div className="modal-backdrop" onClick={() => setIsDetailsOpen(false)}>
          <div className="modal-dialog modal-lg" onClick={(e) => e.stopPropagation()}>
            <div className="modal-header">
              <h3 className="modal-title">
                <Eye size={18} color="var(--color-secondary)" />
                Response Mission #{selectedResponse.responseId} Details
              </h3>
              <button className="modal-close-btn" onClick={() => setIsDetailsOpen(false)}>
                <X size={18} />
              </button>
            </div>
            <div className="modal-body">
              <div className="detail-grid">
                <div className="detail-item">
                  <span className="detail-label">Incident ID</span>
                  <span className="detail-value">#{selectedResponse.incidentId}</span>
                </div>
                <div className="detail-item">
                  <span className="detail-label">Resource ID</span>
                  <span className="detail-value">#{selectedResponse.resourceId}</span>
                </div>
                <div className="detail-item">
                  <span className="detail-label">Current Status</span>
                  <span
                    className={`badge ${getStatusBadgeClass(selectedResponse.responseStatus || selectedResponse.status)}`}
                    style={{ alignSelf: 'flex-start' }}
                  >
                    {selectedResponse.responseStatus || selectedResponse.status}
                  </span>
                </div>
                <div className="detail-item">
                  <span className="detail-label">Assigned By</span>
                  <span className="detail-value">{selectedResponse.assignedBy || 'System Dispatcher'}</span>
                </div>
                <div className="detail-item">
                  <span className="detail-label">Assigned At</span>
                  <span className="detail-value">{formatDate(selectedResponse.assignedAt || selectedResponse.createdAt)}</span>
                </div>
                <div className="detail-item">
                  <span className="detail-label">Dispatched At</span>
                  <span className="detail-value">{formatDate(selectedResponse.dispatchedAt)}</span>
                </div>
                <div className="detail-item">
                  <span className="detail-label">Started At</span>
                  <span className="detail-value">{formatDate(selectedResponse.startedAt)}</span>
                </div>
                <div className="detail-item">
                  <span className="detail-label">Completed At</span>
                  <span className="detail-value">{formatDate(selectedResponse.completedAt)}</span>
                </div>
              </div>

              {/* History */}
              <div style={{ marginTop: '16px' }}>
                <h4 style={{ fontSize: '14px', fontWeight: 700, marginBottom: '8px', display: 'flex', alignItems: 'center', gap: '6px' }}>
                  <History size={15} />
                  Mission Progression History
                </h4>
                {loadingHistory ? (
                  <span style={{ fontSize: '13px', color: 'var(--color-text-muted)' }}>Loading history...</span>
                ) : responseHistory.length === 0 ? (
                  <span style={{ fontSize: '13px', color: 'var(--color-text-muted)' }}>No status history records found.</span>
                ) : (
                  <div style={{ display: 'flex', flexDirection: 'column', gap: '8px' }}>
                    {responseHistory.map((h, idx) => (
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
                          {h.reason && <span style={{ color: 'var(--color-text-secondary)' }}> ({h.reason})</span>}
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
    </div>
  );
};

export default Responses;
