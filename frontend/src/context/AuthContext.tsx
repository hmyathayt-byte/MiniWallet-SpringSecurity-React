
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

import type { UserProfile } from '../types/models';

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
    if (!raw) return null;

    return JSON.parse(raw) as UserProfile;
  } catch {
    return null;
  }
}

export const AuthProvider: React.FC<{
  children: React.ReactNode;
}> = ({ children }) => {
  const [user, setUser] = useState<UserProfile | null>(() => {
    // Restore user only if a token also exists.
    const token = localStorage.getItem(ACCESS_TOKEN_STORAGE_KEY);

    return token ? readStoredUser() : null;
  });

  const [demoUsers, setDemoUsers] = useState<UserProfile[]>([]);
  const [loadingDemoUsers, setLoadingDemoUsers] = useState(true);

  const { showToast } = useToast();

  const persistUser = useCallback((nextUser: UserProfile | null) => {
    setUser(nextUser);

    if (nextUser) {
      localStorage.setItem(
        DEMO_USER_STORAGE_KEY,
        JSON.stringify(nextUser)
      );
    } else {
      setUser(null);
      localStorage.removeItem(DEMO_USER_STORAGE_KEY);
      localStorage.removeItem(ACCESS_TOKEN_STORAGE_KEY);
    }
  }, []);

  const refreshDemoUsers = useCallback(async (): Promise<UserProfile[]> => {
    try {
      const list = await walletApi.getDemoUsers();

      setDemoUsers(Array.isArray(list) ? list : []);

      // Do not replace the authenticated user with a demo user.
      return Array.isArray(list) ? list : [];
    } catch (error) {
      console.error('Failed to load demo users:', error);
      return [];
    } finally {
      setLoadingDemoUsers(false);
    }
  }, []);

  useEffect(() => {
    void refreshDemoUsers();
  }, [refreshDemoUsers]);

  const login = useCallback(
    async (
      username: string,
      password: string
    ): Promise<UserProfile> => {
      const response = await walletApi.login(username, password);

      if (!response.accessToken || !response.user) {
        throw new Error('Login response does not contain a valid access token.');
      }

      // Save JWT token for Axios Authorization header.
      localStorage.setItem(
        ACCESS_TOKEN_STORAGE_KEY,
        response.accessToken
      );

      // Save authenticated user profile.
      persistUser(response.user);

      return response.user;
    },
    [persistSession]
  );

  const logout = useCallback(() => {
    persistSession(null);
    showToast('Signed out successfully', 'info');
  }, [persistSession, showToast]);

  const setSessionUser = useCallback(
    (auth: AuthResponse) => {
      persistSession(auth);
    },
    [persistSession]
  );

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
