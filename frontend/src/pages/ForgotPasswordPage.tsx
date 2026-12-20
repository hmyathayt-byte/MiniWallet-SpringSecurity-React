import React, { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { AlertCircle, KeyRound, Mail, ShieldCheck } from 'lucide-react';
import { walletApi } from '../api/walletApi';
import { useToast } from '../context/ToastContext';
import { extractApiError } from '../utils/formatters';
import './AuthPages.css';

export const ForgotPasswordPage: React.FC = () => {
  const [step, setStep] = useState<'EMAIL' | 'OTP' | 'RESET'>('EMAIL');
  const [email, setEmail] = useState('alice@miniwallet.mm');
  const [otpCode, setOtpCode] = useState('');
  const [newPassword, setNewPassword] = useState('');
  const [confirmPassword, setConfirmPassword] = useState('');
  const [devOtpPreview, setDevOtpPreview] = useState<string | null>(null);
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const { showToast } = useToast();
  const navigate = useNavigate();

  const handleSendOtp = async (e: React.FormEvent) => {
    e.preventDefault();
    setError(null);
    setSubmitting(true);
    try {
      const res = await walletApi.sendForgotPasswordOtp(email);
      setDevOtpPreview(res.devOtpPreview ?? null);
      setStep('OTP');
      showToast(`Password reset OTP sent to ${res.email}`, 'info');
    } catch (err) {
      setError(extractApiError(err, 'Failed to dispatch reset OTP'));
    } finally {
      setSubmitting(false);
    }
  };

  const handleVerifyOtp = async (e: React.FormEvent) => {
    e.preventDefault();
    setError(null);
    setSubmitting(true);
    try {
      await walletApi.verifyForgotPasswordOtp(email, otpCode);
      setStep('RESET');
      showToast('OTP verified. Choose your new password.', 'success');
    } catch (err) {
      setError(extractApiError(err, 'Invalid OTP code'));
    } finally {
      setSubmitting(false);
    }
  };

  const handleResetPassword = async (e: React.FormEvent) => {
    e.preventDefault();
    setError(null);
    if (newPassword !== confirmPassword) {
      setError('Passwords do not match');
      return;
    }
    setSubmitting(true);
    try {
      const res = await walletApi.resetPassword(email, otpCode, newPassword);
      showToast(res.message, 'success');
      navigate('/login');
    } catch (err) {
      setError(extractApiError(err, 'Could not reset password'));
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div className="auth-container">
      <div className="auth-card">
        <div className="auth-header">
          <span className="auth-badge">
            <KeyRound size={14} />
            Password Recovery
          </span>
          <h1>Reset Password via Email OTP</h1>
          <p>Verify your email address with a one-time 6-digit code</p>
        </div>

        <div className="step-indicator">
          <span className={`step-dot ${step === 'EMAIL' ? 'active' : 'done'}`}>1. Email</span>
          <span
            className={`step-dot ${
              step === 'OTP' ? 'active' : step === 'RESET' ? 'done' : ''
            }`}
          >
            2. Verify OTP
          </span>
          <span className={`step-dot ${step === 'RESET' ? 'active' : ''}`}>3. New Password</span>
        </div>

        {error && (
          <div className="alert-banner alert-error" style={{ marginBottom: 14 }}>
            <AlertCircle size={17} />
            <span>{error}</span>
          </div>
        )}

        {step === 'EMAIL' && (
          <form className="form-stack" onSubmit={handleSendOtp}>
            <div className="form-group">
              <label className="form-label" htmlFor="fp-email">
                Registered Email Address
              </label>
              <input
                id="fp-email"
                type="email"
                className="form-input"
                value={email}
                onChange={(e) => setEmail(e.target.value)}
                placeholder="alice@miniwallet.mm"
                required
              />
            </div>

            <button type="submit" className="btn btn-primary" disabled={submitting}>
              <Mail size={16} />
              <span>{submitting ? 'Sending OTP...' : 'Send Reset OTP'}</span>
            </button>
          </form>
        )}

        {step === 'OTP' && (
          <form className="form-stack" onSubmit={handleVerifyOtp}>
            {devOtpPreview && (
              <div className="otp-preview-box">
                <div>
                  <div className="otp-preview-label">Simulated Email Inbox ({email})</div>
                  <div style={{ fontSize: '0.76rem', color: 'var(--text-secondary)' }}>
                    Dev preview (SMTP wired later)
                  </div>
                </div>
                <div className="otp-preview-code">{devOtpPreview}</div>
              </div>
            )}

            <div className="form-group">
              <label className="form-label" htmlFor="fp-otp">
                6-Digit Verification OTP
              </label>
              <input
                id="fp-otp"
                className="form-input otp-input"
                value={otpCode}
                onChange={(e) => setOtpCode(e.target.value.replace(/\D/g, '').slice(0, 6))}
                placeholder="000000"
                maxLength={6}
                required
              />
            </div>

            <button
              type="submit"
              className="btn btn-primary"
              disabled={submitting || otpCode.length !== 6}
            >
              <ShieldCheck size={16} />
              <span>{submitting ? 'Verifying...' : 'Verify OTP'}</span>
            </button>
          </form>
        )}

        {step === 'RESET' && (
          <form className="form-stack" onSubmit={handleResetPassword}>
            <div className="form-group">
              <label className="form-label" htmlFor="fp-new-pw">
                New Password
              </label>
              <input
                id="fp-new-pw"
                type="password"
                className="form-input"
                value={newPassword}
                onChange={(e) => setNewPassword(e.target.value)}
                minLength={6}
                placeholder="Minimum 6 characters"
                required
              />
            </div>

            <div className="form-group">
              <label className="form-label" htmlFor="fp-confirm-pw">
                Confirm New Password
              </label>
              <input
                id="fp-confirm-pw"
                type="password"
                className="form-input"
                value={confirmPassword}
                onChange={(e) => setConfirmPassword(e.target.value)}
                minLength={6}
                placeholder="Repeat new password"
                required
              />
            </div>

            <button type="submit" className="btn btn-emerald" disabled={submitting}>
              <KeyRound size={16} />
              <span>{submitting ? 'Updating...' : 'Update Password'}</span>
            </button>
          </form>
        )}

        <div className="auth-links">
          <Link to="/login">Back to Sign In</Link>
          <Link to="/register">Create new account</Link>
        </div>
      </div>
    </div>
  );
};
