
import React, {
  createContext,
  useCallback,
  useContext,
  useEffect,
  useState,
} from 'react';

import {
  ACCESS_TOKEN_STORAGE_KEY,
  DEMO_USER_STORAGE_KEY,
} from '../api/axiosClient';

import { walletApi } from '../api/walletApi';

import type {
  AuthResponse,
  UserProfile,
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

  const persistSession = useCallback((auth: AuthResponse | null) => {
    if (auth) {
      setUser(auth.user);

      localStorage.setItem(
        DEMO_USER_STORAGE_KEY,
        JSON.stringify(auth.user)
      );

      localStorage.setItem(
        ACCESS_TOKEN_STORAGE_KEY,
        auth.accessToken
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
      setDemoUsers(list);
      return list;
    } catch {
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
      const auth = await walletApi.login(username, password);

      persistSession(auth);

      return auth.user;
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
        'Please sign in with the selected demo account.',
        'info'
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
