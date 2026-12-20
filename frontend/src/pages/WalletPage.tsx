import React, { useCallback, useEffect, useMemo, useState } from 'react';
import {
  AlertCircle,
  ArrowDownLeft,
  ArrowUpRight,
  Check,
  Copy,
  Eye,
  RefreshCw,
  Send,
  UploadCloud,
  Wallet as WalletIcon,
} from 'lucide-react';
import { Link } from 'react-router-dom';
import { walletApi } from '../api/walletApi';
import { ReceiptModal } from '../components/ReceiptModal';
import { useAuth } from '../context/AuthContext';
import { useToast } from '../context/ToastContext';
import type { TransactionRecord, WalletInfo } from '../types/models';
import {
  calculateTransferFee,
  extractApiError,
  formatDateTime,
  formatMmk,
} from '../utils/formatters';
import './WalletPage.css';

const LOCAL_PAYMENT_METHODS = ['KBZPay', 'WavePay', 'CB Pay', 'AYA Pay', 'UAB Pay'];

export const WalletPage: React.FC = () => {
  const { user, demoUsers, switchDemoUser } = useAuth();
  const { showToast } = useToast();

  const [wallet, setWallet] = useState<WalletInfo | null>(null);
  const [transactions, setTransactions] = useState<TransactionRecord[]>([]);
  const [loading, setLoading] = useState(false);
  const [copied, setCopied] = useState(false);
  const [selectedReceiptTx, setSelectedReceiptTx] = useState<TransactionRecord | null>(null);

  // Local Deposit Form State
  const [paymentMethod, setPaymentMethod] = useState('KBZPay');
  const [depositAmount, setDepositAmount] = useState('100000');
  const [last6Digits, setLast6Digits] = useState('');
  const [depositNote, setDepositNote] = useState('');
  const [receiptFile, setReceiptFile] = useState<File | null>(null);
  const [receiptPreviewUrl, setReceiptPreviewUrl] = useState<string | null>(null);
  const [depositSubmitting, setDepositSubmitting] = useState(false);
  const [depositError, setDepositError] = useState<string | null>(null);

  // Send Money Form State
  const [recipientWalletNumber, setRecipientWalletNumber] = useState('');
  const [transferAmount, setTransferAmount] = useState('25000');
  const [transferNote, setTransferNote] = useState('');
  const [transferSubmitting, setTransferSubmitting] = useState(false);
  const [transferError, setTransferError] = useState<string | null>(null);

  const loadWalletData = useCallback(async () => {
    if (!user) return;
    if (!user.walletId) {
      setWallet(null);
      setTransactions([]);
      return;
    }
    setLoading(true);
    try {
      const w = await walletApi.getWalletByUserId(user.id);
      setWallet(w);
      const txs = await walletApi.getWalletTransactions(w.id);
      setTransactions(txs);
    } catch (err) {
      showToast(extractApiError(err, 'Failed to load wallet'), 'error');
    } finally {
      setLoading(false);
    }
  }, [user, showToast]);

  useEffect(() => {
    void loadWalletData();
  }, [loadWalletData]);

  useEffect(() => {
    return () => {
      if (receiptPreviewUrl) {
        URL.revokeObjectURL(receiptPreviewUrl);
      }
    };
  }, [receiptPreviewUrl]);

  const parsedDepositAmount = useMemo(() => {
    const num = Number(depositAmount);
    return Number.isFinite(num) && num > 0 ? num : 0;
  }, [depositAmount]);

  const parsedTransferAmount = useMemo(() => {
    const num = Number(transferAmount);
    return Number.isFinite(num) && num > 0 ? num : 0;
  }, [transferAmount]);

  const transferFeePreview = useMemo(
    () => calculateTransferFee(parsedTransferAmount),
    [parsedTransferAmount]
  );

  const transferTotalDebit = parsedTransferAmount + transferFeePreview;

  const quickRecipients = useMemo(
    () =>
      demoUsers.filter(
        (d) =>
          d.role === 'ROLE_USER' &&
          d.walletNumber &&
          d.walletNumber !== wallet?.walletNumber
      ),
    [demoUsers, wallet?.walletNumber]
  );

  const handleCopyWalletNumber = async () => {
    if (!wallet?.walletNumber) return;
    try {
      await navigator.clipboard.writeText(wallet.walletNumber);
      setCopied(true);
      showToast(`Copied wallet number ${wallet.walletNumber}`, 'success');
      window.setTimeout(() => setCopied(false), 1800);
    } catch {
      showToast('Clipboard permission unavailable', 'warning');
    }
  };

  const handleReceiptChange = (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0] ?? null;
    if (receiptPreviewUrl) {
      URL.revokeObjectURL(receiptPreviewUrl);
    }
    setReceiptFile(file);
    setReceiptPreviewUrl(file ? URL.createObjectURL(file) : null);
  };

  const handleDepositSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!wallet) return;
    setDepositError(null);

    if (!receiptFile) {
      setDepositError('Please upload your local payment transaction photo / screenshot.');
      return;
    }
    if (!/^\d{6}$/.test(last6Digits.trim())) {
      setDepositError('Please enter the exact last 6 digits of your local transaction ID.');
      return;
    }

    setDepositSubmitting(true);
    try {
      await walletApi.submitLocalDeposit({
        walletId: wallet.id,
        amount: parsedDepositAmount,
        paymentMethod,
        last6Digits: last6Digits.trim(),
        description: depositNote.trim(),
        receiptFile,
      });
      showToast(
        `Deposit of ${formatMmk(parsedDepositAmount)} submitted! Awaiting Platform Owner confirmation.`,
        'success'
      );
      setLast6Digits('');
      setDepositNote('');
      setReceiptFile(null);
      if (receiptPreviewUrl) {
        URL.revokeObjectURL(receiptPreviewUrl);
        setReceiptPreviewUrl(null);
      }
      await loadWalletData();
    } catch (err) {
      setDepositError(extractApiError(err, 'Failed to submit deposit request'));
    } finally {
      setDepositSubmitting(false);
    }
  };

  const handleTransferSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!wallet) return;
    setTransferError(null);

    if (wallet.status === 'FROZEN') {
      setTransferError('Your wallet is FROZEN. Transfers are blocked until unfrozen by Security Admin.');
      return;
    }

    setTransferSubmitting(true);
    try {
      await walletApi.transfer({
        senderWalletId: wallet.id,
        recipientWalletNumber: recipientWalletNumber.trim(),
        amount: parsedTransferAmount,
        description: transferNote.trim() || undefined,
      });
      showToast(
        `Sent ${formatMmk(parsedTransferAmount)} (+ ${formatMmk(transferFeePreview)} platform fee)`,
        'success'
      );
      setTransferNote('');
      await loadWalletData();
    } catch (err) {
      setTransferError(extractApiError(err, 'Transfer failed'));
    } finally {
      setTransferSubmitting(false);
    }
  };

  const renderStatusBadge = (status: TransactionRecord['status']) => {
    switch (status) {
      case 'COMPLETED':
        return <span className="badge badge-emerald">Completed</span>;
      case 'PENDING':
        return <span className="badge badge-amber">Pending Owner</span>;
      case 'FLAGGED':
        return <span className="badge badge-red">Flagged</span>;
      case 'DECLINED':
        return <span className="badge badge-red">Declined</span>;
      default:
        return <span className="badge badge-muted">{status}</span>;
    }
  };

  if (!user) {
    return (
      <div className="card" style={{ maxWidth: 520, margin: '40px auto', textAlign: 'center' }}>
        <h2>No Active Session</h2>
        <p className="card-subtitle" style={{ margin: '8px 0 18px' }}>
          Select a persona from the top-right Dev Persona Switcher or sign in.
        </p>
        <Link to="/login" className="btn btn-primary">
          Go to Sign In
        </Link>
      </div>
    );
  }

  if (!wallet && !loading) {
    return (
      <div className="card" style={{ maxWidth: 640, margin: '28px auto' }}>
        <div className="card-header">
          <div className="card-title">
            <WalletIcon size={18} />
            <span>No Consumer Wallet Attached</span>
          </div>
          <span className="badge badge-muted">{user.role}</span>
        </div>
        <p style={{ color: 'var(--text-secondary)', marginBottom: 16 }}>
          Persona <strong>{user.username}</strong> does not have a consumer MMK wallet. Switch to a
          standard user persona to test local MMK deposits and peer-to-peer transfers:
        </p>
        <div className="header-actions">
          <button type="button" className="btn btn-primary" onClick={() => switchDemoUser('alice')}>
            Switch to alice
          </button>
          <button type="button" className="btn btn-secondary" onClick={() => switchDemoUser('bob')}>
            Switch to bob
          </button>
          <button
            type="button"
            className="btn btn-secondary"
            onClick={() => switchDemoUser('charlie')}
          >
            Switch to charlie
          </button>
        </div>
      </div>
    );
  }

  return (
    <div>
      <div className="page-header">
        <div className="page-title-group">
          <h1>
            <WalletIcon size={24} />
            <span>Consumer Wallet Portal</span>
          </h1>
          <p>
            MMK-only wallet for {user.fullName} (@{user.username}) • 0% deposit fee • 0.5% transfer fee
          </p>
        </div>
        <div className="header-actions">
          <button
            type="button"
            className="btn btn-secondary"
            onClick={() => void loadWalletData()}
            disabled={loading}
          >
            <RefreshCw size={15} />
            <span>{loading ? 'Refreshing...' : 'Refresh'}</span>
          </button>
        </div>
      </div>

      {wallet && (
        <section className="wallet-hero">
          <div className="wallet-hero-left">
            <div className="wallet-hero-eyebrow">
              <span>Available Balance</span>
              <span>•</span>
              <span className="badge badge-sky">{wallet.currency} ONLY</span>
              {wallet.isPlatformWallet && (
                <>
                  <span>•</span>
                  <span className="badge badge-violet">Platform Owner Revenue Wallet</span>
                </>
              )}
            </div>
            <div className="wallet-balance-value">{formatMmk(wallet.balance)}</div>
            <div className="wallet-number-row">
              <div className="wallet-number-pill">
                <span>{wallet.walletNumber}</span>
                <button
                  type="button"
                  className="btn btn-ghost btn-sm"
                  onClick={handleCopyWalletNumber}
                  title="Copy wallet number"
                >
                  {copied ? <Check size={14} /> : <Copy size={14} />}
                  <span>{copied ? 'Copied' : 'Copy'}</span>
                </button>
              </div>
            </div>
          </div>

          <div className="wallet-hero-right">
            <span
              className={`badge ${
                wallet.status === 'ACTIVE' ? 'badge-emerald' : 'badge-red'
              }`}
            >
              Wallet: {wallet.status}
            </span>
            <span
              className={`badge ${
                user.accountStatus === 'ACTIVE' ? 'badge-emerald' : 'badge-red'
              }`}
            >
              Account: {user.accountStatus}
            </span>
            <span className="form-hint">Updated {formatDateTime(wallet.updatedAt)}</span>
          </div>
        </section>
      )}

      {wallet?.isPlatformWallet && (
        <div className="alert-banner alert-info" style={{ marginBottom: 20 }}>
          <AlertCircle size={18} />
          <div>
            You are viewing the Platform Owner revenue wallet (<strong>{wallet.walletNumber}</strong>).
            It automatically collects 0.5% transfer fees. To verify pending user deposits or inspect
            profit analytics, open the <Link to="/business">Platform Owner Portal</Link>.
          </div>
        </div>
      )}

      {wallet && !wallet.isPlatformWallet && (
        <div className="wallet-forms-grid">
          {/* Local Payment Deposit Form */}
          <section className="card">
            <div className="card-header">
              <div>
                <h2 className="card-title">
                  <ArrowDownLeft size={18} style={{ color: 'var(--accent-emerald)' }} />
                  <span>Local Payment Deposit (MMK)</span>
                </h2>
                <p className="card-subtitle">
                  Upload last 6 digits &amp; receipt photo for Business Owner approval
                </p>
              </div>
              <span className="badge badge-emerald">0% Deposit Fee</span>
            </div>

            {depositError && (
              <div className="alert-banner alert-error" style={{ marginBottom: 14 }}>
                <AlertCircle size={16} />
                <span>{depositError}</span>
              </div>
            )}

            <form className="form-stack" onSubmit={handleDepositSubmit}>
              <div className="form-row">
                <div className="form-group">
                  <label className="form-label" htmlFor="dep-method">
                    Local Payment Method
                  </label>
                  <select
                    id="dep-method"
                    className="form-select"
                    value={paymentMethod}
                    onChange={(e) => setPaymentMethod(e.target.value)}
                  >
                    {LOCAL_PAYMENT_METHODS.map((m) => (
                      <option key={m} value={m}>
                        {m}
                      </option>
                    ))}
                  </select>
                </div>

                <div className="form-group">
                  <label className="form-label" htmlFor="dep-amount">
                    Amount (MMK)
                  </label>
                  <input
                    id="dep-amount"
                    type="number"
                    min="100"
                    step="0.01"
                    className="form-input mono"
                    value={depositAmount}
                    onChange={(e) => setDepositAmount(e.target.value)}
                    required
                  />
                </div>
              </div>

              <div className="form-row">
                <div className="form-group">
                  <label className="form-label" htmlFor="dep-last6">
                    Last 6 Digits of Tx ID
                  </label>
                  <input
                    id="dep-last6"
                    className="form-input mono"
                    value={last6Digits}
                    onChange={(e) => setLast6Digits(e.target.value.replace(/\D/g, '').slice(0, 6))}
                    placeholder="e.g. 482910"
                    maxLength={6}
                    required
                  />
                </div>

                <div className="form-group">
                  <label className="form-label" htmlFor="dep-note">
                    Note (Optional)
                  </label>
                  <input
                    id="dep-note"
                    className="form-input"
                    value={depositNote}
                    onChange={(e) => setDepositNote(e.target.value)}
                    placeholder="e.g. Wallet reload"
                  />
                </div>
              </div>

              <div className="form-group">
                <label className="form-label">Transaction Receipt Photo</label>
                <div className="file-dropzone">
                  <input
                    type="file"
                    accept="image/png,image/jpeg,image/webp"
                    onChange={handleReceiptChange}
                  />
                  {receiptPreviewUrl ? (
                    <>
                      <img src={receiptPreviewUrl} alt="Receipt preview" className="receipt-thumb" />
                      <span className="form-hint">
                        {receiptFile?.name} (click to replace)
                      </span>
                    </>
                  ) : (
                    <>
                      <UploadCloud size={22} style={{ color: 'var(--accent-sky)' }} />
                      <span>Click or drop PNG / JPG / WEBP payment screenshot</span>
                      <span className="form-hint">Max 5MB • Sent to Platform Owner for review</span>
                    </>
                  )}
                </div>
              </div>

              <div className="preview-box">
                <div className="preview-row">
                  <span>Deposit Principal</span>
                  <span className="mono">{formatMmk(parsedDepositAmount)}</span>
                </div>
                <div className="preview-row">
                  <span>Deposit Fee</span>
                  <span className="mono" style={{ color: 'var(--accent-emerald)' }}>
                    0.00 MMK (Free)
                  </span>
                </div>
                <div className="preview-row total">
                  <span>Net Credited Upon Confirmation</span>
                  <span className="mono" style={{ color: 'var(--accent-emerald)' }}>
                    {formatMmk(parsedDepositAmount)}
                  </span>
                </div>
                <div className="form-hint">
                  Status starts as <strong>PENDING</strong> until Platform Owner confirms payment.
                </div>
              </div>

              <button
                type="submit"
                className="btn btn-emerald"
                disabled={depositSubmitting || wallet.status === 'FROZEN'}
              >
                <UploadCloud size={16} />
                <span>{depositSubmitting ? 'Submitting Proof...' : 'Submit Deposit for Approval'}</span>
              </button>
            </form>
          </section>

          {/* Send Money (Transfer) Form */}
          <section className="card">
            <div className="card-header">
              <div>
                <h2 className="card-title">
                  <Send size={18} style={{ color: 'var(--accent-sky)' }} />
                  <span>Send Money (MMK Transfer)</span>
                </h2>
                <p className="card-subtitle">
                  Instant P2P transfer with automatic 0.5% platform fee to owner
                </p>
              </div>
              <span className="badge badge-sky">0.5% Fee</span>
            </div>

            {transferError && (
              <div className="alert-banner alert-error" style={{ marginBottom: 14 }}>
                <AlertCircle size={16} />
                <span>{transferError}</span>
              </div>
            )}

            <form className="form-stack" onSubmit={handleTransferSubmit}>
              <div className="form-group">
                <label className="form-label" htmlFor="trf-recipient">
                  Recipient Wallet Number
                </label>
                <input
                  id="trf-recipient"
                  className="form-input mono"
                  value={recipientWalletNumber}
                  onChange={(e) => setRecipientWalletNumber(e.target.value)}
                  placeholder="MW-100002"
                  required
                />
                {quickRecipients.length > 0 && (
                  <div className="quick-recipients">
                    <span className="form-hint">Quick fill:</span>
                    {quickRecipients.map((r) => (
                      <button
                        key={r.id}
                        type="button"
                        className="quick-chip"
                        onClick={() => setRecipientWalletNumber(r.walletNumber ?? '')}
                      >
                        {r.walletNumber} ({r.username})
                      </button>
                    ))}
                  </div>
                )}
              </div>

              <div className="form-row">
                <div className="form-group">
                  <label className="form-label" htmlFor="trf-amount">
                    Transfer Amount (MMK)
                  </label>
                  <input
                    id="trf-amount"
                    type="number"
                    min="100"
                    step="0.01"
                    className="form-input mono"
                    value={transferAmount}
                    onChange={(e) => setTransferAmount(e.target.value)}
                    required
                  />
                </div>

                <div className="form-group">
                  <label className="form-label" htmlFor="trf-note">
                    Note (Optional)
                  </label>
                  <input
                    id="trf-note"
                    className="form-input"
                    value={transferNote}
                    onChange={(e) => setTransferNote(e.target.value)}
                    placeholder="e.g. Invoice #104"
                  />
                </div>
              </div>

              <div className="preview-box">
                <div className="preview-row">
                  <span>Recipient Receives</span>
                  <span className="mono">{formatMmk(parsedTransferAmount)}</span>
                </div>
                <div className="preview-row">
                  <span>0.5% Platform Fee (to Owner)</span>
                  <span className="mono" style={{ color: 'var(--accent-amber)' }}>
                    {formatMmk(transferFeePreview)}
                  </span>
                </div>
                <div className="preview-row total">
                  <span>Total Debited from Wallet</span>
                  <span className="mono">{formatMmk(transferTotalDebit)}</span>
                </div>
              </div>

              <button
                type="submit"
                className="btn btn-primary"
                disabled={transferSubmitting || wallet.status === 'FROZEN'}
              >
                <ArrowUpRight size={16} />
                <span>{transferSubmitting ? 'Sending MMK...' : 'Send Money Now'}</span>
              </button>
            </form>
          </section>
        </div>
      )}

      {/* Recent Transactions Table */}
      <section className="card">
        <div className="card-header">
          <div>
            <h2 className="card-title">Recent Transactions</h2>
            <p className="card-subtitle">
              Shows principal MMK amounts, 0.5% transfer fees, deposit verification status, and receipts
            </p>
          </div>
          <span className="badge badge-muted">{transactions.length} records</span>
        </div>

        <div className="table-wrapper">
          <table className="data-table">
            <thead>
              <tr>
                <th>Reference</th>
                <th>Type</th>
                <th>Counterparty / Payment</th>
                <th className="text-right">Principal (MMK)</th>
                <th className="text-right">0.5% Fee</th>
                <th>Status</th>
                <th>Date</th>
                <th>Proof</th>
              </tr>
            </thead>
            <tbody>
              {transactions.length === 0 ? (
                <tr>
                  <td colSpan={8} className="empty-state">
                    No transactions recorded for this wallet yet.
                  </td>
                </tr>
              ) : (
                transactions.map((tx) => {
                  const isIncoming =
                    tx.type === 'DEPOSIT' || tx.receiverWalletId === wallet?.id;
                  const counterparty =
                    tx.type === 'DEPOSIT'
                      ? `${tx.paymentMethod ?? 'Local'} ••••${tx.externalTxLast6 ?? '------'}`
                      : isIncoming
                      ? `From ${tx.senderUsername ?? tx.senderWalletNumber}`
                      : `To ${tx.receiverUsername} (${tx.receiverWalletNumber})`;

                  return (
                    <tr key={tx.id}>
                      <td className="mono" style={{ fontSize: '0.8rem' }}>
                        {tx.referenceCode}
                      </td>
                      <td>
                        <span
                          className={`badge ${
                            tx.type === 'DEPOSIT' ? 'badge-emerald' : 'badge-sky'
                          }`}
                        >
                          {tx.type}
                        </span>
                      </td>
                      <td>
                        <div>{counterparty}</div>
                        {tx.description && (
                          <div className="form-hint">{tx.description}</div>
                        )}
                        {tx.status === 'DECLINED' && tx.declineReason && (
                          <div className="decline-note">
                            Declined: {tx.declineReason}
                          </div>
                        )}
                      </td>
                      <td
                        className="text-right mono"
                        style={{
                          color: isIncoming
                            ? 'var(--accent-emerald)'
                            : 'var(--text-primary)',
                          fontWeight: 600,
                        }}
                      >
                        {isIncoming ? '+' : '-'}
                        {formatMmk(tx.amount)}
                      </td>
                      <td className="text-right mono" style={{ color: 'var(--text-secondary)' }}>
                        {formatMmk(tx.platformFee)}
                      </td>
                      <td>{renderStatusBadge(tx.status)}</td>
                      <td style={{ whiteSpace: 'nowrap', color: 'var(--text-secondary)' }}>
                        {formatDateTime(tx.createdAt)}
                      </td>
                      <td>
                        {tx.hasReceipt ? (
                          <button
                            type="button"
                            className="btn btn-ghost btn-sm"
                            onClick={() => setSelectedReceiptTx(tx)}
                          >
                            <Eye size={14} />
                            <span>Receipt</span>
                          </button>
                        ) : (
                          <span className="form-hint">—</span>
                        )}
                      </td>
                    </tr>
                  );
                })
              )}
            </tbody>
          </table>
        </div>
      </section>

      <ReceiptModal
        transaction={selectedReceiptTx}
        onClose={() => setSelectedReceiptTx(null)}
      />
    </div>
  );
};
