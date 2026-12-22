
import axiosClient, { API_BASE_URL } from './axiosClient';

import type {
  AccountStatus,
  AdminUserWallet,
  AuthResponse,
  BusinessOverview,
  OtpDispatchResponse,

  SecurityEvent,
  SecurityOverview,
  Severity,
  TransactionRecord,
  UserProfile,
  UserProfitSummary,
  WalletInfo,
  WalletStatus,
} from '../types/models';
export const walletApi = {
  // Auth
  getDemoUsers: async (): Promise<UserProfile[]> => {
    const res = await axiosClient.get<UserProfile[]>('/api/auth/demo-users');
    return res.data;
  },

  login: async (
    username: string,
    password: string
  ): Promise<AuthResponse> => {
    const res = await axiosClient.post<AuthResponse>(
      '/api/auth/login',
      { username, password }
    );
    return res.data;
  },

  sendSignupOtp: async (payload: {
    username: string;
    email: string;
    fullName: string;
    password: string;
  }): Promise<OtpDispatchResponse> => {
    const res = await axiosClient.post<OtpDispatchResponse>(
      '/api/auth/register/send-otp',
      payload
    );
    return res.data;
  },

  register: async (payload: {
    username: string;
    email: string;
    fullName: string;
    password: string;
    otpCode: string;
  }): Promise<UserProfile> => {
    const res = await axiosClient.post<UserProfile>(
      '/api/auth/register',
      payload
    );
    return res.data;
  },

  sendForgotPasswordOtp: async (
    email: string
  ): Promise<OtpDispatchResponse> => {
    const res = await axiosClient.post<OtpDispatchResponse>(
      '/api/auth/forgot-password/send-otp',
      { email }
    );
    return res.data;
  },

  verifyForgotPasswordOtp: async (
    email: string,
    otpCode: string
  ): Promise<{ message: string }> => {
    const res = await axiosClient.post<{ message: string }>(
      '/api/auth/forgot-password/verify-otp',
      { email, otpCode }
    );
    return res.data;
  },

  resetPassword: async (
    email: string,
    otpCode: string,
    newPassword: string
  ): Promise<{ message: string }> => {
    const res = await axiosClient.post<{ message: string }>(
      '/api/auth/forgot-password/reset',
      { email, otpCode, newPassword }
    );
    return res.data;
  },

  // Consumer Wallet
  getWalletByUserId: async (userId: number): Promise<WalletInfo> => {
    const res = await axiosClient.get<WalletInfo>(
      `/api/wallet/user/${userId}`
    );
    return res.data;
  },

  getWalletTransactions: async (
    walletId: number
  ): Promise<TransactionRecord[]> => {
    const res = await axiosClient.get<TransactionRecord[]>(
      `/api/wallet/${walletId}/transactions`
    );
    return res.data;
  },

  submitLocalDeposit: async (payload: {
    walletId: number;
    amount: number;
    paymentMethod: string;
    last6Digits: string;
    description: string;
    receiptFile: File;
  }): Promise<TransactionRecord> => {
    const formData = new FormData();

    formData.append('walletId', String(payload.walletId));
    formData.append('amount', payload.amount.toFixed(2));
    formData.append('paymentMethod', payload.paymentMethod);
    formData.append('last6Digits', payload.last6Digits);

    if (payload.description) {
      formData.append('description', payload.description);
    }

    formData.append('receipt', payload.receiptFile);

    const res = await axiosClient.post<TransactionRecord>(
      '/api/wallet/deposit',
      formData,
      {
        headers: { 'Content-Type': 'multipart/form-data' },
      }
    );

    return res.data;
  },

  transfer: async (payload: {
    senderWalletId: number;
    recipientWalletNumber: string;
    amount: number;
    description?: string;
    idempotencyKey?: string;
  }): Promise<TransactionRecord> => {
    const res = await axiosClient.post<TransactionRecord>(
      '/api/wallet/transfer',
      payload
    );
    return res.data;
  },

  getReceiptImageUrl: (relativeOrId: string | number): string => {
    if (typeof relativeOrId === 'number') {
      return `${API_BASE_URL}/api/wallet/transactions/${relativeOrId}/receipt`;
    }

    if (relativeOrId.startsWith('http')) {
      return relativeOrId;
    }

    return `${API_BASE_URL}${relativeOrId}`;
  },

  // Business / Platform Owner Portal
  getBusinessOverview: async (): Promise<BusinessOverview> => {
    const res = await axiosClient.get<BusinessOverview>(
      '/api/business/overview'
    );
    return res.data;
  },

  getProfitByUser: async (params: {
    sortBy?: string;
    sortDir?: 'asc' | 'desc';
    search?: string;
  }): Promise<UserProfitSummary[]> => {
    const res = await axiosClient.get<UserProfitSummary[]>(
      '/api/business/profit-by-user',
      { params }
    );
    return res.data;
  },

  getBusinessTransactions: async (params: {
    status?: string;
    type?: string;
    userId?: number | null;
    search?: string;
    startDate?: string;
    endDate?: string;
    sortBy?: string;
    sortDir?: 'asc' | 'desc';
  }): Promise<TransactionRecord[]> => {
    const cleanParams: Record<string, string | number> = {};

    if (params.status && params.status !== 'ALL') {
      cleanParams.status = params.status;
    }

    if (params.type && params.type !== 'ALL') {
      cleanParams.type = params.type;
    }

    if (params.userId) {
      cleanParams.userId = params.userId;
    }

    if (params.search) {
      cleanParams.search = params.search;
    }

    if (params.startDate) {
      cleanParams.startDate = params.startDate;
    }

    if (params.endDate) {
      cleanParams.endDate = params.endDate;
    }

    if (params.sortBy) {
      cleanParams.sortBy = params.sortBy;
    }

    if (params.sortDir) {
      cleanParams.sortDir = params.sortDir;
    }

    const res = await axiosClient.get<TransactionRecord[]>(
      '/api/business/transactions',
      { params: cleanParams }
    );

    return res.data;
  },

  toggleTransactionFlag: async (
    transactionId: number
  ): Promise<TransactionRecord> => {
    const res = await axiosClient.patch<TransactionRecord>(
      `/api/business/transactions/${transactionId}/flag`
    );
    return res.data;
  },

  getBusinessDeposits: async (
    status: string,
    search?: string
  ): Promise<TransactionRecord[]> => {
    const res = await axiosClient.get<TransactionRecord[]>(
      '/api/business/deposits',
      {
        params: { status, search: search || undefined },
      }
    );
    return res.data;
  },

  confirmDeposit: async (
    transactionId: number
  ): Promise<TransactionRecord> => {
    const res = await axiosClient.patch<TransactionRecord>(
      `/api/business/deposits/${transactionId}/confirm`
    );
    return res.data;
  },

  declineDeposit: async (
    transactionId: number,
    reason: string
  ): Promise<TransactionRecord> => {
    const res = await axiosClient.patch<TransactionRecord>(
      `/api/business/deposits/${transactionId}/decline`,
      { reason }
    );
    return res.data;
  },

  // Security Admin Portal
  getSecurityOverview: async (): Promise<SecurityOverview> => {
    const res = await axiosClient.get<SecurityOverview>(
      '/api/admin/security/overview'
    );
    return res.data;
  },

  getSecurityEvents: async (params: {
    severity?: string;
    eventType?: string;
  }): Promise<SecurityEvent[]> => {
    const res = await axiosClient.get<SecurityEvent[]>(
      '/api/admin/security/events',
      { params }
    );
    return res.data;
  },

  simulateSecurityEvent: async (payload?: {
    eventType?: string;
    severity?: Severity;
    username?: string;
    ipAddress?: string;
    endpoint?: string;
    details?: string;
  }): Promise<SecurityEvent> => {
    const res = await axiosClient.post<SecurityEvent>(
      '/api/admin/security/events/simulate',
      payload ?? {}
    );
    return res.data;
  },

  getAdminUsers: async (): Promise<AdminUserWallet[]> => {
    const res = await axiosClient.get<AdminUserWallet[]>(
      '/api/admin/security/users'
    );
    return res.data;
  },

  updateUserAccountStatus: async (
    userId: number,
    status: AccountStatus
  ): Promise<AdminUserWallet> => {
    const res = await axiosClient.patch<AdminUserWallet>(
      `/api/admin/security/users/${userId}/status`,
      { status }
    );
    return res.data;
  },

  updateWalletStatus: async (
    walletId: number,
    status: WalletStatus
  ): Promise<AdminUserWallet> => {
    const res = await axiosClient.patch<AdminUserWallet>(
      `/api/admin/security/wallets/${walletId}/status`,
      { status }
    );
    return res.data;
  },

     // Actual PDF / CSV exports

  exportTransactionsPdf: async (params: {
    userId?: number;
    startDate?: string;
    endDate?: string;
    status?: string;
    type?: string;
  } = {}): Promise<Blob> => {
    const cleanParams: Record<string, string | number> = {};

    if (params.userId !== undefined) {
      cleanParams.userId = params.userId;
    }

    if (params.startDate) {
      cleanParams.startDate = params.startDate;
    }

    if (params.endDate) {
      cleanParams.endDate = params.endDate;
    }

    if (params.status && params.status !== 'ALL') {
      cleanParams.status = params.status;
    }

    if (params.type && params.type !== 'ALL') {
      cleanParams.type = params.type;
    }

    const res = await axiosClient.get<Blob>(
      '/api/reports/transactions/export',
      {
        params: cleanParams,
        responseType: 'blob',
      }
    );

    return res.data;
  },

  exportTransactionsCsv: async (params: {
    userId?: number;
    startDate?: string;
    endDate?: string;
    status?: string;
    type?: string;
    search?: string;
    sortBy?: string;
    sortDir?: 'asc' | 'desc';
  } = {}): Promise<Blob> => {
    const cleanParams: Record<string, string | number> = {
      format: 'csv',
    };

    if (params.userId !== undefined) {
      cleanParams.userId = params.userId;
    }

    if (params.startDate) {
      cleanParams.startDate = params.startDate;
    }

    if (params.endDate) {
      cleanParams.endDate = params.endDate;
    }

    if (params.status && params.status !== 'ALL') {
      cleanParams.status = params.status;
    }

    if (params.type && params.type !== 'ALL') {
      cleanParams.type = params.type;
    }

    if (params.search) {
      cleanParams.search = params.search;
    }

    if (params.sortBy) {
      cleanParams.sortBy = params.sortBy;
    }

    if (params.sortDir) {
      cleanParams.sortDir = params.sortDir;
    }

    const res = await axiosClient.get<Blob>(
      '/api/reports/transactions/export',
      {
        params: cleanParams,
        responseType: 'blob',
      }
    );

    return res.data;
  },

  exportProfitCsv: async (): Promise<Blob> => {
    const res = await axiosClient.get<Blob>(
      '/api/reports/profit-by-user/export',
      {
        params: { format: 'csv' },
        responseType: 'blob',
      }
    );

    return res.data;
  },

  exportProfitPdf: async (): Promise<Blob> => {
    const res = await axiosClient.get<Blob>(
      '/api/reports/profit-by-user/export',
      {
        params: { format: 'pdf' },
        responseType: 'blob',
      }
    );

    return res.data;
  },
}
