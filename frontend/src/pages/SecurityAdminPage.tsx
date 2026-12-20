import React, { useCallback, useEffect, useState } from 'react';
import {
  Download,
  Lock,
  Radio,
  RefreshCw,
  ShieldAlert,
  ShieldBan,
  Snowflake,
  Unlock,
  Zap,
} from 'lucide-react';
import { walletApi } from '../api/walletApi';
import { useAuth } from '../context/AuthContext';
import { useToast } from '../context/ToastContext';
import type {
  AccountStatus,
  AdminUserWallet,
  SecurityEvent,
  SecurityOverview,
  Severity,
  WalletStatus,
} from '../types/models';
import { extractApiError, formatDateTime, formatMmk } from '../utils/formatters';
import './SecurityAdminPage.css';

const SIMULATE_PRESETS: Array<{
  eventType: string;
  severity: Severity;
  username: string;
  ipAddress: string;
  endpoint: string;
  details: string;
}> = [
  {
    eventType: 'IDOR_ATTEMPT',
    severity: 'HIGH',
    username: 'bob',
    ipAddress: '103.85.105.44',
    endpoint: '/api/wallet/user/1',
    details: 'Simulated horizontal privilege escalation probe against Alice wallet ID',
  },
  {
    eventType: 'TOKEN_REUSE',
    severity: 'CRITICAL',
    username: 'charlie',
    ipAddress: '185.220.101.90',
    endpoint: '/api/auth/refresh',
    details: 'Simulated revoked refresh token replay from anomalous ASN',
  },
  {
    eventType: 'VELOCITY_ALERT',
    severity: 'MEDIUM',
    username: 'alice',
    ipAddress: '103.42.112.19',
    endpoint: '/api/wallet/transfer',
    details: 'Simulated rapid transfer burst exceeding 500,000 MMK threshold',
  },
];

export const SecurityAdminPage: React.FC = () => {
  const { showToast } = useToast();
  const { refreshDemoUsers } = useAuth();

  const [overview, setOverview] = useState<SecurityOverview | null>(null);
  const [events, setEvents] = useState<SecurityEvent[]>([]);
  const [users, setUsers] = useState<AdminUserWallet[]>([]);

  const [severityFilter, setSeverityFilter] = useState('ALL');
  const [eventTypeFilter, setEventTypeFilter] = useState('');
  const [loading, setLoading] = useState(false);
  const [simIndex, setSimIndex] = useState(0);
  const [busyKey, setBusyKey] = useState<string | null>(null);

  const loadSecurityData = useCallback(async () => {
    // TODO: SECURITY - Replace manual fetch with SSE (EventSource) or WebSocket live stream
    setLoading(true);
    try {
      const [ov, ev, us] = await Promise.all([
        walletApi.getSecurityOverview(),
        walletApi.getSecurityEvents({
          severity: severityFilter !== 'ALL' ? severityFilter : undefined,
          eventType: eventTypeFilter.trim() || undefined,
        }),
        walletApi.getAdminUsers(),
      ]);
      setOverview(ov);
      setEvents(ev);
      setUsers(us);
    } catch (err) {
      showToast(extractApiError(err, 'Failed to load security telemetry'), 'error');
    } finally {
      setLoading(false);
    }
  }, [severityFilter, eventTypeFilter, showToast]);

  useEffect(() => {
    void loadSecurityData();
  }, [loadSecurityData]);

  const handleSimulateThreat = async () => {
    setBusyKey('simulate');
    try {
      const preset = SIMULATE_PRESETS[simIndex % SIMULATE_PRESETS.length];
      setSimIndex((prev) => prev + 1);
      const created = await walletApi.simulateSecurityEvent(preset);
      showToast(`Simulated ${created.severity} alert: ${created.eventType}`, 'warning');
      await loadSecurityData();
    } catch (err) {
      showToast(extractApiError(err, 'Could not simulate threat alert'), 'error');
    } finally {
      setBusyKey(null);
    }
  };

  const handleUpdateAccountStatus = async (userId: number, status: AccountStatus) => {
    setBusyKey(`user-${userId}`);
    try {
      const updated = await walletApi.updateUserAccountStatus(userId, status);
      showToast(`Account @${updated.username} set to ${updated.accountStatus}`, 'info');
      await Promise.all([loadSecurityData(), refreshDemoUsers()]);
    } catch (err) {
      showToast(extractApiError(err, 'Failed to update account status'), 'error');
    } finally {
      setBusyKey(null);
    }
  };

  const handleUpdateWalletStatus = async (walletId: number, status: WalletStatus) => {
    setBusyKey(`wallet-${walletId}`);
    try {
      const updated = await walletApi.updateWalletStatus(walletId, status);
      showToast(`Wallet ${updated.walletNumber} set to ${updated.walletStatus}`, 'info');
      await Promise.all([loadSecurityData(), refreshDemoUsers()]);
    } catch (err) {
      showToast(extractApiError(err, 'Failed to update wallet status'), 'error');
    } finally {
      setBusyKey(null);
    }
  };

  const handleExportThreatsStub = async (format: 'pdf' | 'csv') => {
    try {
      const res = await walletApi.exportReportStub('threats', {
        severity: severityFilter !== 'ALL' ? severityFilter : undefined,
        format,
      });
      showToast(
        `${res.message} (${res.format.toUpperCase()} • ${res.recordCount} threat events ready)`,
        'info'
      );
    } catch (err) {
      showToast(extractApiError(err, 'Threat export stub failed'), 'error');
    }
  };

  const renderSeverityBadge = (severity: Severity) => {
    const badgeClass =
      severity === 'CRITICAL'
        ? 'badge-red'
        : severity === 'HIGH'
        ? 'badge-amber'
        : severity === 'MEDIUM'
        ? 'badge-sky'
        : 'badge-muted';

    return (
      <span className={`badge ${badgeClass}`}>
        <span className={`severity-dot severity-${severity}`} />
        <span>{severity}</span>
      </span>
    );
  };

  return (
    <div>
      <div className="page-header">
        <div className="page-title-group">
          <h1>
            <ShieldAlert size={24} />
            <span>Security Admin Portal</span>
          </h1>
          <p>
            Threat telemetry feed, simulated SIEM alerts, and instant account/wallet containment
          </p>
        </div>
        <div className="header-actions">
          <button
            type="button"
            className="btn btn-amber"
            disabled={busyKey === 'simulate'}
            onClick={() => void handleSimulateThreat()}
          >
            <Zap size={15} />
            <span>Simulate Threat Alert</span>
          </button>
          <button
            type="button"
            className="btn btn-secondary"
            onClick={() => void loadSecurityData()}
            disabled={loading}
          >
            <RefreshCw size={15} />
            <span>{loading ? 'Refreshing...' : 'Refresh'}</span>
          </button>
        </div>
      </div>

      {/* Security KPI Cards */}
      <section className="kpi-grid">
        <div className="kpi-card">
          <div className="kpi-label">Total Security Alerts</div>
          <div className="kpi-value sky">{overview?.totalAlerts ?? 0}</div>
          <div className="kpi-hint">Recorded in security_events</div>
        </div>

        <div className="kpi-card">
          <div className="kpi-label">Critical Alerts</div>
          <div className="kpi-value red">{overview?.criticalAlerts ?? 0}</div>
          <div className="kpi-hint">Immediate containment triage</div>
        </div>

        <div className="kpi-card">
          <div className="kpi-label">High Severity Alerts</div>
          <div className="kpi-value amber">{overview?.highAlerts ?? 0}</div>
          <div className="kpi-hint">IDOR / Velocity / Receipt alerts</div>
        </div>

        <div className="kpi-card">
          <div className="kpi-label">Locked / Banned Users</div>
          <div className="kpi-value red">{overview?.lockedOrBannedUsers ?? 0}</div>
          <div className="kpi-hint">Accounts restricted from login/transfer</div>
        </div>

        <div className="kpi-card">
          <div className="kpi-label">Frozen Wallets</div>
          <div className="kpi-value amber">{overview?.frozenWallets ?? 0}</div>
          <div className="kpi-hint">MMK wallets blocked from movement</div>
        </div>
      </section>

      {/* Real-Time Threat Feed Table */}
      <section className="card sec-section">
        <div className="card-header">
          <div>
            <h2 className="card-title">
              <Radio size={18} style={{ color: 'var(--accent-red)' }} />
              <span>Real-Time Threat Feed</span>
            </h2>
            <p className="card-subtitle">
              Pre-hardening event feed (manual fetch; ready for SSE / WebSocket upgrade)
            </p>
          </div>

          <div className="containment-actions">
            <button
              type="button"
              className="btn btn-secondary btn-sm"
              onClick={() => void handleExportThreatsStub('pdf')}
            >
              <Download size={14} />
              <span>Export Threat Report (PDF)</span>
            </button>
            <button
              type="button"
              className="btn btn-ghost btn-sm"
              onClick={() => void handleExportThreatsStub('csv')}
            >
              <Download size={14} />
              <span>CSV</span>
            </button>
          </div>
        </div>

        <div className="toolbar">
          <select
            className="form-select"
            value={severityFilter}
            onChange={(e) => setSeverityFilter(e.target.value)}
          >
            <option value="ALL">All Severities</option>
            <option value="CRITICAL">CRITICAL</option>
            <option value="HIGH">HIGH</option>
            <option value="MEDIUM">MEDIUM</option>
            <option value="LOW">LOW</option>
          </select>

          <input
            className="form-input"
            placeholder="Filter by event type (e.g. IDOR_ATTEMPT)..."
            value={eventTypeFilter}
            onChange={(e) => setEventTypeFilter(e.target.value)}
          />
        </div>

        <div className="table-wrapper">
          <table className="data-table">
            <thead>
              <tr>
                <th>Severity</th>
                <th>Timestamp</th>
                <th>Event Type</th>
                <th>Username</th>
                <th>IP Address</th>
                <th>Endpoint</th>
                <th>Details</th>
              </tr>
            </thead>
            <tbody>
              {events.length === 0 ? (
                <tr>
                  <td colSpan={7} className="empty-state">
                    No security events match the active filter.
                  </td>
                </tr>
              ) : (
                events.map((ev) => (
                  <tr key={ev.id}>
                    <td>{renderSeverityBadge(ev.severity)}</td>
                    <td style={{ whiteSpace: 'nowrap', color: 'var(--text-secondary)' }}>
                      {formatDateTime(ev.createdAt)}
                    </td>
                    <td className="mono" style={{ fontWeight: 600 }}>
                      {ev.eventType}
                    </td>
                    <td className="mono">{ev.username || '—'}</td>
                    <td className="mono" style={{ color: 'var(--text-secondary)' }}>
                      {ev.ipAddress}
                    </td>
                    <td className="mono" style={{ fontSize: '0.8rem', color: 'var(--accent-sky)' }}>
                      {ev.endpoint}
                    </td>
                    <td style={{ maxWidth: 340, color: 'var(--text-secondary)' }}>{ev.details}</td>
                  </tr>
                ))
              )}
            </tbody>
          </table>
        </div>
      </section>

      {/* Containment Controls Panel */}
      <section className="card">
        <div className="card-header">
          <div>
            <h2 className="card-title">Containment Controls Panel</h2>
            <p className="card-subtitle">
              Lock/Unlock user accounts and Freeze/Unfreeze MMK wallets in one click
            </p>
          </div>
          <span className="badge badge-muted">{users.length} accounts</span>
        </div>

        <div className="table-wrapper">
          <table className="data-table">
            <thead>
              <tr>
                <th>User</th>
                <th>Role / Auth</th>
                <th>Account Status</th>
                <th>Wallet</th>
                <th className="text-right">Balance (MMK)</th>
                <th>Wallet Status</th>
                <th>Containment Actions</th>
              </tr>
            </thead>
            <tbody>
              {users.map((u) => (
                <tr key={u.userId}>
                  <td>
                    <div>
                      <strong>{u.fullName}</strong>
                    </div>
                    <div className="form-hint">
                      @{u.username} • {u.email}
                    </div>
                  </td>
                  <td>
                    <span className="badge badge-muted">{u.role.replace('ROLE_', '')}</span>
                    <div className="form-hint">{u.authProvider}</div>
                  </td>
                  <td>
                    <span
                      className={`badge ${
                        u.accountStatus === 'ACTIVE'
                          ? 'badge-emerald'
                          : u.accountStatus === 'LOCKED'
                          ? 'badge-amber'
                          : 'badge-red'
                      }`}
                    >
                      {u.accountStatus}
                    </span>
                  </td>
                  <td className="mono">{u.walletNumber ?? '—'}</td>
                  <td className="text-right mono">
                    {u.balance !== null ? formatMmk(u.balance) : '—'}
                  </td>
                  <td>
                    {u.walletStatus ? (
                      <span
                        className={`badge ${
                          u.walletStatus === 'ACTIVE' ? 'badge-emerald' : 'badge-red'
                        }`}
                      >
                        {u.walletStatus}
                      </span>
                    ) : (
                      <span className="form-hint">None</span>
                    )}
                  </td>
                  <td>
                    <div className="containment-actions">
                      {u.accountStatus === 'ACTIVE' ? (
                        <>
                          <button
                            type="button"
                            className="btn btn-amber btn-sm"
                            disabled={busyKey === `user-${u.userId}`}
                            onClick={() => void handleUpdateAccountStatus(u.userId, 'LOCKED')}
                          >
                            <Lock size={13} />
                            <span>Lock</span>
                          </button>
                          <button
                            type="button"
                            className="btn btn-danger btn-sm"
                            disabled={busyKey === `user-${u.userId}`}
                            onClick={() => void handleUpdateAccountStatus(u.userId, 'BANNED')}
                          >
                            <ShieldBan size={13} />
                            <span>Ban</span>
                          </button>
                        </>
                      ) : (
                        <button
                          type="button"
                          className="btn btn-emerald btn-sm"
                          disabled={busyKey === `user-${u.userId}`}
                          onClick={() => void handleUpdateAccountStatus(u.userId, 'ACTIVE')}
                        >
                          <Unlock size={13} />
                          <span>Unlock</span>
                        </button>
                      )}

                      {u.walletId && (
                        <button
                          type="button"
                          className={`btn btn-sm ${
                            u.walletStatus === 'ACTIVE' ? 'btn-danger' : 'btn-secondary'
                          }`}
                          disabled={busyKey === `wallet-${u.walletId}`}
                          onClick={() =>
                            void handleUpdateWalletStatus(
                              u.walletId!,
                              u.walletStatus === 'ACTIVE' ? 'FROZEN' : 'ACTIVE'
                            )
                          }
                        >
                          <Snowflake size={13} />
                          <span>{u.walletStatus === 'ACTIVE' ? 'Freeze Wallet' : 'Unfreeze Wallet'}</span>
                        </button>
                      )}
                    </div>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </section>
    </div>
  );
};
