import axios from 'axios';

export const API_BASE_URL = 'http://localhost:8080';
export const DEMO_USER_STORAGE_KEY = 'miniwallet_demo_user';

const axiosClient = axios.create({
  baseURL: API_BASE_URL,
  withCredentials: true,
});

axiosClient.interceptors.request.use(
  (config) => {
    // TODO: SECURITY - Attach Authorization Bearer JWT and X-XSRF-TOKEN
    const rawUser = localStorage.getItem(DEMO_USER_STORAGE_KEY);
    if (rawUser) {
      try {
        const parsed = JSON.parse(rawUser) as { id?: number };
        if (parsed?.id) {
          config.headers['X-Demo-User-Id'] = String(parsed.id);
        }
      } catch {
        // Ignore malformed local storage
      }
    }
    return config;
  },
  (error) => Promise.reject(error)
);

axiosClient.interceptors.response.use(
  (response) => response,
  (error) => {
    // TODO: SECURITY - Handle 401 refresh rotation and 403 unauthorized redirect
    return Promise.reject(error);
  }
);

export default axiosClient;
