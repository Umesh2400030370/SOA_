import api from './api';

export const incidentService = {
  // Get all incidents from the backend
  getAllIncidents: async () => {
    const response = await api.get('/api/incidents');
    return Array.isArray(response.data) ? response.data : (response.data?.content || []);
  },

  // Get incident by ID
  getIncidentById: async (id) => {
    const response = await api.get(`/api/incidents/${id}`);
    return response.data;
  },

  // Create new incident
  createIncident: async (incidentData) => {
    const response = await api.post('/api/incidents', incidentData);
    return response.data;
  },

  // Update existing incident
  updateIncident: async (id, incidentData) => {
    const response = await api.put(`/api/incidents/${id}`, incidentData);
    return response.data;
  },

  // Update incident status
  updateIncidentStatus: async (id, status) => {
    const response = await api.put(`/api/incidents/${id}/status`, { status });
    return response.data;
  },

  // Delete incident (Admin / Official)
  deleteIncident: async (id) => {
    const response = await api.delete(`/api/incidents/${id}`);
    return response.data;
  },

  // Get incident audit / history
  getIncidentHistory: async (id) => {
    const response = await api.get(`/api/incidents/${id}/history`);
    return Array.isArray(response.data) ? response.data : (response.data?.content || []);
  },
};

export default incidentService;
