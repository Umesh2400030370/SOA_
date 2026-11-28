import api from './api';

export const auditService = {
  // Search / retrieve audit logs
  getAudits: async (params = {}) => {
    const response = await api.get('/api/audits', { params });
    // Returns Page<AuditLogResponse> with content array
    if (response.data && Array.isArray(response.data.content)) {
      return response.data;
    }
    if (Array.isArray(response.data)) {
      return { content: response.data, totalElements: response.data.length };
    }
    return { content: [], totalElements: 0 };
  },

  // Get audit log by ID
  getAuditById: async (id) => {
    const response = await api.get(`/api/audits/${id}`);
    return response.data;
  },
};

export default auditService;

