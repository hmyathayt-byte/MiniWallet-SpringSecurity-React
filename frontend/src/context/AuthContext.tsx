import React, { createContext, useCallback, useContext, useEffect, useState } from 'react';
import { DEMO_USER_STORAGE_KEY } from '../api/axiosClient';
import { walletApi } from '../api/walletApi';
import type { UserProfile } from '../types/models';
import { useToast } from './ToastContext';

interface AuthContextValue {
  user: UserProfile | null;
  demoUsers: UserProfile[];
  loadingDemoUsers: boolean;
  login: (username: string, password: string) => Promise<UserProfile>;
  logout: () => void;
  setSessionUser: (user: UserProfile) => void;
  switchDemoUser: (usernameOrId: string | number) => Promise<void>;
  refreshDemoUsers: () => Promise<UserProfile[]>;
}

const AuthContext = createContext<AuthContextValue | undefined>(undefined);

function readStoredUser(): UserProfile | null {
  try {
    const raw = localStorage.getItem(DEMO_USER_STORAGE_KEY);
    if (!raw) return null;
    return JSON.parse(raw) as UserProfile;
  } catch {
    return null;
  }
}

export const AuthProvider: React.FC<{ children: React.ReactNode }> = ({ children }) => {
  const [user, setUser] = useState<UserProfile | null>(() => readStoredUser());
  const [demoUsers, setDemoUsers] = useState<UserProfile[]>([]);
  const [loadingDemoUsers, setLoadingDemoUsers] = useState(true);
  const { showToast } = useToast();

  const persistUser = useCallback((nextUser: UserProfile | null) => {
    setUser(nextUser);
    if (nextUser) {
      localStorage.setItem(DEMO_USER_STORAGE_KEY, JSON.stringify(nextUser));
    } else {
      localStorage.removeItem(DEMO_USER_STORAGE_KEY);
    }
  }, []);

  const refreshDemoUsers = useCallback(async (): Promise<UserProfile[]> => {
    try {
      const list = await walletApi.getDemoUsers();
      setDemoUsers(list);
      // Sync current stored user with latest backend profile if found
      setUser((current) => {
        const fallbackAlice = list.find((u) => u.username === 'alice') ?? list[0] ?? null;
        const target = current
          ? list.find((u) => u.id === current.id || u.username === current.username) ?? fallbackAlice
          : fallbackAlice;
        if (target) {
          localStorage.setItem(DEMO_USER_STORAGE_KEY, JSON.stringify(target));
        }
        return target;
      });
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
    async (username: string, password: string): Promise<UserProfile> => {
      const loggedIn = await walletApi.login(username, password);
      persistUser(loggedIn);
      return loggedIn;
    },
    [persistUser]
  );

  const logout = useCallback(() => {
    persistUser(null);
    showToast('Signed out of local dev session', 'info');
  }, [persistUser, showToast]);

  const setSessionUser = useCallback(
    (profile: UserProfile) => {
      persistUser(profile);
    },
    [persistUser]
  );

  const switchDemoUser = useCallback(
    async (usernameOrId: string | number) => {
      let list = demoUsers;
      if (list.length === 0) {
        list = await refreshDemoUsers();
      }
      const match = list.find(
        (u) => u.username === usernameOrId || String(u.id) === String(usernameOrId)
      );
      if (match) {
        persistUser(match);
        showToast(`Switched Dev Persona to ${match.username} (${match.role})`, 'info');
      }
    },
    [demoUsers, persistUser, refreshDemoUsers, showToast]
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
