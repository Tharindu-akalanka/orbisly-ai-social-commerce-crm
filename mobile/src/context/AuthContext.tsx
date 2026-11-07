import React, { createContext, useContext, useState, useEffect } from 'react';
import { AppUser } from '../types';
import { Storage } from '../services/storage';
import { Api, getApiBaseUrl, setApiBaseUrl } from '../services/api';

interface AuthContextType {
  user: AppUser | null;
  token: string | null;
  isAuthenticated: boolean;
  isLoading: boolean;
  baseUrl: string;
  updateBaseUrl: (url: string) => Promise<void>;
  login: (email: string, password: string) => Promise<void>;
  register: (details: {
    businessName: string;
    ownerName: string;
    ownerEmail: string;
    password: string;
  }) => Promise<void>;
  logout: () => Promise<void>;
}

const AuthContext = createContext<AuthContextType | undefined>(undefined);

export const AuthProvider: React.FC<{ children: React.ReactNode }> = ({ children }) => {
  const [user, setUser] = useState<AppUser | null>(null);
  const [token, setToken] = useState<string | null>(null);
  const [isLoading, setIsLoading] = useState<boolean>(true);
  const [baseUrl, setBaseUrlState] = useState<string>('http://localhost:8080/api/v1');

  useEffect(() => {
    async function restoreSession() {
      try {
        const savedUrl = await getApiBaseUrl();
        setBaseUrlState(savedUrl);

        const savedToken = await Storage.getToken();
        const savedUserJson = await Storage.getUser();

        if (savedToken && savedUserJson) {
          setToken(savedToken);
          setUser(JSON.parse(savedUserJson));
        }
      } catch (err) {
        console.warn('Failed to restore session:', err);
      } finally {
        setIsLoading(false);
      }
    }

    restoreSession();
  }, []);

  const login = async (email: string, password: string) => {
      const res = await Api.auth.login(email, password);
      setToken(res.token);
      setUser(res.user);
  };

  const register = async (details: {
    businessName: string;
    ownerName: string;
    ownerEmail: string;
    password: string;
  }) => {
      const res = await Api.auth.register(details);
      setToken(res.token);
      setUser(res.user);
  };

  const logout = async () => {
    setIsLoading(true);
    try {
      await Api.auth.logout();
    } finally {
      setToken(null);
      setUser(null);
      setIsLoading(false);
    }
  };

  const updateBaseUrl = async (url: string) => {
    await setApiBaseUrl(url);
    setBaseUrlState(url);
  };

  return (
    <AuthContext.Provider
      value={{
        user,
        token,
        isAuthenticated: !!token && !!user,
        isLoading,
        baseUrl,
        updateBaseUrl,
        login,
        register,
        logout,
      }}
    >
      {children}
    </AuthContext.Provider>
  );
};

export const useAuth = () => {
  const context = useContext(AuthContext);
  if (!context) {
    throw new Error('useAuth must be used within an AuthProvider');
  }
  return context;
};
