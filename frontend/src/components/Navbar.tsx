import React from 'react';
import { NavLink, useNavigate } from 'react-router-dom';
import { Building2, LogIn, LogOut, ShieldAlert, UserCheck, Wallet } from 'lucide-react';
import { useAuth } from '../context/AuthContext';
import './Navbar.css';

export const Navbar: React.FC = () => {
  const { user, demoUsers, switchDemoUser, logout } = useAuth();
  const navigate = useNavigate();

  const handlePersonaChange = async (e: React.ChangeEvent<HTMLSelectElement>) => {
    const selectedUsername = e.target.value;
    if (!selectedUsername) return;
    await switchDemoUser(selectedUsername);

    const picked = demoUsers.find((u) => u.username === selectedUsername);
    if (picked?.role === 'ROLE_BUSINESS') {
      navigate('/business');
    } else if (picked?.role === 'ROLE_SEC_ADMIN') {
      navigate('/admin/security');
    } else if (picked?.role === 'ROLE_USER') {
      navigate('/wallet');
    }
  };

  const roleBadgeClass =
    user?.role === 'ROLE_BUSINESS'
      ? 'badge-violet'
      : user?.role === 'ROLE_SEC_ADMIN'
      ? 'badge-red'
      : 'badge-sky';

  return (
    <header className="navbar">
      <div className="navbar-inner">
        <div className="navbar-left">
          <NavLink to="/wallet" className="brand-link">
            <span className="brand-logo">
              <Wallet size={19} />
            </span>
            <span className="brand-text">
              <strong>MiniWallet</strong>
              <span className="brand-currency">MMK</span>
            </span>
          </NavLink>

          <nav className="nav-links" aria-label="Main navigation">
            <NavLink
              to="/wallet"
              className={({ isActive }) => `nav-link ${isActive ? 'active' : ''}`}
            >
              <Wallet size={16} />
              <span>Consumer Wallet</span>
            </NavLink>

            <NavLink
              to="/business"
              className={({ isActive }) => `nav-link ${isActive ? 'active' : ''}`}
            >
              <Building2 size={16} />
              <span>Platform Owner</span>
            </NavLink>

            <NavLink
              to="/admin/security"
              className={({ isActive }) => `nav-link ${isActive ? 'active' : ''}`}
            >
              <ShieldAlert size={16} />
              <span>Security Admin</span>
            </NavLink>
          </nav>
        </div>

        <div className="navbar-right">
          <div className="persona-switcher" title="Dev Persona Switcher (unsecured pre-auth mode)">
            <UserCheck size={15} className="persona-icon" />
            <span className="persona-label">Persona:</span>
            <select
              className="persona-select"
              aria-label="Dev Persona Switcher"
              value={user?.username ?? ''}
              onChange={handlePersonaChange}
            >
              <option value="" disabled>
                Select demo persona...
              </option>
              {demoUsers.map((demo) => (
                <option key={demo.id} value={demo.username}>
                  {demo.username} ({demo.role.replace('ROLE_', '')})
                </option>
              ))}
            </select>
          </div>

          {user ? (
            <div className="user-pill">
              <span className={`badge ${roleBadgeClass}`}>{user.role.replace('ROLE_', '')}</span>
              <button type="button" className="btn btn-ghost btn-sm" onClick={logout}>
                <LogOut size={14} />
                <span>Sign out</span>
              </button>
            </div>
          ) : (
            <NavLink to="/login" className="btn btn-primary btn-sm">
              <LogIn size={14} />
              <span>Sign in</span>
            </NavLink>
          )}
        </div>
      </div>
    </header>
  );
};
