import React, { useState, useEffect, useCallback } from 'react';
import { useNavigate } from 'react-router-dom';
import {
  AlertOctagon,
  Flame,
  Truck,
  Send,
  Activity,
  CheckCircle2,
  RefreshCw,
  ArrowRight,
  Eye,
  Calendar,
  MapPin,
  PlusCircle,
  ShieldCheck,
  Bell,
  Users as UsersIcon,
} from 'lucide-react';
import StatCard from '../components/StatCard';
import ErrorMessage from '../components/ErrorMessage';
import Loading from '../components/Loading';
import incidentService from '../services/incidentService';
import resourceService from '../services/resourceService';
import responseService from '../services/responseService';
import { useAuth } from '../context/AuthContext';

export const Dashboard = () => {
  const navigate = useNavigate();
  const { role } = useAuth();
  const userRole = (role || '').replace('ROLE_', '').toUpperCase();
  const isAdmin = userRole === 'ADMIN';

  // State for metrics and data
  const [incidents, setIncidents] = useState([]);
  const [resources, setResources] = useState([]);
  const [responses, setResponses] = useState([]);

  // Loading states
  const [loadingIncidents, setLoadingIncidents] = useState(true);
  const [loadingResources, setLoadingResources] = useState(true);
  const [loadingResponses, setLoadingResponses] = useState(true);
  const [isRefreshing, setIsRefreshing] = useState(false);

  // Error states
  const [incidentError, setIncidentError] = useState(null);
  const [resourceError, setResourceError] = useState(null);
  const [responseError, setResponseError] = useState(null);

  // Load incidents
  const fetchIncidents = useCallback(async () => {
    setLoadingIncidents(true);
    setIncidentError(null);
    try {
      const data = await incidentService.getAllIncidents();
      setIncidents(Array.isArray(data) ? data : []);
    } catch (err) {
      setIncidentError(err.userMessage || 'Failed to fetch incident statistics');
    } finally {
      setLoadingIncidents(false);
    }
  }, []);

  // Load resources
  const fetchResources = useCallback(async () => {
    setLoadingResources(true);
    setResourceError(null);
    try {
      const data = await resourceService.getAllResources();
      setResources(Array.isArray(data) ? data : []);
    } catch (err) {
      setResourceError(err.userMessage || 'Failed to fetch resource statistics');
    } finally {
      setLoadingResources(false);
    }
  }, []);

  // Load responses
  const fetchResponses = useCallback(async () => {
    setLoadingResponses(true);
    setResponseError(null);
    try {
      const data = await responseService.getAllResponses();
      setResponses(Array.isArray(data) ? data : []);
    } catch (err) {
      setResponseError(err.userMessage || 'Failed to fetch response statistics');
    } finally {
      setLoadingResponses(false);
    }
  }, []);

  // Master fetch
  const refreshAll = useCallback(async () => {
    setIsRefreshing(true);
    await Promise.allSettled([
      fetchIncidents(),
      fetchResources(),
      fetchResponses(),
    ]);
    setIsRefreshing(false);
  }, [fetchIncidents, fetchResources, fetchResponses]);

  useEffect(() => {
    refreshAll();
  }, [refreshAll]);

  // Derived metrics calculations strictly using actual backend fields
  // 1. Total Incidents
  const totalIncidents = incidents.length;

  // 2. Active Incidents (backend IncidentStatus: REPORTED, VERIFIED, ACTIVE, IN_PROGRESS vs RESOLVED, CLOSED)
  const activeIncidents = incidents.filter((inc) => {
    if (!inc.status) return false;
    const s = String(inc.status).toUpperCase();
    return s === 'ACTIVE' || s === 'REPORTED' || s === 'VERIFIED' || s === 'IN_PROGRESS';
  }).length;

  // 3. Available Resources (backend AvailabilityStatus: AVAILABLE)
  const availableResources = resources.filter((res) => {
    if (!res.availability) return false;
    return String(res.availability).toUpperCase() === 'AVAILABLE';
  }).length;

  // 4. Dispatched Resources (backend AvailabilityStatus: DISPATCHED)
  const dispatchedResources = resources.filter((res) => {
    if (!res.availability) return false;
    return String(res.availability).toUpperCase() === 'DISPATCHED';
  }).length;

  // 5. Active Responses (backend ResponseStatus: ASSIGNED, DISPATCHED, IN_PROGRESS)
  const activeResponses = responses.filter((resp) => {
    const status = resp.responseStatus || resp.status;
    if (!status) return false;
    const s = String(status).toUpperCase();
    return s === 'ASSIGNED' || s === 'DISPATCHED' || s === 'IN_PROGRESS';
  }).length;

  // 6. Completed Responses (backend ResponseStatus: COMPLETED)
  const completedResponses = responses.filter((resp) => {
    const status = resp.responseStatus || resp.status;
    if (!status) return false;
    return String(status).toUpperCase() === 'COMPLETED';
  }).length;

  // Format date helper
  const formatDate = (dateStr) => {
    if (!dateStr) return 'N/A';
    try {
      const date = new Date(dateStr);
      if (isNaN(date.getTime())) return dateStr;
      return date.toLocaleString('en-US', {
        month: 'short',
        day: 'numeric',
        hour: '2-digit',
        minute: '2-digit',
      });
    } catch {
      return dateStr;
    }
  };

  // Severity badge style helper
  const getSeverityBadgeClass = (sev) => {
    const s = (sev || '').toUpperCase();
    switch (s) {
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

  // Status badge style helper
  const getStatusBadgeClass = (stat) => {
    const s = (stat || '').toUpperCase();
    switch (s) {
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

  // Recent incidents sorted by ID or date descending
  const recentIncidents = [...incidents]
    .sort((a, b) => {
      const dateA = a.createdAt ? new Date(a.createdAt).getTime() : a.incidentId || 0;
      const dateB = b.createdAt ? new Date(b.createdAt).getTime() : b.incidentId || 0;
      return dateB - dateA;
    })
    .slice(0, 5);

  return (
    <div className="dashboard-page">
      {/* Top Header */}
      <div className="dashboard-header">
        <div className="dashboard-heading">
          <h2 className="dashboard-title">Operations Dashboard</h2>
          <p className="dashboard-subtitle">
            Real-time status of emergency incidents, units, and ongoing response missions
          </p>
        </div>
        <div className="dashboard-actions">
          <button
            className="btn btn-secondary"
            onClick={refreshAll}
            disabled={isRefreshing}
            title="Refresh dashboard metrics"
          >
            <RefreshCw
              size={15}
              style={{ animation: isRefreshing ? 'spin 1s linear infinite' : 'none' }}
            />
            <span>{isRefreshing ? 'Refreshing...' : 'Refresh Data'}</span>
          </button>
          <button
            className="btn btn-primary"
            onClick={() => navigate('/incidents')}
          >
            <span>Incident Center</span>
            <ArrowRight size={15} />
          </button>
        </div>
      </div>

      {/* 6 Key Stat Cards */}
      <div className="stat-cards-grid">
        <StatCard
          label="Total Incidents"
          value={totalIncidents}
          icon={AlertOctagon}
          subtitle="All recorded events"
          variant="critical"
          loading={loadingIncidents}
          error={incidentError}
        />
        <StatCard
          label="Active Incidents"
          value={activeIncidents}
          icon={Flame}
          subtitle="Requiring response"
          variant="active"
          loading={loadingIncidents}
          error={incidentError}
        />
        <StatCard
          label="Available Resources"
          value={availableResources}
          icon={Truck}
          subtitle="Ready for dispatch"
          variant="available"
          loading={loadingResources}
          error={resourceError}
        />
        <StatCard
          label="Dispatched Units"
          value={dispatchedResources}
          icon={Send}
          subtitle="Active on field"
          variant="dispatched"
          loading={loadingResources}
          error={resourceError}
        />
        <StatCard
          label="Active Responses"
          value={activeResponses}
          icon={Activity}
          subtitle="Missions in progress"
          variant="responses"
          loading={loadingResponses}
          error={responseError}
        />
        <StatCard
          label="Completed Missions"
          value={completedResponses}
          icon={CheckCircle2}
          subtitle="Resolved allocations"
          variant="completed"
          loading={loadingResponses}
          error={responseError}
        />
      </div>

      {/* Quick Operational Shortcuts */}
      <div className="shortcuts-grid">
        <div className="shortcut-card" onClick={() => navigate('/incidents')}>
          <div className="shortcut-icon" style={{ backgroundColor: '#fef2f2', color: '#ef4444' }}>
            <PlusCircle size={22} />
          </div>
          <div className="shortcut-info">
            <span className="shortcut-title">Manage Incidents</span>
            <span className="shortcut-desc">Log new alerts or update status</span>
          </div>
        </div>

        <div className="shortcut-card" onClick={() => navigate('/resources')}>
          <div className="shortcut-icon" style={{ backgroundColor: '#ecfdf5', color: '#10b981' }}>
            <Truck size={22} />
          </div>
          <div className="shortcut-info">
            <span className="shortcut-title">Resource Inventory</span>
            <span className="shortcut-desc">Track unit availability & fleet</span>
          </div>
        </div>

        <div className="shortcut-card" onClick={() => navigate('/responses')}>
          <div className="shortcut-icon" style={{ backgroundColor: '#eff6ff', color: '#2563eb' }}>
            <Activity size={22} />
          </div>
          <div className="shortcut-info">
            <span className="shortcut-title">Response Dispatch</span>
            <span className="shortcut-desc">Allocate units or trigger auto-dispatch</span>
          </div>
        </div>

        {isAdmin && (
          <div className="shortcut-card" onClick={() => navigate('/audit-logs')}>
            <div className="shortcut-icon" style={{ backgroundColor: '#f5f3ff', color: '#7c3aed' }}>
              <ShieldCheck size={22} />
            </div>
            <div className="shortcut-info">
              <span className="shortcut-title">Security & Audit</span>
              <span className="shortcut-desc">Inspect system telemetry & trace logs</span>
            </div>
          </div>
        )}
      </div>

      {/* Recent Incidents Table Section */}
      <div className="dashboard-section">
        <div className="section-header">
          <h3 className="section-title">Recent Emergency Incidents</h3>
          <button
            className="btn btn-secondary btn-sm"
            onClick={() => navigate('/incidents')}
          >
            <span>Manage All Incidents</span>
            <ArrowRight size={14} />
          </button>
        </div>

        {loadingIncidents && !incidents.length ? (
          <Loading message="Fetching recent incidents..." />
        ) : incidentError ? (
          <ErrorMessage
            title="Failed to Load Recent Incidents"
            message={incidentError}
            onRetry={fetchIncidents}
          />
        ) : recentIncidents.length === 0 ? (
          <div className="empty-state">
            <AlertOctagon size={36} color="var(--color-text-muted)" />
            <p style={{ fontWeight: 600, color: 'var(--color-text)' }}>
              No incidents reported yet
            </p>
            <p style={{ fontSize: '13px' }}>
              The emergency dispatch log is clear. Incidents will appear here once reported.
            </p>
          </div>
        ) : (
          <div className="table-responsive">
            <table className="data-table">
              <thead>
                <tr>
                  <th>Incident ID</th>
                  <th>Description</th>
                  <th>Location</th>
                  <th>Severity</th>
                  <th>Status</th>
                  <th>Created Date</th>
                  <th>Action</th>
                </tr>
              </thead>
              <tbody>
                {recentIncidents.map((incident) => {
                  const id = incident.incidentId || incident.id;
                  return (
                    <tr key={id}>
                      <td className="incident-id-cell">#{id}</td>
                      <td className="incident-desc-cell" title={incident.description}>
                        {incident.description || 'No description provided'}
                      </td>
                      <td>
                        <span style={{ display: 'inline-flex', alignItems: 'center', gap: '4px' }}>
                          <MapPin size={13} color="var(--color-text-muted)" />
                          {incident.location || 'Unknown Location'}
                        </span>
                      </td>
                      <td>
                        <span className={`badge ${getSeverityBadgeClass(incident.severity)}`}>
                          {incident.severity || 'N/A'}
                        </span>
                      </td>
                      <td>
                        <span className={`badge ${getStatusBadgeClass(incident.status)}`}>
                          {incident.status || 'UNKNOWN'}
                        </span>
                      </td>
                      <td>
                        <span style={{ display: 'inline-flex', alignItems: 'center', gap: '4px', fontSize: '13px' }}>
                          <Calendar size={13} color="var(--color-text-muted)" />
                          {formatDate(incident.createdAt)}
                        </span>
                      </td>
                      <td>
                        <button
                          className="btn btn-secondary btn-sm"
                          onClick={() => navigate('/incidents')}
                          title="View Incident Details"
                        >
                          <Eye size={13} />
                          <span>View</span>
                        </button>
                      </td>
                    </tr>
                  );
                })}
              </tbody>
            </table>
          </div>
        )}
      </div>
    </div>
  );
};

export default Dashboard;
