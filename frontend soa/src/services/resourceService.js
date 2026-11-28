import api from './api';

export const resourceService = {
  // Get all resources
  getAllResources: async () => {
    const response = await api.get('/api/resources');
    return Array.isArray(response.data) ? response.data : (response.data?.content || []);
  },

  // Get available resources
  getAvailableResources: async (type, location) => {
    const params = {};
    if (type) params.type = type;
    if (location) params.location = location;
    const response = await api.get('/api/resources/available', { params });
    return Array.isArray(response.data) ? response.data : (response.data?.content || []);
  },

  // Get resource by ID
  getResourceById: async (id) => {
    const response = await api.get(`/api/resources/${id}`);
    return response.data;
  },

  // Create resource
  createResource: async (resourceData) => {
    const response = await api.post('/api/resources', resourceData);
    return response.data;
  },

  // Update resource metadata
  updateResource: async (id, resourceData) => {
    const response = await api.put(`/api/resources/${id}`, resourceData);
    return response.data;
  },

  // Update resource availability
  updateAvailability: async (id, availability) => {
    const response = await api.put(`/api/resources/${id}/availability`, { availability });
    return response.data;
  },

  // Delete resource (Admin / Official)
  deleteResource: async (id) => {
    const response = await api.delete(`/api/resources/${id}`);
    return response.data;
  },

  // Get resource history
  getResourceHistory: async (id) => {
    const response = await api.get(`/api/resources/${id}/history`);
    return Array.isArray(response.data) ? response.data : (response.data?.content || []);
  },
};

export default resourceService;
