
export type Role = 'ROLE_USER' | 'ROLE_BUSINESS' | 'ROLE_SEC_ADMIN';

export type AuthProvider =
  | 'LOCAL'
  | 'OIDC'
  | 'LDAP'
  | 'SAML'
  | 'KERBEROS';

export type AccountStatus = 'ACTIVE' | 'LOCKED' | 'BANNED';

export type WalletStatus = 'ACTIVE' | 'FROZEN';

export type TransactionType = 'DEPOSIT' | 'TRANSFER';

export type TransactionStatus =
  | 'PENDING'
  | 'COMPLETED'
  | 'FLAGGED'
  | 'FAILED'
  | 'DECLINED';

export type Severity = 'LOW' | 'MEDIUM' | 'HIGH' | 'CRITICAL';

export interface UserProfile {
  id: number;
  username: string;
  email: string;
  fullName: string;
  role: Role;
  authProvider: AuthProvider;
  accountStatus: AccountStatus;
  walletId: number | null;
  walletNumber: string | null;
  currency: string;
  walletStatus: WalletStatus | null;
  balance: number;
  createdAt: string;
}

/** JWT login response from the backend */
export interface AuthResponse {
  accessToken: string;
  tokenType: string;
  expiresIn: number;
  user: UserProfile;
}

export interface OtpDispatchResponse {
  message: string;
  email: string;
  purpose: string;
  expiresInSeconds: number;
  devOtpPreview?: string;
}

export interface WalletInfo {
  id: number;
  userId: number;
  username: string;
  fullName: string;
  walletNumber: string;
  balance: number;
  currency: string;
  status: WalletStatus;
  isPlatformWallet: boolean;
  updatedAt: string;
}

export interface TransactionRecord {
  id: number;
  referenceCode: string;
  type: TransactionType;
  status: TransactionStatus;
  amount: number;
  platformFee: number;
  netAmount: number;
  currency: string;
  description: string | null;
  senderWalletId: number | null;
  senderWalletNumber: string | null;
  senderUsername: string | null;
  receiverWalletId: number;
  receiverWalletNumber: string;
  receiverUsername: string;
  attributedUserId: number;
  attributedUsername: string;
  attributedFullName: string;
  paymentMethod: string | null;
  externalTxLast6: string | null;
  hasReceipt: boolean;
  receiptUrl: string | null;
  declineReason: string | null;
  reviewedBy: string | null;
  reviewedAt: string | null;
  createdAt: string;
}

export interface BusinessOverview {
  platformName: string;
  taxId: string;
  feeRate: number;
  currency: string;
  ownerUsername: string;
  ownerWalletNumber: string;
  ownerWalletBalance: number;
  totalLifetimeProfit: number;
  totalVolumeProcessed: number;
  totalTransactionCount: number;
  pendingDepositCount: number;
  flaggedTransactionCount: number;
}

export interface UserProfitSummary {
  userId: number;
  username: string;
  fullName: string;
  walletNumber: string;
  walletStatus: WalletStatus | null;
  accountStatus: AccountStatus;
  transactionCount: number;
  totalVolume: number;
  totalProfit: number;
  avgFeePerTx: number;
  lastTransactionAt: string | null;
}

export interface SecurityOverview {
  totalAlerts: number;
  criticalAlerts: number;
  highAlerts: number;
  lockedOrBannedUsers: number;
  frozenWallets: number;
}

export interface SecurityEvent {
  id: number;
  eventType: string;
  severity: Severity;
  username: string;
  ipAddress: string;
  endpoint: string;
  details: string;
  createdAt: string;
}

export interface AdminUserWallet {
  userId: number;
  username: string;
  email: string;
  fullName: string;
  role: Role;
  authProvider: AuthProvider;
  accountStatus: AccountStatus;
  failedLoginAttempts: number;
  walletId: number | null;
  walletNumber: string | null;
  walletStatus: WalletStatus | null;
  balance: number | null;
  currency: string;
  createdAt: string;
}

export interface ReportNotImplementedResponse {
  message: string;
  reportType: string;
  format: string;
  recordCount: number;
}
export interface AuthResponse {
  accessToken: string;
  tokenType: string;
  expiresIn: number;
  user: UserProfile;
}