import React from 'react';
import { NavLink, useNavigate } from 'react-router-dom';
import {
  LayoutDashboard,
  AlertOctagon,
  Truck,
  Activity,
  Bell,
  FileText,
  Users,
  LogOut,
  ShieldAlert,
} from 'lucide-react';
import { useAuth } from '../context/AuthContext';

export const Sidebar = ({ isOpen, onClose }) => {
  const { user, role, logout } = useAuth();
  const navigate = useNavigate();

  const handleLogout = async () => {
    await logout();
    navigate('/login');
  };

  // Define navigation items with permitted roles
  const navItems = [
    {
      name: 'Dashboard',
      path: '/dashboard',
      icon: LayoutDashboard,
      roles: ['ADMIN', 'EMERGENCY_OFFICIAL', 'FIELD_RESPONDER'],
    },
    {
      name: 'Incidents',
      path: '/incidents',
      icon: AlertOctagon,
      roles: ['ADMIN', 'EMERGENCY_OFFICIAL', 'FIELD_RESPONDER'],
    },
    {
      name: 'Resources',
      path: '/resources',
      icon: Truck,
      roles: ['ADMIN', 'EMERGENCY_OFFICIAL', 'FIELD_RESPONDER'],
    },
    {
      name: 'Responses',
      path: '/responses',
      icon: Activity,
      roles: ['ADMIN', 'EMERGENCY_OFFICIAL', 'FIELD_RESPONDER'],
    },
    {
      name: 'Notifications',
      path: '/notifications',
      icon: Bell,
      roles: ['ADMIN', 'EMERGENCY_OFFICIAL', 'FIELD_RESPONDER'],
    },
    {
      name: 'Audit Logs',
      path: '/audit-logs',
      icon: FileText,
      roles: ['ADMIN'], // Admin only
    },
    {
      name: 'Users',
      path: '/users',
      icon: Users,
      roles: ['ADMIN'], // Admin only
    },
  ];

  // Filter items based on current user role (or allow all default if role not yet loaded)
  const currentRole = role ? role.toUpperCase() : 'ADMIN';
  const visibleNavItems = navItems.filter((item) =>
    item.roles.includes(currentRole)
  );

  return (
    <>
      <div
        className={`sidebar-backdrop ${isOpen ? 'open' : ''}`}
        onClick={onClose}
        aria-hidden="true"
      />
      <aside className={`sidebar ${isOpen ? 'open' : ''}`}>
        <div className="sidebar-header">
          <div className="brand-icon">
            <ShieldAlert size={20} />
          </div>
          <div className="brand-info">
            <span className="brand-title">AEGIS</span>
            <span className="brand-subtitle">Emergency Response</span>
          </div>
        </div>

        <nav className="sidebar-nav">
          {visibleNavItems.map((item) => {
            const Icon = item.icon;
            return (
              <NavLink
                key={item.path}
                to={item.path}
                className={({ isActive }) =>
                  `nav-item ${isActive ? 'active' : ''}`
                }
                onClick={onClose}
              >
                <div className="nav-item-icon">
                  <Icon size={18} />
                </div>
                <span>{item.name}</span>
              </NavLink>
            );
          })}
        </nav>

        <div className="sidebar-footer">
          <button className="btn-logout" onClick={handleLogout} title="Sign out of Aegis">
            <LogOut size={16} />
            <span>Logout</span>
          </button>
        </div>
      </aside>
    </>
  );
};

export default Sidebar;

