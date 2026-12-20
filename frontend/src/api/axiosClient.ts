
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
    const token = localStorage.getItem(ACCESS_TOKEN_STORAGE_KEY);

    if (token) {
      config.headers.Authorization = `Bearer ${token}`;
    }

    return config;
  },
  (error) => Promise.reject(error)
);

axiosClient.interceptors.response.use(
  (response) => response,
  (error) => {
    if (error.response?.status === 401) {
      localStorage.removeItem(ACCESS_TOKEN_STORAGE_KEY);
      localStorage.removeItem(DEMO_USER_STORAGE_KEY);
    }

    return Promise.reject(error);
  }
);

export default axiosClient;
