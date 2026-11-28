import React, { useState, useRef, useEffect } from 'react';
import { useLocation, useNavigate } from 'react-router-dom';
import {
  Menu,
  User,
  Shield,
  KeyRound,
  Bell,
  Lock,
  LogOut,
  ChevronDown,
  ExternalLink,
  CheckCircle2
} from 'lucide-react';
import { useAuth } from '../context/AuthContext';
import ProfileModal from './ProfileModal';

const pageTitles = {
  '/dashboard': 'Operations Dashboard',
  '/incidents': 'Incident Management',
  '/resources': 'Resource Inventory',
  '/responses': 'Response Allocations',
  '/notifications': 'System Notifications',
  '/audit-logs': 'Security & Audit Logs',
  '/users': 'User Administration',
};

export const Navbar = ({ onToggleSidebar }) => {
  const location = useLocation();
  const navigate = useNavigate();
  const { user, role, logout } = useAuth();

  const [isDropdownOpen, setIsDropdownOpen] = useState(false);
  const [isProfileModalOpen, setIsProfileModalOpen] = useState(false);
  const [profileModalTab, setProfileModalTab] = useState('profile');

  const dropdownRef = useRef(null);

  const title = pageTitles[location.pathname] || 'Dashboard';
  const username = user?.username || 'User';

  const formatRole = (r) => {
    if (!r) return 'USER';
    return r.replace('ROLE_', '').replace(/_/g, ' ');
  };

  const getRoleBadgeClass = (r) => {
    const normalized = (r || '').replace('ROLE_', '').toUpperCase();
    if (normalized === 'ADMIN') return 'admin';
    if (normalized === 'EMERGENCY_OFFICIAL') return 'emergency-official';
    if (normalized === 'FIELD_RESPONDER') return 'field-responder';
    return '';
  };

  // Close dropdown when clicking outside or pressing Escape
  useEffect(() => {
    const handleClickOutside = (event) => {
      if (dropdownRef.current && !dropdownRef.current.contains(event.target)) {
        setIsDropdownOpen(false);
      }
    };

    const handleKeyDown = (event) => {
      if (event.key === 'Escape') {
        setIsDropdownOpen(false);
      }
    };

    if (isDropdownOpen) {
      document.addEventListener('mousedown', handleClickOutside);
      document.addEventListener('keydown', handleKeyDown);
    }

    return () => {
      document.removeEventListener('mousedown', handleClickOutside);
      document.removeEventListener('keydown', handleKeyDown);
    };
  }, [isDropdownOpen]);

  const toggleDropdown = () => {
    setIsDropdownOpen((prev) => !prev);
  };

  const openProfileModal = (tabName) => {
    setProfileModalTab(tabName);
    setIsProfileModalOpen(true);
    setIsDropdownOpen(false);
  };

  const handleLogout = async () => {
    setIsDropdownOpen(false);
    await logout();
    navigate('/login');
  };

  return (
    <header className="navbar">
      <div className="navbar-left">
        <button
          className="menu-toggle-btn"
          onClick={onToggleSidebar}
          aria-label="Toggle navigation menu"
        >
          <Menu size={22} />
        </button>
        <h1 className="page-title">{title}</h1>
      </div>

      <div className="navbar-right">
        {/* Profile Dropdown Container */}
        <div className="profile-menu-container" ref={dropdownRef}>
          <button
            type="button"
            className={`user-profile-button ${isDropdownOpen ? 'active' : ''}`}
            onClick={toggleDropdown}
            aria-expanded={isDropdownOpen}
            aria-haspopup="true"
            aria-label="User profile and settings menu"
          >
            <div className="user-avatar" title={username}>
              {username.charAt(0).toUpperCase()}
            </div>
            <div className="user-info">
              <span className="user-name">{username}</span>
              <span className={`role-badge ${getRoleBadgeClass(role)}`}>
                {formatRole(role)}
              </span>
            </div>
            <ChevronDown
              size={16}
              className={`dropdown-chevron ${isDropdownOpen ? 'rotate' : ''}`}
            />
          </button>

          {/* Dropdown Menu */}
          {isDropdownOpen && (
            <div className="profile-dropdown-menu" role="menu">
              {/* Menu Header with User Details */}
              <div className="dropdown-user-header">
                <div className="dropdown-avatar">
                  {username.charAt(0).toUpperCase()}
                </div>
                <div className="dropdown-user-details">
                  <div className="dropdown-user-name">{username}</div>
                  <div className="dropdown-user-meta">
                    <span className={`role-badge ${getRoleBadgeClass(role)}`}>
                      {formatRole(role)}
                    </span>
                    <span className="user-status-indicator">
                      <span className="status-dot-active" /> Active
                    </span>
                  </div>
                </div>
              </div>

              <div className="dropdown-divider" />

              {/* Menu Navigation Items */}
              <ul className="dropdown-items-list">
                <li>
                  <button
                    type="button"
                    className="dropdown-item"
                    role="menuitem"
                    onClick={() => openProfileModal('profile')}
                  >
                    <User size={16} className="dropdown-item-icon" />
                    <span>My Profile</span>
                  </button>
                </li>
                <li>
                  <button
                    type="button"
                    className="dropdown-item"
                    role="menuitem"
                    onClick={() => openProfileModal('edit')}
                  >
                    <Lock size={16} className="dropdown-item-icon" />
                    <span>Edit Profile</span>
                  </button>
                </li>
                <li>
                  <button
                    type="button"
                    className="dropdown-item"
                    role="menuitem"
                    onClick={() => openProfileModal('password')}
                  >
                    <KeyRound size={16} className="dropdown-item-icon" />
                    <span>Change Password</span>
                  </button>
                </li>
                <li>
                  <button
                    type="button"
                    className="dropdown-item"
                    role="menuitem"
                    onClick={() => openProfileModal('notifications')}
                  >
                    <Bell size={16} className="dropdown-item-icon" />
                    <span>Notification Preferences</span>
                  </button>
                </li>
                <li>
                  <button
                    type="button"
                    className="dropdown-item"
                    role="menuitem"
                    onClick={() => openProfileModal('security')}
                  >
                    <Shield size={16} className="dropdown-item-icon" />
                    <span>Security</span>
                  </button>
                </li>
              </ul>

              <div className="dropdown-divider" />

              {/* Logout Option */}
              <div className="dropdown-footer">
                <button
                  type="button"
                  className="dropdown-item dropdown-item-danger"
                  role="menuitem"
                  onClick={handleLogout}
                >
                  <LogOut size={16} className="dropdown-item-icon" />
                  <span>Logout</span>
                </button>
              </div>
            </div>
          )}
        </div>
      </div>

      {/* Profile & Settings Modal */}
      <ProfileModal
        isOpen={isProfileModalOpen}
        onClose={() => setIsProfileModalOpen(false)}
        initialTab={profileModalTab}
      />
    </header>
  );
};

export default Navbar;
