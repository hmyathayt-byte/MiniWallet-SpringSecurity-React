
import React, {
  createContext,
  useCallback,
  useContext,
  useEffect,
  useState,
} from 'react';

import {
  DEMO_USER_STORAGE_KEY,
  ACCESS_TOKEN_STORAGE_KEY,
} from '../api/axiosClient';

import { walletApi } from '../api/walletApi';

import type {
  UserProfile,
  AuthResponse,
} from '../types/models';

import { useToast } from './ToastContext';

interface AuthContextValue {
  user: UserProfile | null;
  demoUsers: UserProfile[];
  loadingDemoUsers: boolean;
  login: (username: string, password: string) => Promise<UserProfile>;
  logout: () => void;
  setSessionUser: (auth: AuthResponse) => void;
  switchDemoUser: (usernameOrId: string | number) => Promise<void>;
  refreshDemoUsers: () => Promise<UserProfile[]>;
}

const AuthContext = createContext<AuthContextValue | undefined>(undefined);

function readStoredUser(): UserProfile | null {
  try {
    const token = localStorage.getItem(ACCESS_TOKEN_STORAGE_KEY);
    const raw = localStorage.getItem(DEMO_USER_STORAGE_KEY);

    if (!token || !raw) {
      return null;
    }

    return JSON.parse(raw) as UserProfile;
  } catch {
    return null;
  }
}

export const AuthProvider: React.FC<{
  children: React.ReactNode;
}> = ({ children }) => {
  const [user, setUser] = useState<UserProfile | null>(
    () => readStoredUser()
  );

  const [demoUsers, setDemoUsers] = useState<UserProfile[]>([]);
  const [loadingDemoUsers, setLoadingDemoUsers] = useState(true);

  const { showToast } = useToast();

  // Save or clear authenticated user.
  const persistUser = useCallback((nextUser: UserProfile | null) => {
    setUser(nextUser);

    if (nextUser) {
      localStorage.setItem(
        DEMO_USER_STORAGE_KEY,
        JSON.stringify(nextUser)
      );
    } else {
      localStorage.removeItem(DEMO_USER_STORAGE_KEY);
      localStorage.removeItem(ACCESS_TOKEN_STORAGE_KEY);
    }
  }, []);

  // Load demo users without replacing the logged-in user.
  const refreshDemoUsers = useCallback(
    async (): Promise<UserProfile[]> => {
      try {
        const list = await walletApi.getDemoUsers();

        const safeList = Array.isArray(list) ? list : [];

        setDemoUsers(safeList);

        return safeList;
      } catch (error) {
        console.error('Failed to load demo users:', error);
        return [];
      } finally {
        setLoadingDemoUsers(false);
      }
    },
    []
  );

  useEffect(() => {
    void refreshDemoUsers();
  }, [refreshDemoUsers]);

  // Login with JWT.
  const login = useCallback(
    async (
      username: string,
      password: string
    ): Promise<UserProfile> => {
      const response = await walletApi.login(username, password);

      if (!response.accessToken || !response.user) {
        throw new Error(
          'Login response does not contain a valid access token.'
        );
      }

      localStorage.setItem(
        ACCESS_TOKEN_STORAGE_KEY,
        response.accessToken
      );

      persistUser(response.user);

      return response.user;
    },
    [persistUser]
  );

  // Logout and remove JWT.
  const logout = useCallback(() => {
    persistUser(null);
    showToast('Signed out successfully', 'info');
  }, [persistUser, showToast]);

  // Restore session from AuthResponse.
  const setSessionUser = useCallback(
    (auth: AuthResponse) => {
      if (!auth?.accessToken || !auth?.user) {
        throw new Error('Invalid authentication response.');
      }

      localStorage.setItem(
        ACCESS_TOKEN_STORAGE_KEY,
        auth.accessToken
      );

      persistUser(auth.user);
    },
    [persistUser]
  );

  // Demo persona switching is disabled for JWT authentication.
  const switchDemoUser = useCallback(
    async (_usernameOrId: string | number) => {
      showToast(
        'Demo persona switching is disabled. Please sign in with the account you want to use.',
        'warning'
      );
    },
    [showToast]
  );

  return (
    <AuthContext.Provider
      value={{
        user,
        demoUsers,
        loadingDemoUsers,
        login,
        logout,
        setSessionUser,
        switchDemoUser,
        refreshDemoUsers,
      }}
    >
      {children}
    </AuthContext.Provider>
  );
};

export function useAuth(): AuthContextValue {
  const ctx = useContext(AuthContext);

  if (!ctx) {
    throw new Error('useAuth must be used within AuthProvider');
  }

  return ctx;
}
