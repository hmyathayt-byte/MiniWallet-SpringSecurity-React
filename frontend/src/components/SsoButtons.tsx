import React from 'react';
import { Fingerprint, Globe, KeyRound, Network, Shield } from 'lucide-react';
import { useToast } from '../context/ToastContext';
import './SsoButtons.css';

const SSO_PROVIDERS = [
  { label: 'Continue with Google (OIDC)', icon: <Globe size={16} /> },
  { label: 'Corporate LDAP', icon: <Network size={16} /> },
  { label: 'Enterprise SAML 2.0', icon: <Shield size={16} /> },
  { label: 'Intranet Kerberos', icon: <KeyRound size={16} /> },
  { label: 'Sign in with Passkey', icon: <Fingerprint size={16} /> },
];

export const SsoButtons: React.FC = () => {
  const { showToast } = useToast();

  // TODO: SECURITY - Wire OIDC, LDAP, SAML 2.0, Kerberos SPNEGO, and WebAuthn/Passkey flows
  const handleSsoClick = () => {
    showToast('Auth protocol not wired yet', 'warning');
  };

  return (
    <div className="sso-section">
      <div className="sso-divider">
        <span>Enterprise &amp; Federated Auth Hooks</span>
      </div>
      <div className="sso-grid">
        {SSO_PROVIDERS.map((provider) => (
          <button
            key={provider.label}
            type="button"
            className="sso-btn"
            onClick={handleSsoClick}
          >
            {provider.icon}
            <span>{provider.label}</span>
          </button>
        ))}
      </div>
    </div>
  );
};
