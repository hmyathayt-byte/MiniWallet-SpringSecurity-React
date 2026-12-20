import React from 'react';
import { X } from 'lucide-react';
import { walletApi } from '../api/walletApi';
import type { TransactionRecord } from '../types/models';
import { formatDateTime, formatMmk } from '../utils/formatters';
import './ReceiptModal.css';

interface ReceiptModalProps {
  transaction: TransactionRecord | null;
  onClose: () => void;
}

export const ReceiptModal: React.FC<ReceiptModalProps> = ({ transaction, onClose }) => {
  if (!transaction) return null;

  const imageUrl = transaction.receiptUrl
    ? walletApi.getReceiptImageUrl(transaction.receiptUrl)
    : walletApi.getReceiptImageUrl(transaction.id);

  return (
    <div className="modal-backdrop" onClick={onClose}>
      <div className="modal-card receipt-modal-card" onClick={(e) => e.stopPropagation()}>
        <div className="modal-header">
          <div>
            <h3>Local Payment Receipt Proof</h3>
            <p className="card-subtitle mono">{transaction.referenceCode}</p>
          </div>
          <button type="button" className="btn btn-ghost btn-sm" onClick={onClose}>
            <X size={16} />
          </button>
        </div>

        <div className="receipt-meta-grid">
          <div className="receipt-meta-item">
            <span>Depositor</span>
            <strong>
              {transaction.attributedFullName} (@{transaction.attributedUsername})
            </strong>
          </div>
          <div className="receipt-meta-item">
            <span>Target Wallet</span>
            <strong className="mono">{transaction.receiverWalletNumber}</strong>
          </div>
          <div className="receipt-meta-item">
            <span>Payment Method</span>
            <strong>{transaction.paymentMethod ?? 'Local Payment'}</strong>
          </div>
          <div className="receipt-meta-item">
            <span>Last 6 Digits</span>
            <strong className="mono">••••••{transaction.externalTxLast6 ?? '------'}</strong>
          </div>
          <div className="receipt-meta-item">
            <span>Amount (0.00 Fee)</span>
            <strong className="mono text-emerald">{formatMmk(transaction.amount)}</strong>
          </div>
          <div className="receipt-meta-item">
            <span>Submitted At</span>
            <strong>{formatDateTime(transaction.createdAt)}</strong>
          </div>
        </div>

        {transaction.declineReason && (
          <div className="alert-banner alert-error" style={{ marginBottom: 14 }}>
            <span>
              <strong>Decline Reason:</strong> {transaction.declineReason}
            </span>
          </div>
        )}

        <div className="receipt-image-frame">
          <img src={imageUrl} alt={`Receipt for ${transaction.referenceCode}`} />
        </div>
      </div>
    </div>
  );
};
