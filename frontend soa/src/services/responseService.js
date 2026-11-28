import api from './api';

export const responseService = {
  // Get all response allocations
  getAllResponses: async () => {
    const response = await api.get('/api/responses');
    return Array.isArray(response.data) ? response.data : (response.data?.content || []);
  },

  // Get response by ID
  getResponseById: async (id) => {
    const response = await api.get(`/api/responses/${id}`);
    return response.data;
  },

  // Create manual response allocation
  createResponse: async (responseData) => {
    const response = await api.post('/api/responses', responseData);
    return response.data;
  },

  // Auto-allocate resource for incident using AllocationStrategy
  allocateForIncident: async (incidentId, requestData = {}) => {
    const response = await api.post(`/api/responses/allocate/${incidentId}`, requestData);
    return response.data;
  },

  // Update response status
  updateStatus: async (id, status, reason = '') => {
    const response = await api.put(`/api/responses/${id}/status`, {
      status,
      reason,
    });
    return response.data;
  },

  // Get response history
  getResponseHistory: async (id) => {
    const response = await api.get(`/api/responses/${id}/history`);
    return Array.isArray(response.data) ? response.data : (response.data?.content || []);
  },

  // Get responses for a specific incident
  getResponsesByIncidentId: async (incidentId) => {
    const response = await api.get(`/api/responses/incident/${incidentId}`);
    return Array.isArray(response.data) ? response.data : (response.data?.content || []);
  },
};

export default responseService;
