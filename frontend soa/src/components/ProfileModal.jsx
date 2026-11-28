import React, { useState, useEffect } from 'react';
import {
  User,
  Shield,
  KeyRound,
  Bell,
  Lock,
  CheckCircle,
  AlertCircle,
  Eye,
  EyeOff,
  RefreshCw,
  X,
  Info,
  LogOut,
  Mail,
  Phone,
  Building,
  Check,
  Save,
  RotateCcw
} from 'lucide-react';
import { useAuth } from '../context/AuthContext';
import authService from '../services/authService';

export const ProfileModal = ({ isOpen, onClose, initialTab = 'profile' }) => {
  const { user, role, logout } = useAuth();
  const [activeTab, setActiveTab] = useState(initialTab);

  // Sync activeTab when initialTab changes or modal opens
  useEffect(() => {
    if (isOpen) {
      setActiveTab(initialTab);
    }
  }, [isOpen, initialTab]);

  // Profile data state
  const [profileData, setProfileData] = useState(user || {});
  const [loadingProfile, setLoadingProfile] = useState(false);
  const [profileFetchError, setProfileFetchError] = useState('');

  // Edit Profile form state
  const [fullName, setFullName] = useState('');
  const [email, setEmail] = useState('');
  const [phoneNumber, setPhoneNumber] = useState('');
  const [department, setDepartment] = useState('');
  const [editProfileLoading, setEditProfileLoading] = useState(false);
  const [editProfileSuccess, setEditProfileSuccess] = useState('');
  const [editProfileError, setEditProfileError] = useState('');

  // Change password form state
  const [currentPassword, setCurrentPassword] = useState('');
  const [newPassword, setNewPassword] = useState('');
  const [confirmPassword, setConfirmPassword] = useState('');
  const [showCurrentPassword, setShowCurrentPassword] = useState(false);
  const [showNewPassword, setShowNewPassword] = useState(false);
  const [showConfirmPassword, setShowConfirmPassword] = useState(false);
  const [passwordLoading, setPasswordLoading] = useState(false);
  const [passwordSuccess, setPasswordSuccess] = useState('');
  const [passwordError, setPasswordError] = useState('');

  // Security action state
  const [logoutAllLoading, setLogoutAllLoading] = useState(false);
  const [securitySuccess, setSecuritySuccess] = useState('');
  const [securityError, setSecurityError] = useState('');

  // Sync edit form inputs whenever profileData changes
  const populateEditForm = (data) => {
    setFullName(data?.fullName || '');
    setEmail(data?.email || '');
    setPhoneNumber(data?.phoneNumber || '');
    setDepartment(data?.department || '');
  };

  // Fetch / refresh user profile from backend
  const fetchLatestProfile = async () => {
    setLoadingProfile(true);
    setProfileFetchError('');
    try {
      const data = await authService.getCurrentUser();
      setProfileData(data);
      authService.setUser(data);
      populateEditForm(data);
    } catch (err) {
      console.error('Failed to fetch user profile:', err);
      setProfileFetchError(err.response?.data?.message || 'Could not refresh profile data from server');
    } finally {
      setLoadingProfile(false);
    }
  };

  useEffect(() => {
    if (isOpen) {
      fetchLatestProfile();
      // Reset forms & alerts
      setPasswordSuccess('');
      setPasswordError('');
      setCurrentPassword('');
      setNewPassword('');
      setConfirmPassword('');
      setEditProfileSuccess('');
      setEditProfileError('');
      setSecuritySuccess('');
      setSecurityError('');
    }
  }, [isOpen]);

  if (!isOpen) return null;

  const formatRole = (r) => {
    if (!r) return 'USER';
    return r.replace('ROLE_', '').replace(/_/g, ' ');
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

  // Edit Profile submission handler
  const handleEditProfileSubmit = async (e) => {
    e.preventDefault();
    setEditProfileError('');
    setEditProfileSuccess('');

    // Email validation if entered
    if (email.trim() && !/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email.trim())) {
      setEditProfileError('Please enter a valid email address.');
      return;
    }

    setEditProfileLoading(true);
    try {
      const updatedUser = await authService.updateProfile({
        fullName: fullName.trim(),
        email: email.trim(),
        phoneNumber: phoneNumber.trim(),
        department: department.trim(),
      });
      setProfileData(updatedUser);
      authService.setUser(updatedUser);
      setEditProfileSuccess('Profile changes saved successfully!');
    } catch (err) {
      console.error('Profile update failed:', err);
      setEditProfileError(err.response?.data?.message || err.message || 'Failed to save profile changes.');
    } finally {
      setEditProfileLoading(false);
    }
  };

  const handleCancelEdit = () => {
    populateEditForm(profileData);
    setEditProfileError('');
    setEditProfileSuccess('');
  };

  // Password submission handler
  const handlePasswordSubmit = async (e) => {
    e.preventDefault();
    setPasswordError('');
    setPasswordSuccess('');

    if (!currentPassword) {
      setPasswordError('Please enter your current password.');
      return;
    }
    if (!newPassword) {
      setPasswordError('Please enter a new password.');
      return;
    }
    if (newPassword.length < 6) {
      setPasswordError('New password must be at least 6 characters in length.');
      return;
    }
    if (newPassword !== confirmPassword) {
      setPasswordError('New password and confirmation do not match.');
      return;
    }
    if (currentPassword === newPassword) {
      setPasswordError('New password must be different from your current password.');
      return;
    }

    setPasswordLoading(true);
    try {
      const response = await authService.changePassword(currentPassword, newPassword);
      setPasswordSuccess(response?.message || 'Password changed successfully!');
      setCurrentPassword('');
      setNewPassword('');
      setConfirmPassword('');
    } catch (err) {
      console.error('Password change failed:', err);
      const msg = err.response?.data?.message || err.message || 'Failed to update password. Please verify your current password.';
      setPasswordError(msg);
    } finally {
      setPasswordLoading(false);
    }
  };

  const handleCancelPassword = () => {
    setCurrentPassword('');
    setNewPassword('');
    setConfirmPassword('');
    setPasswordError('');
    setPasswordSuccess('');
  };

  // Terminate all sessions
  const handleLogoutAll = async () => {
    const confirmAction = window.confirm(
      'Are you sure you want to terminate all active sessions? You will need to log in again on all devices including this one.'
    );
    if (!confirmAction) return;

    setLogoutAllLoading(true);
    setSecurityError('');
    setSecuritySuccess('');
    try {
      await authService.logoutAll();
      setSecuritySuccess('All sessions invalidated successfully. Redirecting to login...');
      setTimeout(() => {
        logout();
      }, 1200);
    } catch (err) {
      console.error('Logout all failed:', err);
      setSecurityError(err.response?.data?.message || 'Failed to terminate all sessions.');
      setLogoutAllLoading(false);
    }
  };

  const currentUserData = profileData || user || {};

  return (
    <div className="modal-backdrop" onClick={onClose} role="dialog" aria-modal="true">
      <div
        className="modal-dialog modal-lg profile-dialog"
        onClick={(e) => e.stopPropagation()}
      >
        {/* Header */}
        <div className="modal-header">
          <div className="modal-title">
            <User size={20} className="text-secondary" />
            <span>Account Settings & Profile</span>
          </div>
          <button className="modal-close-btn" onClick={onClose} aria-label="Close dialog">
            <X size={20} />
          </button>
        </div>

        {/* Light Modal Navigation Tabs */}
        <div className="profile-tabs-nav">
          <button
            type="button"
            className={`profile-tab-btn ${activeTab === 'profile' ? 'active' : ''}`}
            onClick={() => setActiveTab('profile')}
          >
            <User size={16} />
            <span>My Profile</span>
          </button>
          <button
            type="button"
            className={`profile-tab-btn ${activeTab === 'edit' ? 'active' : ''}`}
            onClick={() => setActiveTab('edit')}
          >
            <Lock size={16} />
            <span>Edit Profile</span>
          </button>
          <button
            type="button"
            className={`profile-tab-btn ${activeTab === 'password' ? 'active' : ''}`}
            onClick={() => setActiveTab('password')}
          >
            <KeyRound size={16} />
            <span>Change Password</span>
          </button>
          <button
            type="button"
            className={`profile-tab-btn ${activeTab === 'notifications' ? 'active' : ''}`}
            onClick={() => setActiveTab('notifications')}
          >
            <Bell size={16} />
            <span>Notification Preferences</span>
          </button>
          <button
            type="button"
            className={`profile-tab-btn ${activeTab === 'security' ? 'active' : ''}`}
            onClick={() => setActiveTab('security')}
          >
            <Shield size={16} />
            <span>Security</span>
          </button>
        </div>

        {/* Modal Body */}
        <div className="modal-body profile-modal-body">
          {/* TAB 1: MY PROFILE */}
          {activeTab === 'profile' && (
            <div className="tab-pane">
              {/* Light Hero Card */}
              <div className="profile-hero-card">
                <div className="profile-avatar-large">
                  {(currentUserData.username || 'U').charAt(0).toUpperCase()}
                </div>
                <div className="profile-hero-info">
                  <div className="profile-hero-row">
                    <h2 className="profile-hero-username">
                      {currentUserData.fullName || currentUserData.username || 'User'}
                    </h2>
                    <span className={`status-pill ${currentUserData.active !== false ? 'success' : 'danger'}`}>
                      {currentUserData.active !== false ? 'Active Account' : 'Inactive'}
                    </span>
                  </div>
                  <div className="profile-hero-meta">
                    <span className="profile-hero-role">
                      <Shield size={14} />
                      {formatRole(currentUserData.role || role)}
                    </span>
                    {currentUserData.id && (
                      <span className="profile-hero-id">
                        ID: #{currentUserData.id}
                      </span>
                    )}
                    {currentUserData.department && (
                      <span className="profile-hero-dept">
                        <Building size={13} />
                        {currentUserData.department}
                      </span>
                    )}
                  </div>
                </div>
                <button
                  type="button"
                  className="btn btn-secondary btn-sm refresh-profile-btn"
                  onClick={fetchLatestProfile}
                  disabled={loadingProfile}
                  title="Reload profile from server"
                >
                  <RefreshCw size={14} className={loadingProfile ? 'spin' : ''} />
                  <span>{loadingProfile ? 'Refreshing...' : 'Refresh'}</span>
                </button>
              </div>

              {profileFetchError && (
                <div className="alert-box alert-error">
                  <AlertCircle size={16} />
                  <span>{profileFetchError}</span>
                </div>
              )}

              {/* Profile Details Grid */}
              <div className="profile-details-grid">
                <div className="detail-item">
                  <span className="detail-label">Username</span>
                  <span className="detail-value font-mono">{currentUserData.username || 'N/A'}</span>
                </div>
                <div className="detail-item">
                  <span className="detail-label">Full Name</span>
                  <span className="detail-value">{currentUserData.fullName || 'Not specified'}</span>
                </div>
                <div className="detail-item">
                  <span className="detail-label">Email Address</span>
                  <span className="detail-value">{currentUserData.email || 'Not specified'}</span>
                </div>
                <div className="detail-item">
                  <span className="detail-label">Phone Number</span>
                  <span className="detail-value">{currentUserData.phoneNumber || 'Not specified'}</span>
                </div>
                <div className="detail-item">
                  <span className="detail-label">Assigned Department</span>
                  <span className="detail-value">{currentUserData.department || 'General Response Unit'}</span>
                </div>
                <div className="detail-item">
                  <span className="detail-label">Operational Role</span>
                  <span className="detail-value">{formatRole(currentUserData.role || role)}</span>
                </div>
                <div className="detail-item">
                  <span className="detail-label">Registration Date</span>
                  <span className="detail-value">{formatDate(currentUserData.createdAt)}</span>
                </div>
                <div className="detail-item">
                  <span className="detail-label">Last Updated</span>
                  <span className="detail-value">{formatDate(currentUserData.updatedAt)}</span>
                </div>
              </div>

              <div className="info-callout">
                <Info size={16} className="info-callout-icon" />
                <div className="info-callout-text">
                  <strong>Role Clearance:</strong> Logged in with clearance level <em>{formatRole(currentUserData.role || role)}</em>. To update your name, email, phone, or department, switch to the <strong>Edit Profile</strong> tab.
                </div>
              </div>
            </div>
          )}

          {/* TAB 2: EDIT PROFILE */}
          {activeTab === 'edit' && (
            <div className="tab-pane">
              <div className="pane-header">
                <h3 className="pane-title">Edit Profile Information</h3>
                <p className="pane-subtitle">
                  Update your contact details and operational department. Changes are saved directly to your account.
                </p>
              </div>

              {editProfileSuccess && (
                <div className="alert-box alert-success">
                  <CheckCircle size={18} />
                  <span>{editProfileSuccess}</span>
                </div>
              )}

              {editProfileError && (
                <div className="alert-box alert-error">
                  <AlertCircle size={18} />
                  <span>{editProfileError}</span>
                </div>
              )}

              <form onSubmit={handleEditProfileSubmit} className="edit-profile-form">
                {/* Read-Only Identity Card */}
                <div className="form-section-header">
                  <span className="section-title">Account Identity (Read-Only)</span>
                </div>
                <div className="form-grid-2">
                  <div className="form-group">
                    <label className="form-label">
                      Username <span className="field-badge field-badge-locked">Read-Only</span>
                    </label>
                    <input
                      type="text"
                      className="form-control form-control-readonly"
                      value={currentUserData.username || ''}
                      disabled
                      readOnly
                    />
                    <small className="field-hint">Primary immutable login principal.</small>
                  </div>

                  <div className="form-group">
                    <label className="form-label">
                      Operational Role <span className="field-badge field-badge-admin">Admin Managed</span>
                    </label>
                    <input
                      type="text"
                      className="form-control form-control-readonly"
                      value={formatRole(currentUserData.role || role)}
                      disabled
                      readOnly
                    />
                    <small className="field-hint">Privileges are managed by System Administrators.</small>
                  </div>
                </div>

                {/* Editable Fields Section */}
                <div className="form-section-header" style={{ marginTop: '12px' }}>
                  <span className="section-title">Personal & Contact Details</span>
                </div>

                <div className="form-grid-2">
                  <div className="form-group">
                    <label className="form-label" htmlFor="fullName">
                      Full Name
                    </label>
                    <input
                      id="fullName"
                      type="text"
                      className="form-control"
                      placeholder="e.g. Capt. Sarah Connor"
                      value={fullName}
                      onChange={(e) => setFullName(e.target.value)}
                    />
                  </div>

                  <div className="form-group">
                    <label className="form-label" htmlFor="email">
                      Email Address
                    </label>
                    <input
                      id="email"
                      type="email"
                      className="form-control"
                      placeholder="e.g. s.connor@aegis-response.org"
                      value={email}
                      onChange={(e) => setEmail(e.target.value)}
                    />
                  </div>

                  <div className="form-group">
                    <label className="form-label" htmlFor="phoneNumber">
                      Phone Number
                    </label>
                    <input
                      id="phoneNumber"
                      type="tel"
                      className="form-control"
                      placeholder="e.g. +1-555-0144"
                      value={phoneNumber}
                      onChange={(e) => setPhoneNumber(e.target.value)}
                    />
                  </div>

                  <div className="form-group">
                    <label className="form-label" htmlFor="department">
                      Department
                    </label>
                    <input
                      id="department"
                      type="text"
                      className="form-control"
                      placeholder="e.g. Emergency Search & Rescue"
                      value={department}
                      onChange={(e) => setDepartment(e.target.value)}
                    />
                  </div>
                </div>

                <div className="form-actions profile-form-actions">
                  <button
                    type="submit"
                    className="btn btn-primary"
                    disabled={editProfileLoading}
                  >
                    {editProfileLoading ? (
                      <>
                        <RefreshCw size={15} className="spin" />
                        <span>Saving Changes...</span>
                      </>
                    ) : (
                      <>
                        <Save size={15} />
                        <span>Save Changes</span>
                      </>
                    )}
                  </button>
                  <button
                    type="button"
                    className="btn btn-secondary"
                    onClick={handleCancelEdit}
                    disabled={editProfileLoading}
                  >
                    <RotateCcw size={15} />
                    <span>Cancel</span>
                  </button>
                </div>
              </form>
            </div>
          )}

          {/* TAB 3: CHANGE PASSWORD */}
          {activeTab === 'password' && (
            <div className="tab-pane">
              <div className="pane-header">
                <h3 className="pane-title">Update Your Password</h3>
                <p className="pane-subtitle">
                  Ensure account security with a strong password. Cryptographically hashed using BCrypt.
                </p>
              </div>

              {passwordSuccess && (
                <div className="alert-box alert-success">
                  <CheckCircle size={18} />
                  <span>{passwordSuccess}</span>
                </div>
              )}

              {passwordError && (
                <div className="alert-box alert-error">
                  <AlertCircle size={18} />
                  <span>{passwordError}</span>
                </div>
              )}

              <form onSubmit={handlePasswordSubmit} className="change-password-form">
                {/* Current Password */}
                <div className="form-group">
                  <label className="form-label" htmlFor="currentPassword">
                    Current Password
                  </label>
                  <div className="password-input-wrapper">
                    <input
                      id="currentPassword"
                      type={showCurrentPassword ? 'text' : 'password'}
                      className="form-control"
                      placeholder="Enter your current password"
                      value={currentPassword}
                      onChange={(e) => setCurrentPassword(e.target.value)}
                      required
                      autoComplete="current-password"
                    />
                    <button
                      type="button"
                      className="password-toggle-btn"
                      onClick={() => setShowCurrentPassword(!showCurrentPassword)}
                      tabIndex="-1"
                      aria-label={showCurrentPassword ? 'Hide current password' : 'Show current password'}
                    >
                      {showCurrentPassword ? <EyeOff size={16} /> : <Eye size={16} />}
                    </button>
                  </div>
                </div>

                {/* New Password */}
                <div className="form-group">
                  <label className="form-label" htmlFor="newPassword">
                    New Password
                  </label>
                  <div className="password-input-wrapper">
                    <input
                      id="newPassword"
                      type={showNewPassword ? 'text' : 'password'}
                      className="form-control"
                      placeholder="Enter new password (min. 6 characters)"
                      value={newPassword}
                      onChange={(e) => setNewPassword(e.target.value)}
                      required
                      autoComplete="new-password"
                    />
                    <button
                      type="button"
                      className="password-toggle-btn"
                      onClick={() => setShowNewPassword(!showNewPassword)}
                      tabIndex="-1"
                      aria-label={showNewPassword ? 'Hide new password' : 'Show new password'}
                    >
                      {showNewPassword ? <EyeOff size={16} /> : <Eye size={16} />}
                    </button>
                  </div>
                  <small className="field-hint">Must contain at least 6 characters.</small>
                </div>

                {/* Confirm New Password */}
                <div className="form-group">
                  <label className="form-label" htmlFor="confirmPassword">
                    Confirm New Password
                  </label>
                  <div className="password-input-wrapper">
                    <input
                      id="confirmPassword"
                      type={showConfirmPassword ? 'text' : 'password'}
                      className="form-control"
                      placeholder="Re-enter your new password"
                      value={confirmPassword}
                      onChange={(e) => setConfirmPassword(e.target.value)}
                      required
                      autoComplete="new-password"
                    />
                    <button
                      type="button"
                      className="password-toggle-btn"
                      onClick={() => setShowConfirmPassword(!showConfirmPassword)}
                      tabIndex="-1"
                      aria-label={showConfirmPassword ? 'Hide confirm password' : 'Show confirm password'}
                    >
                      {showConfirmPassword ? <EyeOff size={16} /> : <Eye size={16} />}
                    </button>
                  </div>
                </div>

                <div className="password-policy-card">
                  <div className="policy-title">Password Security Policy</div>
                  <ul className="policy-list">
                    <li className={newPassword.length >= 6 ? 'met' : ''}>
                      <Check size={13} /> Minimum 6 characters length
                    </li>
                    <li className={newPassword && newPassword === confirmPassword ? 'met' : ''}>
                      <Check size={13} /> Confirmation password matches
                    </li>
                    <li className={newPassword && currentPassword && newPassword !== currentPassword ? 'met' : ''}>
                      <Check size={13} /> Distinct from current password
                    </li>
                  </ul>
                </div>

                <div className="form-actions profile-form-actions">
                  <button
                    type="submit"
                    className="btn btn-primary"
                    disabled={passwordLoading}
                  >
                    {passwordLoading ? (
                      <>
                        <RefreshCw size={15} className="spin" />
                        <span>Updating Password...</span>
                      </>
                    ) : (
                      <>
                        <KeyRound size={15} />
                        <span>Update Password</span>
                      </>
                    )}
                  </button>
                  <button
                    type="button"
                    className="btn btn-secondary"
                    onClick={handleCancelPassword}
                    disabled={passwordLoading}
                  >
                    <RotateCcw size={15} />
                    <span>Cancel</span>
                  </button>
                </div>
              </form>
            </div>
          )}

          {/* TAB 4: NOTIFICATION PREFERENCES */}
          {activeTab === 'notifications' && (
            <div className="tab-pane">
              <div className="pane-header">
                <h3 className="pane-title">Notification Channels & Delivery Policy</h3>
                <p className="pane-subtitle">
                  Configure how Aegis alerts and dispatch notices are routed to your post.
                </p>
              </div>

              {/* Informational Callout */}
              <div className="alert-box alert-info">
                <Info size={18} />
                <div className="alert-content">
                  <strong>Notification Routing Architecture:</strong>
                  <p style={{ margin: '4px 0 0 0', fontSize: '13px', lineHeight: 1.5 }}>
                    Alerts are routed deterministically through the microservice pipeline (<code>notification-service</code>) based on verified clearance roles. Broadcast dispatches and high-priority incident triggers are delivered immediately to your active dashboard session.
                  </p>
                  <p style={{ margin: '6px 0 0 0', fontSize: '12px', color: 'var(--color-text-secondary)' }}>
                    <strong>Upcoming capability:</strong> Custom user notification preference persistence (SMS gateways, Email subscriptions, Quiet Hours) requires adding a <code>NotificationPreference</code> entity and <code>/api/notifications/preferences</code> endpoints to <code>notification-service</code>.
                  </p>
                </div>
              </div>

              <div className="preferences-table-container">
                <table className="table preferences-table">
                  <thead>
                    <tr>
                      <th>Notification Type</th>
                      <th>Dispatch Channel</th>
                      <th>Policy Level</th>
                      <th>Status</th>
                    </tr>
                  </thead>
                  <tbody>
                    <tr>
                      <td>
                        <strong>Critical Incident Escalations</strong>
                        <div className="text-muted" style={{ fontSize: '12px' }}>High-severity and disaster level incident broadcasts</div>
                      </td>
                      <td>In-App Realtime + Push</td>
                      <td>Mandatory</td>
                      <td>
                        <span className="badge badge-success">Always Enabled</span>
                      </td>
                    </tr>
                    <tr>
                      <td>
                        <strong>Rescue Resource Allocations</strong>
                        <div className="text-muted" style={{ fontSize: '12px' }}>Deployment of vehicles, medical gear, and personnel</div>
                      </td>
                      <td>In-App Operational Feed</td>
                      <td>Role-Based</td>
                      <td>
                        <span className="badge badge-success">Active</span>
                      </td>
                    </tr>
                    <tr>
                      <td>
                        <strong>Security & Audit Warnings</strong>
                        <div className="text-muted" style={{ fontSize: '12px' }}>Authentication anomalies, privilege changes, session revocations</div>
                      </td>
                      <td>System Audit Log</td>
                      <td>Admin Only</td>
                      <td>
                        <span className={`badge ${role?.includes('ADMIN') ? 'badge-success' : 'badge-neutral'}`}>
                          {role?.includes('ADMIN') ? 'Active' : 'Restricted'}
                        </span>
                      </td>
                    </tr>
                    <tr>
                      <td>
                        <strong>SMS Emergency Dispatch</strong>
                        <div className="text-muted" style={{ fontSize: '12px' }}>Direct SMS alerts to field responder mobile units</div>
                      </td>
                      <td>SMS Gateway (Twilio/AWS SNS)</td>
                      <td>Field Only</td>
                      <td>
                        <span className="badge badge-neutral">Requires Mobile Gateway Setup</span>
                      </td>
                    </tr>
                  </tbody>
                </table>
              </div>
            </div>
          )}

          {/* TAB 5: SECURITY */}
          {activeTab === 'security' && (
            <div className="tab-pane">
              <div className="pane-header">
                <h3 className="pane-title">Security & Session Management</h3>
                <p className="pane-subtitle">
                  Inspect cryptographic session parameters and manage authorized devices.
                </p>
              </div>

              {securitySuccess && (
                <div className="alert-box alert-success">
                  <CheckCircle size={18} />
                  <span>{securitySuccess}</span>
                </div>
              )}

              {securityError && (
                <div className="alert-box alert-error">
                  <AlertCircle size={18} />
                  <span>{securityError}</span>
                </div>
              )}

              <div className="security-cards-grid">
                <div className="security-card">
                  <div className="security-card-header">
                    <Shield size={18} className="text-secondary" />
                    <h4>Stateless Token Authentication</h4>
                  </div>
                  <p className="security-card-body">
                    Your session is secured via signed JSON Web Tokens (RFC 7519) issued by the <code>auth-service</code> and verified at the API Gateway on port 8090.
                  </p>
                  <div className="security-card-meta">
                    <span className="meta-tag">Algorithm: HMAC-SHA256</span>
                    <span className="meta-tag">Transport: HTTPS / Gateway</span>
                  </div>
                </div>

                <div className="security-card">
                  <div className="security-card-header">
                    <Lock size={18} className="text-secondary" />
                    <h4>Password Cryptography</h4>
                  </div>
                  <p className="security-card-body">
                    All stored credentials use BCrypt salted hashing with adaptive work factor. Plaintext credentials are never saved or returned in API responses.
                  </p>
                  <div className="security-card-meta">
                    <span className="meta-tag">Work Factor: 10+ Rounds</span>
                    <span className="meta-tag">Salt: Per-user random</span>
                  </div>
                </div>
              </div>

              {/* Active Session Card */}
              <div className="session-management-box">
                <div className="session-box-header">
                  <div>
                    <h4 style={{ margin: 0, fontSize: '15px', color: 'var(--color-primary)' }}>Current Active Session</h4>
                    <p style={{ margin: '4px 0 0 0', fontSize: '12px', color: 'var(--color-text-secondary)' }}>
                      Connected via Web Console at {window.location.host}
                    </p>
                  </div>
                  <span className="status-pill success">Connected</span>
                </div>

                <div className="session-danger-zone">
                  <div>
                    <strong style={{ fontSize: '13px', color: 'var(--color-primary)' }}>Terminate All Active Sessions</strong>
                    <p style={{ margin: '2px 0 0 0', fontSize: '12px', color: 'var(--color-text-secondary)' }}>
                      Revoke all active refresh tokens for user <em>{currentUserData.username}</em> across all browsers and devices.
                    </p>
                  </div>
                  <button
                    type="button"
                    className="btn btn-danger btn-sm"
                    onClick={handleLogoutAll}
                    disabled={logoutAllLoading}
                  >
                    {logoutAllLoading ? (
                      <>
                        <RefreshCw size={14} className="spin" />
                        <span>Revoking...</span>
                      </>
                    ) : (
                      <>
                        <LogOut size={14} />
                        <span>Logout from All Devices</span>
                      </>
                    )}
                  </button>
                </div>
              </div>
            </div>
          )}
        </div>

        {/* Modal Footer */}
        <div className="modal-footer">
          <button type="button" className="btn btn-secondary" onClick={onClose}>
            Close
          </button>
        </div>
      </div>
    </div>
  );
};

export default ProfileModal;
