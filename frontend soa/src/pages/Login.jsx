import React, { useState, useEffect } from 'react';
import { useNavigate, useLocation, Link } from 'react-router-dom';
import {
  ShieldAlert,
  Eye,
  EyeOff,
  Lock,
  User,
  AlertCircle,
  Loader2,
  Activity,
  Radio,
  CheckCircle2,
  UserPlus
} from 'lucide-react';
import { useAuth } from '../context/AuthContext';

export const Login = () => {
  const [username, setUsername] = useState('');
  const [password, setPassword] = useState('');
  const [showPassword, setShowPassword] = useState(false);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');
  const [successNotice, setSuccessNotice] = useState('');
  const [validationErrors, setValidationErrors] = useState({});

  const { login } = useAuth();
  const navigate = useNavigate();
  const location = useLocation();

  const from = location.state?.from?.pathname || '/dashboard';

  // Check if routed after a successful signup
  useEffect(() => {
    if (location.state?.registrationSuccess) {
      setSuccessNotice(location.state.registrationSuccess);
    }
  }, [location.state]);

  const validate = () => {
    const errors = {};
    if (!username.trim()) {
      errors.username = 'Please enter your username, email or phone number';
    }
    if (!password) {
      errors.password = 'Please enter your password';
    }
    setValidationErrors(errors);
    return Object.keys(errors).length === 0;
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');

    if (!validate()) {
      return;
    }

    setLoading(true);

    try {
      await login(username.trim(), password);
      navigate(from, { replace: true });
    } catch (err) {
      const errorMsg =
        err.userMessage ||
        (err.response?.status === 401
          ? 'Invalid login credentials. Please verify your details and password.'
          : 'Unable to connect to the authentication service. Please ensure the API Gateway is online.');
      setError(errorMsg);
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="login-container">
      {/* Light geometric background decorations */}
      <div className="login-bg-shape login-bg-shape-1" />
      <div className="login-bg-shape login-bg-shape-2" />

      <div className="login-card">
        {/* Header with Aegis emergency icon */}
        <div className="login-header">
          <div className="login-logo">
            <ShieldAlert size={30} />
          </div>
          <div className="login-badge-pill">
            <span className="live-dot" />
            <span>AEGIS DISPATCH & RESCUE</span>
          </div>
          <h1 className="login-title">Aegis Emergency Response System</h1>
          <p className="login-subtitle">
            Secure access to emergency incident management and rescue coordination.
          </p>
        </div>

        {successNotice && (
          <div className="alert-box alert-success login-alert" role="alert">
            <CheckCircle2 size={18} style={{ flexShrink: 0 }} />
            <span>{successNotice}</span>
          </div>
        )}

        {error && (
          <div className="alert-box alert-error login-alert" role="alert">
            <AlertCircle size={18} style={{ flexShrink: 0 }} />
            <span>{error}</span>
          </div>
        )}

        <form onSubmit={handleSubmit} className="login-form" noValidate>
          <div className="form-group">
            <label className="form-label" htmlFor="username">
              Username / Email / Phone Number
            </label>
            <div className="input-wrapper">
              <span className="input-icon">
                <User size={16} />
              </span>
              <input
                id="username"
                type="text"
                className={`form-input ${validationErrors.username ? 'error' : ''}`}
                placeholder="Enter username, email or phone number"
                value={username}
                onChange={(e) => {
                  setUsername(e.target.value);
                  if (validationErrors.username) {
                    setValidationErrors((prev) => ({ ...prev, username: null }));
                  }
                }}
                disabled={loading}
                autoComplete="username"
                autoFocus
              />
            </div>
            {validationErrors.username && (
              <span className="form-error-text">{validationErrors.username}</span>
            )}
          </div>

          <div className="form-group">
            <label className="form-label" htmlFor="password">
              Password
            </label>
            <div className="input-wrapper">
              <span className="input-icon">
                <Lock size={16} />
              </span>
              <input
                id="password"
                type={showPassword ? 'text' : 'password'}
                className={`form-input ${validationErrors.password ? 'error' : ''}`}
                placeholder="Enter your security password"
                value={password}
                onChange={(e) => {
                  setPassword(e.target.value);
                  if (validationErrors.password) {
                    setValidationErrors((prev) => ({ ...prev, password: null }));
                  }
                }}
                disabled={loading}
                autoComplete="current-password"
              />
              <button
                type="button"
                className="password-toggle-btn"
                onClick={() => setShowPassword((prev) => !prev)}
                aria-label={showPassword ? 'Hide password' : 'Show password'}
                tabIndex={-1}
              >
                {showPassword ? <EyeOff size={16} /> : <Eye size={16} />}
              </button>
            </div>
            {validationErrors.password && (
              <span className="form-error-text">{validationErrors.password}</span>
            )}
          </div>

          <button
            type="submit"
            className="btn btn-primary login-btn"
            disabled={loading}
          >
            {loading ? (
              <>
                <Loader2 size={18} className="spin" />
                <span>Authenticating...</span>
              </>
            ) : (
              'Sign In'
            )}
          </button>
        </form>

        <div className="signup-switch-footer">
          <span>Need new personnel access?</span>
          <Link to="/signup" className="signup-link">
            Create an Account
          </Link>
        </div>

        <div className="login-security-notice">
          <div className="notice-icon">
            <Radio size={14} />
          </div>
          <span>Official emergency management platform. All access attempts and operational actions are logged and audited.</span>
        </div>

        <div className="login-footer">
          <span>Aegis Preparedness & Emergency Response · Version 2.0</span>
        </div>
      </div>
    </div>
  );
};

export default Login;
