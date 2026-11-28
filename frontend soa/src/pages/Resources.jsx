import React, { useState, useEffect, useCallback } from 'react';
import {
  Truck,
  Plus,
  RefreshCw,
  Search,
  Eye,
  Edit2,
  Trash2,
  MapPin,
  X,
  CheckCircle,
  AlertCircle,
  Shield,
  Activity,
  History,
  RotateCcw,
} from 'lucide-react';
import resourceService from '../services/resourceService';
import Loading from '../components/Loading';
import ErrorMessage from '../components/ErrorMessage';
import { useAuth } from '../context/AuthContext';

export const Resources = () => {
  const { role } = useAuth();
  const userRole = (role || '').replace('ROLE_', '').toUpperCase();
  const canModify = userRole === 'ADMIN' || userRole === 'EMERGENCY_OFFICIAL';

  // State
  const [resources, setResources] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);
  const [successMessage, setSuccessMessage] = useState('');

  // Filtering & Search
  const [searchTerm, setSearchTerm] = useState('');
  const [typeFilter, setTypeFilter] = useState('ALL');
  const [availabilityFilter, setAvailabilityFilter] = useState('ALL');

  // Modals
  const [isCreateOpen, setIsCreateOpen] = useState(false);
  const [isEditOpen, setIsEditOpen] = useState(false);
  const [isAvailabilityOpen, setIsAvailabilityOpen] = useState(false);
  const [isDetailsOpen, setIsDetailsOpen] = useState(false);
  const [isDeleteOpen, setIsDeleteOpen] = useState(false);

  // Selected Resource
  const [selectedResource, setSelectedResource] = useState(null);
  const [resourceHistory, setResourceHistory] = useState([]);
  const [loadingHistory, setLoadingHistory] = useState(false);

  // Form State
  const [formData, setFormData] = useState({
    type: 'AMBULANCE',
    location: '',
    availability: 'AVAILABLE',
  });
  const [newAvailability, setNewAvailability] = useState('');
  const [formErrors, setFormErrors] = useState({});
  const [submitting, setSubmitting] = useState(false);

  // Load Resources
  const fetchResources = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      const data = await resourceService.getAllResources();
      setResources(Array.isArray(data) ? data : []);
    } catch (err) {
      setError(err.userMessage || 'Failed to load resources. Please check API Gateway.');
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    fetchResources();
  }, [fetchResources]);

  useEffect(() => {
    if (successMessage) {
      const timer = setTimeout(() => setSuccessMessage(''), 5000);
      return () => clearTimeout(timer);
    }
  }, [successMessage]);

  // Valid availability transitions per backend AvailabilityStatus enum
  const getValidNextAvailabilities = (current) => {
    switch (current) {
      case 'AVAILABLE':
        return ['DISPATCHED', 'MAINTENANCE', 'OFF_DUTY'];
      case 'DISPATCHED':
        return ['AVAILABLE'];
      case 'MAINTENANCE':
        return ['AVAILABLE', 'OFF_DUTY'];
      case 'OFF_DUTY':
        return ['AVAILABLE'];
      default:
        return ['AVAILABLE', 'DISPATCHED', 'MAINTENANCE', 'OFF_DUTY'];
    }
  };

  // Open Create Modal
  const openCreateModal = () => {
    setFormData({
      type: 'AMBULANCE',
      location: '',
      availability: 'AVAILABLE',
    });
    setFormErrors({});
    setIsCreateOpen(true);
  };

  // Open Edit Modal
  const openEditModal = (res) => {
    setSelectedResource(res);
    setFormData({
      type: res.type || 'AMBULANCE',
      location: res.location || '',
      availability: res.availability || 'AVAILABLE',
    });
    setFormErrors({});
    setIsEditOpen(true);
  };

  // Open Availability Modal
  const openAvailabilityModal = (res) => {
    setSelectedResource(res);
    const valid = getValidNextAvailabilities(res.availability);
    setNewAvailability(valid.length > 0 ? valid[0] : 'AVAILABLE');
    setIsAvailabilityOpen(true);
  };

  // Open Details Modal
  const openDetailsModal = async (res) => {
    setSelectedResource(res);
    setIsDetailsOpen(true);
    setLoadingHistory(true);
    setResourceHistory([]);
    try {
      const history = await resourceService.getResourceHistory(res.resourceId);
      setResourceHistory(history);
    } catch {
      // History optional
    } finally {
      setLoadingHistory(false);
    }
  };

  // Open Delete Modal
  const openDeleteModal = (res) => {
    setSelectedResource(res);
    setIsDeleteOpen(true);
  };

  // Form Validation
  const validateForm = () => {
    const errs = {};
    if (!formData.location.trim()) {
      errs.location = 'Station or base location is required';
    }
    if (!formData.type) {
      errs.type = 'Resource type is required';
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
      await resourceService.createResource({
        type: formData.type,
        location: formData.location.trim(),
        availability: formData.availability,
      });
      setSuccessMessage('New resource unit registered successfully.');
      setIsCreateOpen(false);
      await fetchResources();
    } catch (err) {
      setFormErrors({ submit: err.userMessage || 'Failed to register resource.' });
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
      await resourceService.updateResource(selectedResource.resourceId, {
        type: formData.type,
        location: formData.location.trim(),
        availability: formData.availability,
      });
      setSuccessMessage(`Resource #${selectedResource.resourceId} updated successfully.`);
      setIsEditOpen(false);
      await fetchResources();
    } catch (err) {
      setFormErrors({ submit: err.userMessage || 'Failed to update resource.' });
    } finally {
      setSubmitting(false);
    }
  };

  // Handle Availability Submit
  const handleAvailabilitySubmit = async (e) => {
    e.preventDefault();
    if (!newAvailability) return;

    setSubmitting(true);
    try {
      await resourceService.updateAvailability(selectedResource.resourceId, newAvailability);
      setSuccessMessage(
        `Resource #${selectedResource.resourceId} availability updated to ${newAvailability}.`
      );
      setIsAvailabilityOpen(false);
      await fetchResources();
    } catch (err) {
      alert(err.userMessage || 'Failed to update availability.');
    } finally {
      setSubmitting(false);
    }
  };

  // Handle Delete Submit
  const handleDeleteSubmit = async () => {
    setSubmitting(true);
    try {
      await resourceService.deleteResource(selectedResource.resourceId);
      setSuccessMessage(`Resource #${selectedResource.resourceId} decommissioned.`);
      setIsDeleteOpen(false);
      await fetchResources();
    } catch (err) {
      alert(err.userMessage || 'Failed to delete resource.');
    } finally {
      setSubmitting(false);
    }
  };

  // Filtered List
  const filteredResources = resources.filter((res) => {
    const matchesSearch =
      String(res.resourceId || '').includes(searchTerm) ||
      (res.location || '').toLowerCase().includes(searchTerm.toLowerCase()) ||
      (res.type || '').toLowerCase().includes(searchTerm.toLowerCase());

    const matchesType =
      typeFilter === 'ALL' || (res.type || '').toUpperCase() === typeFilter;

    const matchesAvailability =
      availabilityFilter === 'ALL' ||
      (res.availability || '').toUpperCase() === availabilityFilter;

    return matchesSearch && matchesType && matchesAvailability;
  });

  // Badge helpers
  const getAvailabilityBadgeClass = (status) => {
    switch ((status || '').toUpperCase()) {
      case 'AVAILABLE':
        return 'badge-available';
      case 'DISPATCHED':
        return 'badge-dispatched';
      case 'MAINTENANCE':
        return 'badge-maintenance';
      case 'OFF_DUTY':
        return 'badge-off-duty';
      default:
        return 'badge-available';
    }
  };

  const formatType = (typeStr) => {
    if (!typeStr) return 'UNKNOWN';
    return typeStr.replace(/_/g, ' ');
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
          <h2 className="dashboard-title">Resource Inventory</h2>
          <p className="dashboard-subtitle">
            Manage ambulances, fire trucks, rescue teams, police units, and equipment readiness
          </p>
        </div>
        <div className="dashboard-actions">
          <button
            className="btn btn-secondary"
            onClick={fetchResources}
            disabled={loading}
            title="Refresh resources"
          >
            <RefreshCw
              size={15}
              style={{ animation: loading ? 'spin 1s linear infinite' : 'none' }}
            />
            <span>Refresh</span>
          </button>
          {canModify && (
            <button className="btn btn-primary" onClick={openCreateModal}>
              <Plus size={16} />
              <span>Register Resource</span>
            </button>
          )}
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

      {/* Filters and Search Bar */}
      <div className="filter-bar">
        <div className="search-box">
          <Search size={15} className="search-icon" />
          <input
            type="text"
            className="search-input"
            placeholder="Search by Resource ID, type, or station location..."
            value={searchTerm}
            onChange={(e) => setSearchTerm(e.target.value)}
          />
        </div>

        <select
          className="filter-select"
          value={typeFilter}
          onChange={(e) => setTypeFilter(e.target.value)}
        >
          <option value="ALL">All Resource Types</option>
          <option value="AMBULANCE">Ambulance</option>
          <option value="FIRE_TRUCK">Fire Truck</option>
          <option value="RESCUE_TEAM">Rescue Team</option>
          <option value="POLICE">Police</option>
          <option value="MEDICAL_SUPPLIES">Medical Supplies</option>
        </select>

        <select
          className="filter-select"
          value={availabilityFilter}
          onChange={(e) => setAvailabilityFilter(e.target.value)}
        >
          <option value="ALL">All Availability</option>
          <option value="AVAILABLE">Available</option>
          <option value="DISPATCHED">Dispatched</option>
          <option value="MAINTENANCE">Maintenance</option>
          <option value="OFF_DUTY">Off Duty</option>
        </select>
      </div>

      {/* Main Table */}
      <div className="dashboard-section">
        {loading && !resources.length ? (
          <Loading message="Loading resource fleet records..." />
        ) : error ? (
          <ErrorMessage
            title="Unable to Load Resources"
            message={error}
            onRetry={fetchResources}
          />
        ) : filteredResources.length === 0 ? (
          <div className="empty-state">
            <Truck size={40} color="var(--color-text-muted)" />
            <p style={{ fontWeight: 600, color: 'var(--color-text)' }}>
              No resources found matching filter criteria
            </p>
            <p style={{ fontSize: '13px' }}>
              Check availability filters or register a new emergency rescue vehicle/unit.
            </p>
          </div>
        ) : (
          <div className="table-responsive">
            <table className="data-table">
              <thead>
                <tr>
                  <th>Resource ID</th>
                  <th>Type</th>
                  <th>Current Base / Station</th>
                  <th>Availability</th>
                  <th>Last Dispatched</th>
                  <th>Registered</th>
                  <th>Actions</th>
                </tr>
              </thead>
              <tbody>
                {filteredResources.map((res) => (
                  <tr key={res.resourceId}>
                    <td className="incident-id-cell">#{res.resourceId}</td>
                    <td style={{ fontWeight: 600 }}>{formatType(res.type)}</td>
                    <td>
                      <span style={{ display: 'inline-flex', alignItems: 'center', gap: '4px' }}>
                        <MapPin size={13} color="var(--color-text-muted)" />
                        {res.location || 'Depot'}
                      </span>
                    </td>
                    <td>
                      <span className={`badge ${getAvailabilityBadgeClass(res.availability)}`}>
                        {res.availability || 'AVAILABLE'}
                      </span>
                    </td>
                    <td style={{ fontSize: '13px', color: 'var(--color-text-secondary)' }}>
                      {formatDate(res.lastDispatchedAt)}
                    </td>
                    <td style={{ fontSize: '13px', color: 'var(--color-text-secondary)' }}>
                      {formatDate(res.createdAt)}
                    </td>
                    <td>
                      <div className="table-actions">
                        <button
                          className="btn-icon"
                          title="View Resource Details"
                          onClick={() => openDetailsModal(res)}
                        >
                          <Eye size={14} />
                        </button>
                        {canModify && (
                          <>
                            <button
                              className="btn-icon"
                              title="Update Availability Status"
                              onClick={() => openAvailabilityModal(res)}
                            >
                              <RotateCcw size={14} />
                            </button>
                            <button
                              className="btn-icon"
                              title="Edit Metadata"
                              onClick={() => openEditModal(res)}
                            >
                              <Edit2 size={14} />
                            </button>
                            {userRole === 'ADMIN' && (
                              <button
                                className="btn-icon danger"
                                title="Decommission Resource"
                                onClick={() => openDeleteModal(res)}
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
                <Truck size={18} color="var(--color-secondary)" />
                Register New Emergency Resource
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
                  <label className="form-label">Resource Type *</label>
                  <select
                    className="form-input"
                    value={formData.type}
                    onChange={(e) => setFormData({ ...formData, type: e.target.value })}
                    style={{ paddingLeft: '14px' }}
                  >
                    <option value="AMBULANCE">AMBULANCE (Medical Transport)</option>
                    <option value="FIRE_TRUCK">FIRE TRUCK (Fire Suppression)</option>
                    <option value="RESCUE_TEAM">RESCUE TEAM (Search & Rescue)</option>
                    <option value="POLICE">POLICE (Security & Traffic)</option>
                    <option value="MEDICAL_SUPPLIES">MEDICAL SUPPLIES (Equipment)</option>
                  </select>
                </div>

                <div className="form-group">
                  <label className="form-label">Base Location / Station *</label>
                  <input
                    type="text"
                    className={`form-input ${formErrors.location ? 'error' : ''}`}
                    placeholder="e.g. Station 5, Central Hospital, Depot West"
                    value={formData.location}
                    onChange={(e) => setFormData({ ...formData, location: e.target.value })}
                  />
                  {formErrors.location && (
                    <span className="form-error-text">{formErrors.location}</span>
                  )}
                </div>

                <div className="form-group">
                  <label className="form-label">Initial Availability Status</label>
                  <select
                    className="form-input"
                    value={formData.availability}
                    onChange={(e) => setFormData({ ...formData, availability: e.target.value })}
                    style={{ paddingLeft: '14px' }}
                  >
                    <option value="AVAILABLE">AVAILABLE (Ready for Dispatch)</option>
                    <option value="MAINTENANCE">MAINTENANCE (Servicing)</option>
                    <option value="OFF_DUTY">OFF DUTY (Standby / Shift End)</option>
                  </select>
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
                  {submitting ? 'Registering...' : 'Register Unit'}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}

      {/* EDIT MODAL */}
      {isEditOpen && selectedResource && (
        <div className="modal-backdrop" onClick={() => setIsEditOpen(false)}>
          <div className="modal-dialog" onClick={(e) => e.stopPropagation()}>
            <div className="modal-header">
              <h3 className="modal-title">
                <Edit2 size={18} color="var(--color-secondary)" />
                Edit Resource #{selectedResource.resourceId}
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
                  <label className="form-label">Resource Type</label>
                  <select
                    className="form-input"
                    value={formData.type}
                    onChange={(e) => setFormData({ ...formData, type: e.target.value })}
                    style={{ paddingLeft: '14px' }}
                  >
                    <option value="AMBULANCE">AMBULANCE</option>
                    <option value="FIRE_TRUCK">FIRE TRUCK</option>
                    <option value="RESCUE_TEAM">RESCUE TEAM</option>
                    <option value="POLICE">POLICE</option>
                    <option value="MEDICAL_SUPPLIES">MEDICAL SUPPLIES</option>
                  </select>
                </div>

                <div className="form-group">
                  <label className="form-label">Base Location *</label>
                  <input
                    type="text"
                    className="form-input"
                    value={formData.location}
                    onChange={(e) => setFormData({ ...formData, location: e.target.value })}
                  />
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

      {/* AVAILABILITY UPDATE MODAL */}
      {isAvailabilityOpen && selectedResource && (
        <div className="modal-backdrop" onClick={() => setIsAvailabilityOpen(false)}>
          <div className="modal-dialog" onClick={(e) => e.stopPropagation()}>
            <div className="modal-header">
              <h3 className="modal-title">
                <RotateCcw size={18} color="var(--color-secondary)" />
                Update Availability for #{selectedResource.resourceId} ({formatType(selectedResource.type)})
              </h3>
              <button className="modal-close-btn" onClick={() => setIsAvailabilityOpen(false)}>
                <X size={18} />
              </button>
            </div>
            <form onSubmit={handleAvailabilitySubmit}>
              <div className="modal-body">
                <p style={{ fontSize: '14px', color: 'var(--color-text-secondary)' }}>
                  Current Status:{' '}
                  <span className={`badge ${getAvailabilityBadgeClass(selectedResource.availability)}`}>
                    {selectedResource.availability}
                  </span>
                </p>

                <div className="form-group">
                  <label className="form-label">Permitted Next Availability Status *</label>
                  <select
                    className="form-input"
                    value={newAvailability}
                    onChange={(e) => setNewAvailability(e.target.value)}
                    style={{ paddingLeft: '14px' }}
                  >
                    {getValidNextAvailabilities(selectedResource.availability).map((st) => (
                      <option key={st} value={st}>
                        {st}
                      </option>
                    ))}
                  </select>
                </div>
              </div>

              <div className="modal-footer">
                <button
                  type="button"
                  className="btn btn-secondary"
                  onClick={() => setIsAvailabilityOpen(false)}
                  disabled={submitting}
                >
                  Cancel
                </button>
                <button type="submit" className="btn btn-primary" disabled={submitting}>
                  {submitting ? 'Updating...' : 'Set Availability'}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}

      {/* DETAILS & HISTORY MODAL */}
      {isDetailsOpen && selectedResource && (
        <div className="modal-backdrop" onClick={() => setIsDetailsOpen(false)}>
          <div className="modal-dialog modal-lg" onClick={(e) => e.stopPropagation()}>
            <div className="modal-header">
              <h3 className="modal-title">
                <Eye size={18} color="var(--color-secondary)" />
                Resource #{selectedResource.resourceId} Details
              </h3>
              <button className="modal-close-btn" onClick={() => setIsDetailsOpen(false)}>
                <X size={18} />
              </button>
            </div>
            <div className="modal-body">
              <div className="detail-grid">
                <div className="detail-item">
                  <span className="detail-label">Type</span>
                  <span className="detail-value">{formatType(selectedResource.type)}</span>
                </div>
                <div className="detail-item">
                  <span className="detail-label">Base Location</span>
                  <span className="detail-value">{selectedResource.location}</span>
                </div>
                <div className="detail-item">
                  <span className="detail-label">Availability</span>
                  <span
                    className={`badge ${getAvailabilityBadgeClass(selectedResource.availability)}`}
                    style={{ alignSelf: 'flex-start' }}
                  >
                    {selectedResource.availability}
                  </span>
                </div>
                <div className="detail-item">
                  <span className="detail-label">Registered Date</span>
                  <span className="detail-value">{formatDate(selectedResource.createdAt)}</span>
                </div>
                <div className="detail-item">
                  <span className="detail-label">Last Dispatched</span>
                  <span className="detail-value">{formatDate(selectedResource.lastDispatchedAt)}</span>
                </div>
                <div className="detail-item">
                  <span className="detail-label">Last Available</span>
                  <span className="detail-value">{formatDate(selectedResource.lastAvailableAt)}</span>
                </div>
              </div>

              {/* History */}
              <div style={{ marginTop: '16px' }}>
                <h4 style={{ fontSize: '14px', fontWeight: 700, marginBottom: '8px', display: 'flex', alignItems: 'center', gap: '6px' }}>
                  <History size={15} />
                  Availability Lifecycle Trail
                </h4>
                {loadingHistory ? (
                  <span style={{ fontSize: '13px', color: 'var(--color-text-muted)' }}>Loading history trail...</span>
                ) : resourceHistory.length === 0 ? (
                  <span style={{ fontSize: '13px', color: 'var(--color-text-muted)' }}>No availability transitions recorded yet.</span>
                ) : (
                  <div style={{ display: 'flex', flexDirection: 'column', gap: '8px' }}>
                    {resourceHistory.map((h, idx) => (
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
                          <strong>{h.previousAvailability || 'INIT'}</strong> → <strong>{h.newAvailability}</strong>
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
      {isDeleteOpen && selectedResource && (
        <div className="modal-backdrop" onClick={() => setIsDeleteOpen(false)}>
          <div className="modal-dialog" onClick={(e) => e.stopPropagation()}>
            <div className="modal-header">
              <h3 className="modal-title" style={{ color: 'var(--color-critical)' }}>
                <Trash2 size={18} />
                Confirm Decommission
              </h3>
              <button className="modal-close-btn" onClick={() => setIsDeleteOpen(false)}>
                <X size={18} />
              </button>
            </div>
            <div className="modal-body">
              <p style={{ fontSize: '14px', lineHeight: 1.5 }}>
                Are you sure you want to permanently decommission <strong>Resource #{selectedResource.resourceId}</strong> ({formatType(selectedResource.type)} at {selectedResource.location})?
              </p>
              <div className="alert alert-danger" style={{ marginTop: '8px' }}>
                <AlertCircle size={16} />
                <span>The unit will no longer be available for incident assignment or automated dispatch.</span>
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
                {submitting ? 'Decommissioning...' : 'Confirm Decommission'}
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
};

export default Resources;
