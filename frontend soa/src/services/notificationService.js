import api from './api';

export const notificationService = {
  // Get notifications (paginated)
  getNotifications: async (params = {}) => {
    const response = await api.get('/api/notifications', { params });
    // Returns Page<NotificationResponse> with content array
    if (response.data && Array.isArray(response.data.content)) {
      return response.data;
    }
    if (Array.isArray(response.data)) {
      return { content: response.data, totalElements: response.data.length };
    }
    return { content: [], totalElements: 0 };
  },

  // Get notification by ID
  getNotificationById: async (id) => {
    const response = await api.get(`/api/notifications/${id}`);
    return response.data;
  },

  // Mark notification as read
  markAsRead: async (id) => {
    const response = await api.put(`/api/notifications/${id}/read`);
    return response.data;
  },

  // Create broadcast / targeted notification
  createNotification: async (notificationData) => {
    const response = await api.post('/api/notifications', notificationData);
    return response.data;
  },
};

export default notificationService;

