import axios from 'axios';

const API_BASE = 'http://localhost:8081/api';

const api = axios.create({
  baseURL: API_BASE,
  headers: {
    'Content-Type': 'application/json',
  },
});

api.interceptors.request.use((config) => {
  const token = localStorage.getItem('seatlock_token');
  if (token) {
    config.headers.Authorization = `Bearer ${token}`;
  }
  return config;
});

export const authApi = {
  register: (name, email, password) =>
    api.post('/auth/register', { name, email, password }),
  login: (email, password) =>
    api.post('/auth/login', { email, password }),
};

export const eventApi = {
  getAll: () => api.get('/events'),
  getSeats: (eventId) => api.get(`/events/${eventId}/seats`),
};

export const lockApi = {
  lockSeat: (eventId, seatId, userId) =>
    api.post(`/events/${eventId}/seats/${seatId}/lock?userId=${userId}`),
  unlockSeat: (eventId, seatId, userId) =>
    api.delete(`/events/${eventId}/seats/${seatId}/lock?userId=${userId}`),
};

export const bookingApi = {
  createBooking: (userId, eventId, seatNumbers, idempotencyKey) =>
    api.post(
      '/bookings',
      { userId, eventId, seatNumbers },
      { headers: { 'Idempotency-Key': idempotencyKey } }
    ),
};

export default api;