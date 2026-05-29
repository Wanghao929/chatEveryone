import axios from 'axios';

const api = axios.create({
  baseURL: '/api',
  timeout: 10000,
});

api.interceptors.request.use((config) => {
  const token = localStorage.getItem('token');
  if (token) {
    config.headers.Authorization = `Bearer ${token}`;
  }
  return config;
});

api.interceptors.response.use(
  (response) => response.data,
  (error) => {
    if (error.response?.status === 401) {
      localStorage.removeItem('token');
      localStorage.removeItem('user');
      window.location.href = '/login';
    }
    return Promise.reject(error);
  }
);

// Auth
export const login = (data) => api.post('/auth/login', data);
export const register = (data) => api.post('/auth/register', data);
export const forgotPassword = (email) => api.post('/auth/forgot-password', { email });
export const resetPassword = (data) => api.post('/auth/reset-password', data);

// User
export const getCurrentUser = () => api.get('/users/me');
export const getProfile = () => api.get('/users/profile');
export const updateProfile = (data) => api.put('/users/profile', data);
export const searchUsers = (keyword) => api.get('/users/search', { params: { keyword } });

// Friends
export const getFriends = () => api.get('/friends');
export const sendFriendRequest = (toUserId) => api.post(`/friends/request/${toUserId}`);
export const getPendingRequests = () => api.get('/friends/requests/pending');
export const acceptRequest = (requestId) => api.put(`/friends/request/${requestId}/accept`);
export const rejectRequest = (requestId) => api.put(`/friends/request/${requestId}/reject`);
export const deleteFriend = (friendId) => api.delete(`/friends/${friendId}`);

// Messages
export const getConversation = (friendId, page = 0, size = 50) =>
  api.get(`/messages/conversation/${friendId}`, { params: { page, size } });
export const markAsRead = (friendId) => api.put(`/messages/read/${friendId}`);
export const getUnreadCount = () => api.get('/messages/unread');

export default api;
