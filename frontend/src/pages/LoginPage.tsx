import React, { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { AlertCircle, LogIn, ShieldCheck } from 'lucide-react';
import { SsoButtons } from '../components/SsoButtons';
import { useAuth } from '../context/AuthContext';
import { useToast } from '../context/ToastContext';
import { extractApiError } from '../utils/formatters';
import './AuthPages.css';

export const LoginPage: React.FC = () => {
  const [username, setUsername] = useState('alice');
  const [password, setPassword] = useState('password123');
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const { login } = useAuth();
  const { showToast } = useToast();
  const navigate = useNavigate();

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setError(null);
    setSubmitting(true);
    try {
      const profile = await login(username, password);
      showToast(`Signed in as ${profile.username}`, 'success');
      if (profile.role === 'ROLE_BUSINESS') {
        navigate('/business');
      } else if (profile.role === 'ROLE_SEC_ADMIN') {
        navigate('/admin/security');
      } else {
        navigate('/wallet');
      }
    } catch (err) {
      setError(extractApiError(err, 'Login failed'));
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div className="auth-container">
      <div className="auth-card">
        <div className="auth-header">
          <span className="auth-badge">
            <ShieldCheck size={14} />
            Security-Ready Auth Stub
          </span>
          <h1>Sign in to MiniWallet</h1>
          <p>MMK Digital Wallet &amp; Security Sandbox</p>
        </div>

        {error && (
          <div className="alert-banner alert-error" style={{ marginBottom: 14 }}>
            <AlertCircle size={17} />
            <span>{error}</span>
          </div>
        )}

        <form className="form-stack" onSubmit={handleSubmit}>
          <div className="form-group">
            <label className="form-label" htmlFor="login-username">
              Username
            </label>
            <input
              id="login-username"
              className="form-input"
              value={username}
              onChange={(e) => setUsername(e.target.value)}
              placeholder="e.g. alice, owner, secadmin"
              required
            />
          </div>

          <div className="form-group">
            <label className="form-label" htmlFor="login-password">
              Password
            </label>
            <input
              id="login-password"
              type="password"
              className="form-input"
              value={password}
              onChange={(e) => setPassword(e.target.value)}
              placeholder="Enter password"
              required
            />
          </div>

          <button type="submit" className="btn btn-primary" disabled={submitting}>
            <LogIn size={16} />
            <span>{submitting ? 'Signing in...' : 'Sign In'}</span>
          </button>
        </form>

        <div className="auth-links">
          <Link to="/forgot-password">Forgot password (Email OTP)?</Link>
          <Link to="/register">Create MMK account</Link>
        </div>

        <div className="demo-hint-box">
          <strong>Seeded Demo Accounts:</strong> <code>alice</code>, <code>bob</code>,{' '}
          <code>charlie</code>, <code>owner</code>, <code>secadmin</code> — password:{' '}
          <code>password123</code>
        </div>

        <SsoButtons />
      </div>
    </div>
  );
};
