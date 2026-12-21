
import React from 'react';
import { NavLink, useNavigate } from 'react-router-dom';
import {
  Building2,
  LogIn,
  LogOut,
  ShieldAlert,
  Wallet,
} from 'lucide-react';
import { useAuth } from '../context/AuthContext';
import './Navbar.css';

export const Navbar: React.FC = () => {
  const { user, logout } = useAuth();
  const navigate = useNavigate();

  const role = user?.role ?? 'ROLE_USER';
  const displayRole = role.replace('ROLE_', '');

  const roleBadgeClass =
    role === 'ROLE_BUSINESS'
      ? 'badge-violet'
      : role === 'ROLE_SEC_ADMIN'
      ? 'badge-red'
      : 'badge-sky';

  const handleLogout = () => {
    logout();
    navigate('/login');
  };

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
              className={({ isActive }) =>
                `nav-link ${isActive ? 'active' : ''}`
              }
            >
              <Wallet size={16} />
              <span>Consumer Wallet</span>
            </NavLink>

            <NavLink
              to="/business"
              className={({ isActive }) =>
                `nav-link ${isActive ? 'active' : ''}`
              }
            >
              <Building2 size={16} />
              <span>Platform Owner</span>
            </NavLink>

            <NavLink
              to="/admin/security"
              className={({ isActive }) =>
                `nav-link ${isActive ? 'active' : ''}`
              }
            >
              <ShieldAlert size={16} />
              <span>Security Admin</span>
            </NavLink>
          </nav>
        </div>

        <div className="navbar-right">
          {user ? (
            <div className="user-pill">
              <span className={`badge ${roleBadgeClass}`}>
                {displayRole}
              </span>

              <button
                type="button"
                className="btn btn-ghost btn-sm"
                onClick={handleLogout}
              >
                <LogOut size={14} />
                <span>Sign out</span>
              </button>
            </div>
          ) : (
            <NavLink
              to="/login"
              className="btn btn-primary btn-sm"
            >
              <LogIn size={14} />
              <span>Sign in</span>
            </NavLink>
          )}
        </div>
      </div>
    </header>
  );
};
