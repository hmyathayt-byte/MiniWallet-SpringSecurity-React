
import axios from 'axios';

export const API_BASE_URL = 'http://localhost:8080';

export const DEMO_USER_STORAGE_KEY = 'miniwallet_demo_user';
export const ACCESS_TOKEN_STORAGE_KEY = 'miniwallet_access_token';

const axiosClient = axios.create({
  baseURL: API_BASE_URL,
  withCredentials: true,
});

axiosClient.interceptors.request.use(
  (config) => {
    const isAuthEndpoint = config.url?.startsWith('/api/auth/');

    if (!isAuthEndpoint) {
      const token = localStorage.getItem(ACCESS_TOKEN_STORAGE_KEY);

      if (token) {
        config.headers = config.headers ?? {};
        config.headers.Authorization = `Bearer ${token}`;
      }
    }

    return config;
  },
  (error) => Promise.reject(error)
);

axiosClient.interceptors.response.use(
  (response) => response,
  (error) => {
    if (error.response?.status === 401) {
      console.error(
        'Authentication failed: JWT token is missing, expired, or invalid.'
      );
    }

    if (error.response?.status === 403) {
      console.error('Access denied: insufficient permissions.');
    }

    return Promise.reject(error);
  }
);

export default axiosClient;
