import React, { useState, useEffect, useCallback } from 'react';
import {
  Users as UsersIcon,
  UserPlus,
  RefreshCw,
  Search,
  Shield,
  Key,
  CheckCircle,
  XCircle,
  X,
  AlertCircle,
  ShieldAlert,
  Edit2,
  Trash2,
  Lock,
} from 'lucide-react';
import authService from '../services/authService';
import Loading from '../components/Loading';
import ErrorMessage from '../components/ErrorMessage';
import { useAuth } from '../context/AuthContext';

export const Users = () => {
  const { user, role } = useAuth();
  const userRole = (role || '').replace('ROLE_', '').toUpperCase();
  const isAdmin = userRole === 'ADMIN';

  // State
  const [users, setUsers] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);
  const [successMessage, setSuccessMessage] = useState('');

  // Filtering & Search
  const [searchTerm, setSearchTerm] = useState('');
  const [roleFilter, setRoleFilter] = useState('ALL');
  const [statusFilter, setStatusFilter] = useState('ALL');

  // Modals
  const [isRegisterOpen, setIsRegisterOpen] = useState(false);
  const [isRoleModalOpen, setIsRoleModalOpen] = useState(false);
  const [selectedUser, setSelectedUser] = useState(null);

  // Registration Form State
  const [regForm, setRegForm] = useState({
    username: '',
    password: '',
    role: 'FIELD_RESPONDER',
  });
  const [newRole, setNewRole] = useState('FIELD_RESPONDER');
  const [formErrors, setFormErrors] = useState({});
  const [submitting, setSubmitting] = useState(false);

  // Fetch Users
  const fetchUsers = useCallback(async () => {
    if (!isAdmin) return;
    setLoading(true);
    setError(null);
    try {
      const data = await authService.getUsers();
      setUsers(Array.isArray(data) ? data : []);
    } catch (err) {
      if (err.response?.status === 403) {
        setError('Access denied: Administrator permissions required to manage system users.');
      } else {
        setError(err.userMessage || 'Failed to retrieve registered users.');
      }
    } finally {
      setLoading(false);
    }
  }, [isAdmin]);

  useEffect(() => {
    fetchUsers();
  }, [fetchUsers]);

  useEffect(() => {
    if (successMessage) {
      const timer = setTimeout(() => setSuccessMessage(''), 5000);
      return () => clearTimeout(timer);
    }
  }, [successMessage]);

  // Open Register Modal
  const openRegisterModal = () => {
    setRegForm({
      username: '',
      password: '',
      role: 'FIELD_RESPONDER',
    });
    setFormErrors({});
    setIsRegisterOpen(true);
  };

  // Open Role Modal
  const openRoleModal = (u) => {
    setSelectedUser(u);
    setNewRole(u.role || 'FIELD_RESPONDER');
    setIsRoleModalOpen(true);
  };

  // Toggle user status (Active / Disabled)
  const handleToggleStatus = async (targetUser) => {
    const updatedStatus = !targetUser.active;
    try {
      await authService.updateUserStatus(targetUser.id, updatedStatus);
      setSuccessMessage(
        `User ${targetUser.username} account has been ${updatedStatus ? 'activated' : 'deactivated'}.`
      );
      await fetchUsers();
    } catch (err) {
      alert(err.userMessage || 'Failed to update user status.');
    }
  };

  // Permanently delete user (Admin only)
  const handleDeleteUser = async (targetUser) => {
    if (!isAdmin || submitting) return;

    if (
      (targetUser.role || '').replace('ROLE_', '').toUpperCase() === 'ADMIN' ||
      targetUser.username === user?.username
    ) {
      alert('Administrator accounts are protected.');
      return;
    }

    const confirmed = window.confirm(
      `Permanently delete account "${targetUser.username}"?\n\nThis action cannot be undone.`
    );

    if (!confirmed) return;

    setSubmitting(true);
    setSuccessMessage('');

    try {
      await authService.deleteUser(targetUser.id);
      setSuccessMessage(
        `User "${targetUser.username}" deleted successfully.`
      );
      await fetchUsers();
    } catch (err) {
      alert(
        err.response?.data?.message ||
        err.userMessage ||
        'Failed to delete user account.'
      );
    } finally {
      setSubmitting(false);
    }
  };

  // Submit Registration
  const handleRegisterSubmit = async (e) => {
    e.preventDefault();
    const errs = {};
    if (!regForm.username.trim()) errs.username = 'Username is required';
    if (!regForm.password) errs.password = 'Password is required';
    if (regForm.password && regForm.password.length < 4) {
      errs.password = 'Password must be at least 4 characters';
    }
    if (Object.keys(errs).length > 0) {
      setFormErrors(errs);
      return;
    }

    setSubmitting(true);
    try {
      await authService.register({
        username: regForm.username.trim(),
        password: regForm.password,
        role: regForm.role,
      });
      setSuccessMessage(`User "${regForm.username}" registered with role ${regForm.role}.`);
      setIsRegisterOpen(false);
      await fetchUsers();
    } catch (err) {
      setFormErrors({ submit: err.userMessage || 'Registration failed.' });
    } finally {
      setSubmitting(false);
    }
  };

  // Submit Role Change
  const handleRoleSubmit = async (e) => {
    e.preventDefault();
    setSubmitting(true);
    try {
      await authService.updateUserRole(selectedUser.id, newRole);
      setSuccessMessage(`User "${selectedUser.username}" role updated to ${newRole}.`);
      setIsRoleModalOpen(false);
      await fetchUsers();
    } catch (err) {
      alert(err.userMessage || 'Failed to update role.');
    } finally {
      setSubmitting(false);
    }
  };

  if (!isAdmin) {
    return (
      <div className="placeholder-page" style={{ margin: '40px auto', maxWidth: '600px' }}>
        <div className="placeholder-icon" style={{ backgroundColor: '#fee2e2', color: '#ef4444' }}>
          <ShieldAlert size={32} />
        </div>
        <h2 className="placeholder-title">Administrator Access Required</h2>
        <p className="placeholder-desc">
          User administration is restricted to system administrators. Your current role is <strong>{userRole || 'UNKNOWN'}</strong>.
        </p>
      </div>
    );
  }

  // Filtered Users
  const filteredUsers = users.filter((u) => {
    const username = (u.username || '').toLowerCase();
    const id = String(u.id || '');
    const term = searchTerm.toLowerCase();

    const matchesSearch = username.includes(term) || id.includes(term);

    const matchesRole = roleFilter === 'ALL' || (u.role || '').toUpperCase() === roleFilter;

    const matchesStatus =
      statusFilter === 'ALL'
        ? true
        : statusFilter === 'ACTIVE'
        ? u.active === true
        : u.active === false;

    return matchesSearch && matchesRole && matchesStatus;
  });

  const getRoleBadge = (r) => {
    const normalized = (r || '').replace('ROLE_', '').toUpperCase();
    if (normalized === 'ADMIN') return 'role-badge admin';
    if (normalized === 'EMERGENCY_OFFICIAL') return 'role-badge emergency-official';
    if (normalized === 'FIELD_RESPONDER') return 'role-badge field-responder';
    return 'role-badge';
  };

  const formatDate = (dateStr) => {
    if (!dateStr) return 'N/A';
    try {
      const d = new Date(dateStr);
      return isNaN(d.getTime()) ? dateStr : d.toLocaleDateString();
    } catch {
      return dateStr;
    }
  };

  return (
    <div className="dashboard-page">
      {/* Header */}
      <div className="dashboard-header">
        <div className="dashboard-heading">
          <h2 className="dashboard-title">User Account Administration</h2>
          <p className="dashboard-subtitle">
            Manage authorized personnel, role credentials, and access credentials across response units
          </p>
        </div>
        <div className="dashboard-actions">
          <button
            className="btn btn-secondary"
            onClick={fetchUsers}
            disabled={loading}
            title="Refresh user accounts"
          >
            <RefreshCw
              size={15}
              style={{ animation: loading ? 'spin 1s linear infinite' : 'none' }}
            />
            <span>Refresh</span>
          </button>
          <button className="btn btn-primary" onClick={openRegisterModal}>
            <UserPlus size={15} />
            <span>Add Personnel</span>
          </button>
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
            placeholder="Search users by username or User ID..."
            value={searchTerm}
            onChange={(e) => setSearchTerm(e.target.value)}
          />
        </div>

        <select
          className="filter-select"
          value={roleFilter}
          onChange={(e) => setRoleFilter(e.target.value)}
        >
          <option value="ALL">All Roles</option>
          <option value="ADMIN">ADMIN</option>
          <option value="EMERGENCY_OFFICIAL">EMERGENCY_OFFICIAL</option>
          <option value="FIELD_RESPONDER">FIELD_RESPONDER</option>
        </select>

        <select
          className="filter-select"
          value={statusFilter}
          onChange={(e) => setStatusFilter(e.target.value)}
        >
          <option value="ALL">All Account Statuses</option>
          <option value="ACTIVE">Active Accounts</option>
          <option value="DISABLED">Deactivated Accounts</option>
        </select>
      </div>

      {/* Main Table */}
      <div className="dashboard-section">
        {loading && !users.length ? (
          <Loading message="Fetching user directory..." />
        ) : error ? (
          <ErrorMessage
            title="Unable to Access User Accounts"
            message={error}
            onRetry={fetchUsers}
          />
        ) : filteredUsers.length === 0 ? (
          <div className="empty-state">
            <UsersIcon size={40} color="var(--color-text-muted)" />
            <p style={{ fontWeight: 600, color: 'var(--color-text)' }}>
              No user accounts found matching query
            </p>
            <p style={{ fontSize: '13px' }}>
              Create a new user account to provision personnel access.
            </p>
          </div>
        ) : (
          <div className="table-responsive">
            <table className="data-table">
              <thead>
                <tr>
                  <th>User ID</th>
                  <th>Username</th>
                  <th>Assigned Role</th>
                  <th>Account Status</th>
                  <th>Enrolled Date</th>
                  <th>Actions</th>
                </tr>
              </thead>
              <tbody>
                {filteredUsers.map((u) => (
                  <tr key={u.id}>
                    <td className="incident-id-cell">#{u.id}</td>
                    <td>
                      <span style={{ fontWeight: 600, color: 'var(--color-primary)' }}>
                        {u.username}
                      </span>
                    </td>
                    <td>
                      <span className={getRoleBadge(u.role)}>
                        {u.role?.replace(/_/g, ' ')}
                      </span>
                    </td>
                    <td>
                      {u.active !== false ? (
                        <span
                          style={{
                            display: 'inline-flex',
                            alignItems: 'center',
                            gap: '4px',
                            color: '#059669',
                            fontWeight: 600,
                            fontSize: '13px',
                          }}
                        >
                          <CheckCircle size={14} /> Active
                        </span>
                      ) : (
                        <span
                          style={{
                            display: 'inline-flex',
                            alignItems: 'center',
                            gap: '4px',
                            color: '#dc2626',
                            fontWeight: 600,
                            fontSize: '13px',
                          }}
                        >
                          <XCircle size={14} /> Disabled
                        </span>
                      )}
                    </td>
                    <td style={{ fontSize: '13px', color: 'var(--color-text-secondary)' }}>
                      {formatDate(u.createdAt)}
                    </td>
                    <td>
                      <div className="table-actions">
                        <button
                          className="btn-icon"
                          title="Change Role"
                          onClick={() => openRoleModal(u)}
                        >
                          <Key size={14} />
                        </button>
                        <button
                          className={`btn-icon ${u.active !== false ? 'danger' : ''}`}
                          title={u.active !== false ? 'Deactivate User' : 'Activate User'}
                          onClick={() => handleToggleStatus(u)}
                        >
                          {u.active !== false ? <XCircle size={14} /> : <CheckCircle size={14} />}
                        </button>
                        {(u.role || '').replace('ROLE_', '').toUpperCase() !== 'ADMIN' &&
                          u.username !== user?.username && (
                          <button
                            type="button"
                            className="btn-icon danger"
                            title="Permanently Delete User"
                            aria-label={`Delete ${u.username}`}
                            disabled={submitting || loading}
                            onClick={() => handleDeleteUser(u)}
                          >
                            <Trash2 size={14} />
                          </button>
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

      {/* REGISTER PERSONNEL MODAL */}
      {isRegisterOpen && (
        <div className="modal-backdrop" onClick={() => setIsRegisterOpen(false)}>
          <div className="modal-dialog" onClick={(e) => e.stopPropagation()}>
            <div className="modal-header">
              <h3 className="modal-title">
                <UserPlus size={18} color="var(--color-secondary)" />
                Register New Emergency Personnel
              </h3>
              <button className="modal-close-btn" onClick={() => setIsRegisterOpen(false)}>
                <X size={18} />
              </button>
            </div>
            <form onSubmit={handleRegisterSubmit}>
              <div className="modal-body">
                {formErrors.submit && (
                  <div className="alert alert-danger">
                    <AlertCircle size={16} />
                    <span>{formErrors.submit}</span>
                  </div>
                )}

                <div className="form-group">
                  <label className="form-label">Username *</label>
                  <input
                    type="text"
                    className={`form-input ${formErrors.username ? 'error' : ''}`}
                    placeholder="e.g. officer_smith, responder_chen"
                    value={regForm.username}
                    onChange={(e) => setRegForm({ ...regForm, username: e.target.value })}
                  />
                  {formErrors.username && (
                    <span className="form-error-text">{formErrors.username}</span>
                  )}
                </div>

                <div className="form-group">
                  <label className="form-label">Temporary Password *</label>
                  <input
                    type="password"
                    className={`form-input ${formErrors.password ? 'error' : ''}`}
                    placeholder="Enter secure initial password"
                    value={regForm.password}
                    onChange={(e) => setRegForm({ ...regForm, password: e.target.value })}
                  />
                  {formErrors.password && (
                    <span className="form-error-text">{formErrors.password}</span>
                  )}
                </div>

                <div className="form-group">
                  <label className="form-label">Assigned Authorization Role *</label>
                  <select
                    className="form-input"
                    value={regForm.role}
                    onChange={(e) => setRegForm({ ...regForm, role: e.target.value })}
                    style={{ paddingLeft: '14px' }}
                  >
                    <option value="FIELD_RESPONDER">FIELD_RESPONDER (Operations & Dispatches)</option>
                    <option value="EMERGENCY_OFFICIAL">EMERGENCY_OFFICIAL (Incident & Resource Coordinator)</option>
                    <option value="ADMIN">ADMIN (Full Administrative Control)</option>
                  </select>
                </div>
              </div>

              <div className="modal-footer">
                <button
                  type="button"
                  className="btn btn-secondary"
                  onClick={() => setIsRegisterOpen(false)}
                  disabled={submitting}
                >
                  Cancel
                </button>
                <button type="submit" className="btn btn-primary" disabled={submitting}>
                  {submitting ? 'Registering...' : 'Provision User'}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}

      {/* ROLE CHANGE MODAL */}
      {isRoleModalOpen && selectedUser && (
        <div className="modal-backdrop" onClick={() => setIsRoleModalOpen(false)}>
          <div className="modal-dialog" onClick={(e) => e.stopPropagation()}>
            <div className="modal-header">
              <h3 className="modal-title">
                <Key size={18} color="var(--color-secondary)" />
                Update Role for {selectedUser.username}
              </h3>
              <button className="modal-close-btn" onClick={() => setIsRoleModalOpen(false)}>
                <X size={18} />
              </button>
            </div>
            <form onSubmit={handleRoleSubmit}>
              <div className="modal-body">
                <p style={{ fontSize: '14px', color: 'var(--color-text-secondary)' }}>
                  Current Role: <strong>{selectedUser.role}</strong>
                </p>

                <div className="form-group">
                  <label className="form-label">Select New Role *</label>
                  <select
                    className="form-input"
                    value={newRole}
                    onChange={(e) => setNewRole(e.target.value)}
                    style={{ paddingLeft: '14px' }}
                  >
                    <option value="FIELD_RESPONDER">FIELD_RESPONDER</option>
                    <option value="EMERGENCY_OFFICIAL">EMERGENCY_OFFICIAL</option>
                    <option value="ADMIN">ADMIN</option>
                  </select>
                </div>
              </div>

              <div className="modal-footer">
                <button
                  type="button"
                  className="btn btn-secondary"
                  onClick={() => setIsRoleModalOpen(false)}
                  disabled={submitting}
                >
                  Cancel
                </button>
                <button type="submit" className="btn btn-primary" disabled={submitting}>
                  {submitting ? 'Updating...' : 'Save New Role'}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  );
};

export default Users;
