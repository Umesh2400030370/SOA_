import React, { useState, useEffect } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import {
  ShieldAlert,
  Eye,
  EyeOff,
  Lock,
  User,
  Mail,
  Phone,
  Building,
  Briefcase,
  MapPin,
  Flame,
  CheckCircle2,
  AlertCircle,
  Loader2,
  ArrowRight,
  Radio,
  FileCheck,
  Check,
  X
} from 'lucide-react';
import authService from '../services/authService';

export const SignUp = () => {
  const navigate = useNavigate();

  const [signupMethod, setSignupMethod] = useState('email');

  // Form Fields
  const [fullName, setFullName] = useState('');
  const [username, setUsername] = useState('');
  const [email, setEmail] = useState('');
  const [phoneNumber, setPhoneNumber] = useState('');
  const [password, setPassword] = useState('');
  const [confirmPassword, setConfirmPassword] = useState('');
  const [role, setRole] = useState('EMERGENCY_OFFICIAL'); // Default role
  const [termsAccepted, setTermsAccepted] = useState(false);

  // Role-specific fields
  const [department, setDepartment] = useState('');
  const [designation, setDesignation] = useState('');
  const [officeLocation, setOfficeLocation] = useState('');

  const [responderCategory, setResponderCategory] = useState('');
  const [employeeId, setEmployeeId] = useState('');
  const [baseLocation, setBaseLocation] = useState('');

  // UI state
  const [showPassword, setShowPassword] = useState(false);
  const [showConfirmPassword, setShowConfirmPassword] = useState(false);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');
  const [successMessage, setSuccessMessage] = useState('');
  const [validationErrors, setValidationErrors] = useState({});

  const [otpSent, setOtpSent] = useState(false);
  const [otp, setOtp] = useState('');
  const [identifier, setIdentifier] = useState('');
  const [expiresAt, setExpiresAt] = useState(0);
  const [resendAt, setResendAt] = useState(0);
  const [now, setNow] = useState(Date.now());

  useEffect(() => {
    if (!otpSent) return;
    const timer = setInterval(() => setNow(Date.now()), 1000);
    return () => clearInterval(timer);
  }, [otpSent]);

  const expiry = Math.max(0, Math.ceil((expiresAt - now) / 1000));
  const cooldown = Math.max(0, Math.ceil((resendAt - now) / 1000));

  const startTimers = () => {
    const time = Date.now();
    setNow(time);
    setExpiresAt(time + 300000);
    setResendAt(time + 60000);
  };

  const handleVerifyOtp = async (e) => {
    e.preventDefault();
    setError('');
    setSuccessMessage('');

    if (!/^[0-9]{6}$/.test(otp)) {
      setError('Enter a valid 6-digit verification code.');
      return;
    }

    setLoading(true);
    try {
      await authService.verifyOtp(identifier, otp);
      navigate('/login', {
        replace: true,
        state: {
          registrationSuccess: 'Registration successful. Please sign in.'
        }
      });
    } catch (err) {
      setError(err.response?.data?.message ||
        err.userMessage || 'OTP verification failed.');
    } finally {
      setLoading(false);
    }
  };

  const handleResendOtp = async () => {
    if (cooldown > 0 || loading) return;

    setLoading(true);
    setError('');
    setSuccessMessage('');

    try {
      await authService.resendOtp(identifier);
      setOtp('');
      startTimers();
      setSuccessMessage('Verification code resent.');
    } catch (err) {
      setError(err.response?.data?.message ||
        err.userMessage || 'Unable to resend verification code.');
    } finally {
      setLoading(false);
    }
  };

  // Client validation
  const validate = () => {
    const errors = {};

    if (!fullName.trim()) {
      errors.fullName = 'Full name is required';
    }

    if (!username.trim()) {
      errors.username = 'Username is required';
    } else if (username.trim().length < 3) {
      errors.username = 'Username must be at least 3 characters';
    } else if (!/^[a-zA-Z0-9._-]+$/.test(username.trim())) {
      errors.username = 'Username may only contain letters, numbers, dots, dashes, and underscores';
    }

    if (signupMethod === 'email') {
      if (!email.trim()) {
        errors.email = 'Email address is required';
      } else if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email.trim())) {
        errors.email = 'Please enter a valid email address';
      }
    } else {
      if (!/^[6-9][0-9]{9}$/.test(phoneNumber)) {
        errors.phoneNumber = 'Enter a valid 10-digit Indian mobile number';
      }
    }



    if (!password) {
      errors.password = 'Password is required';
    } else if (password.length < 8) {
      errors.password = 'Password must be at least 8 characters';
    } else if (!/[A-Z]/.test(password) ||
               !/[a-z]/.test(password) ||
               !/[0-9]/.test(password) ||
               !/[!-/:-@[-`{-~]/.test(password)) {
      errors.password = 'Password must contain uppercase, lowercase, number and special character';
    }

    if (!confirmPassword) {
      errors.confirmPassword = 'Confirm your password';
    } else if (password !== confirmPassword) {
      errors.confirmPassword = 'Passwords do not match';
    }

    if (!termsAccepted) {
      errors.termsAccepted = 'You must accept the Emergency Protocol & Authorization terms';
    }

    setValidationErrors(errors);
    return Object.keys(errors).length === 0;
  };

  const handleSubmit = async (e) => {
    
    e.preventDefault();
    setError('');
    setSuccessMessage('');

    if (!validate()) {
      return;
    }

    setLoading(true);

    try {
      // Assemble registration payload with role-specific optional attributes
      const registrationPayload = {
        username: username.trim(),
        password,
        confirmPassword,
        role: role === 'ADMIN' ? 'FIELD_RESPONDER' : role, // Client safeguard against admin registration
        fullName: fullName.trim(),
        email: signupMethod === 'email' ? email.trim() : null,
        phoneNumber: signupMethod === 'phone' ? '+91' + phoneNumber : null,
        department: role === 'EMERGENCY_OFFICIAL' ? department.trim() : '',
        designation: role === 'EMERGENCY_OFFICIAL' ? designation.trim() : '',
        officeLocation: role === 'EMERGENCY_OFFICIAL' ? officeLocation.trim() : '',
        responderCategory: role === 'FIELD_RESPONDER' ? responderCategory.trim() : '',
        employeeId: role === 'FIELD_RESPONDER' ? employeeId.trim() : '',
        baseLocation: role === 'FIELD_RESPONDER' ? baseLocation.trim() : ''
      };

      await authService.requestOtp(registrationPayload);
      setIdentifier(registrationPayload.email || registrationPayload.phoneNumber);
      setOtpSent(true);
      setOtp('');
      startTimers();
      setPassword('');
      setConfirmPassword('');
      setSuccessMessage(signupMethod === 'phone'
        ? 'Verification code sent to your mobile number.'
        : 'Verification code sent to your email.');
    } catch (err) {
      
      let errorMsg = 'Registration failed. Please verify your details.';

      if (err.response?.status === 409) {
        errorMsg = err.response?.data?.message || 'A user with this username already exists.';
      } else if (err.response?.status === 400) {
        errorMsg = err.response?.data?.message || 'Invalid registration details. Please check the form.';
      } else if (err.message && !err.response) {
        errorMsg = 'Unable to connect to the authentication service. Please ensure the API Gateway is online.';
      } else if (err.response?.data?.message) {
        errorMsg = err.response.data.message;
      }

      setError(errorMsg);
    } finally {
      setLoading(false);
    }
  };

  // Password criteria checklist helpers
  const hasMinLength = password.length >= 8;
  const hasUppercase = /[A-Z]/.test(password);
  const hasLowercase = /[a-z]/.test(password);
  const hasNumber = /[0-9]/.test(password);
  const hasSpecial = /[!-/:-@[-`{-~]/.test(password);
  const hasMatch = password && confirmPassword && password === confirmPassword;

  return (
    <div className="login-container signup-container">
      {/* Light geometric background accents */}
      <div className="login-bg-shape login-bg-shape-1" />
      <div className="login-bg-shape login-bg-shape-2" />

      <div className="login-card signup-card">
        {/* Header with Aegis emergency icon */}
        <div className="login-header">
          <div className="login-logo">
            <ShieldAlert size={30} />
          </div>
          <div className="login-badge-pill">
            <span className="live-dot" />
            <span>PERSONNEL ENROLLMENT</span>
          </div>
          <h1 className="login-title">Aegis Emergency Response System</h1>
          <p className="login-subtitle">
            Create an authorized account for emergency incident coordination and field rescue operations.
          </p>
        </div>

        {error && (
          <div className="alert-box alert-error login-alert" role="alert">
            <AlertCircle size={18} style={{ flexShrink: 0 }} />
            <span>{error}</span>
          </div>
        )}

        {successMessage && (
          <div className="alert-box alert-success login-alert" role="alert">
            <CheckCircle2 size={18} style={{ flexShrink: 0 }} />
            <span>{successMessage}</span>
          </div>
        )}

        {otpSent ? (
          <form onSubmit={handleVerifyOtp} className="signup-form" noValidate>
            <div className="role-fields-box">
              <div className="role-fields-title">
                {signupMethod === 'phone' ? <Phone size={20} /> : <Mail size={20} />}
                <span>{signupMethod === 'phone'
                  ? 'Verify Your Mobile Number'
                  : 'Verify Your Email Address'}</span>
              </div>

              <p style={{ textAlign: 'center' }}>
                Enter the 6-digit verification code sent to
              </p>

              <p style={{ textAlign: 'center', fontWeight: 600 }}>
                {identifier}
              </p>

              <div className="form-group">
                <label className="form-label" htmlFor="otp">
                  Verification Code
                </label>

                <input
                  id="otp"
                  type="text"
                  inputMode="numeric"
                  autoComplete="one-time-code"
                  maxLength={6}
                  className="form-input"
                  placeholder="000000"
                  value={otp}
                  onChange={(e) => setOtp(
                    e.target.value.replace(/[^0-9]/g, '').slice(0, 6)
                  )}
                  disabled={loading}
                  style={{
                    textAlign: 'center',
                    fontSize: '28px',
                    letterSpacing: '12px',
                    height: '60px'
                  }}
                  autoFocus
                />
              </div>

              <p style={{ textAlign: 'center', color: '#64748b' }}>
                {expiry > 0
                  ? `Code expires in ${Math.floor(expiry / 60)}:${String(expiry % 60).padStart(2, '0')}`
                  : 'Verification code expired. Request a new code.'}
              </p>

              <button
                type="submit"
                className="btn btn-primary login-btn"
                disabled={loading || otp.length !== 6 || expiry === 0}
              >
                {loading ? 'Processing...' : 'Verify & Create Account'}
              </button>

              <button
                type="button"
                className="btn login-btn"
                onClick={handleResendOtp}
                disabled={loading || cooldown > 0}
                style={{ marginTop: '12px', color: '#2563eb' }}
              >
                {cooldown > 0
                  ? `Resend code in ${cooldown}s`
                  : 'Resend Verification Code'}
              </button>
            </div>
          </form>
        ) : (
          <form onSubmit={handleSubmit} className="signup-form" noValidate>
          {/* Section 1: Basic Information */}
          <div className="signup-section-label">1. Primary Account Details</div>

          <div className="form-grid-2">
            {/* Full Name */}
            <div className="form-group">
              <label className="form-label" htmlFor="fullName">
                Full Name <span className="required-star">*</span>
              </label>
              <div className="input-wrapper">
                <span className="input-icon">
                  <User size={16} />
                </span>
                <input
                  id="fullName"
                  type="text"
                  className={`form-input ${validationErrors.fullName ? 'error' : ''}`}
                  placeholder="e.g. Capt. Sarah Connor"
                  value={fullName}
                  onChange={(e) => {
                    setFullName(e.target.value);
                    if (validationErrors.fullName) {
                      setValidationErrors((prev) => ({ ...prev, fullName: null }));
                    }
                  }}
                  disabled={loading}
                  autoComplete="name"
                  autoFocus
                />
              </div>
              {validationErrors.fullName && (
                <span className="form-error-text">{validationErrors.fullName}</span>
              )}
            </div>

            {/* Username */}
            <div className="form-group">
              <label className="form-label" htmlFor="username">
                Username <span className="required-star">*</span>
              </label>
              <div className="input-wrapper">
                <span className="input-icon">
                  <User size={16} />
                </span>
                <input
                  id="username"
                  type="text"
                  className={`form-input ${validationErrors.username ? 'error' : ''}`}
                  placeholder="Unique sign-in username"
                  value={username}
                  onChange={(e) => {
                    setUsername(e.target.value);
                    if (validationErrors.username) {
                      setValidationErrors((prev) => ({ ...prev, username: null }));
                    }
                  }}
                  disabled={loading}
                  autoComplete="username"
                />
              </div>
              {validationErrors.username && (
                <span className="form-error-text">{validationErrors.username}</span>
              )}
            </div>
          </div>

          <div className="form-group">
            <label className="form-label">Register using</label>

            <div className="role-selector-grid">
              <button
                type="button"
                className={`role-select-card ${signupMethod === 'email' ? 'selected' : ''}`}
                onClick={() => {
                  setSignupMethod('email');
                  setError('');
                  setValidationErrors({});
                }}
                disabled={loading}
                aria-pressed={signupMethod === 'email'}
              >
                <Mail size={18} />
                Email Address
              </button>

              <button
                type="button"
                className={`role-select-card ${signupMethod === 'phone' ? 'selected' : ''}`}
                onClick={() => {
                  setSignupMethod('phone');
                  setError('');
                  setValidationErrors({});
                }}
                disabled={loading}
                aria-pressed={signupMethod === 'phone'}
              >
                <Phone size={18} />
                Phone Number
              </button>
            </div>
          </div>

          {signupMethod === 'email' ? (
            <div className="form-group">
              <label className="form-label" htmlFor="email">
                Email Address <span className="required-star">*</span>
              </label>

              <div className="input-wrapper">
                <span className="input-icon">
                  <Mail size={16} />
                </span>

                <input
                  id="email"
                  type="email"
                  className={`form-input ${validationErrors.email ? 'error' : ''}`}
                  placeholder="Enter your email address"
                  value={email}
                  onChange={(e) => {
                    setEmail(e.target.value);
                    setValidationErrors((prev) => ({
                      ...prev, email: null
                    }));
                  }}
                  disabled={loading}
                  autoComplete="email"
                />
              </div>

              {validationErrors.email && (
                <span className="form-error-text">
                  {validationErrors.email}
                </span>
              )}

              <small style={{ color: '#64748b' }}>
                A 6-digit verification code will be sent to your email.
              </small>
            </div>
          ) : (
            <div className="form-group">
              <label className="form-label" htmlFor="phoneNumber">
                Mobile Number <span className="required-star">*</span>
              </label>

              <div style={{ display: 'flex', gap: '8px' }}>
                <div style={{
                  display: 'flex',
                  alignItems: 'center',
                  padding: '0 14px',
                  border: '1px solid #d6e0ef',
                  borderRadius: '6px',
                  fontWeight: 600,
                  background: '#f8fafc'
                }}>
                  +91
                </div>

                <input
                  id="phoneNumber"
                  type="tel"
                  inputMode="numeric"
                  maxLength={10}
                  className="form-input"
                  placeholder="Enter 10-digit mobile number"
                  value={phoneNumber}
                  onChange={(e) => setPhoneNumber(
                    e.target.value.replace(/[^0-9]/g, '').slice(0, 10)
                  )}
                  disabled={loading}
                  autoComplete="tel-national"
                />
              </div>

              {validationErrors.phoneNumber && (
                <span className="form-error-text">
                  {validationErrors.phoneNumber}
                </span>
              )}

              <small style={{ color: '#64748b' }}>
                A 6-digit verification code will be sent via SMS.
              </small>
            </div>
          )}

          {/* Section 2: Operational Role Selection */}
          <div className="signup-section-label" style={{ marginTop: '6px' }}>
            2. Operational Role & Clearance
          </div>

          <div className="role-selector-grid">
            <label
              className={`role-select-card ${role === 'EMERGENCY_OFFICIAL' ? 'selected' : ''}`}
            >
              <input
                type="radio"
                name="userRole"
                value="EMERGENCY_OFFICIAL"
                checked={role === 'EMERGENCY_OFFICIAL'}
                onChange={() => setRole('EMERGENCY_OFFICIAL')}
                className="role-radio"
              />
              <div className="role-card-content">
                <div className="role-card-header">
                  <Building size={18} className="role-icon" />
                  <span className="role-title">Emergency Official</span>
                </div>
                <p className="role-desc">
                  Command center operators, dispatchers, incident commanders, and municipal coordinators.
                </p>
              </div>
            </label>

            <label
              className={`role-select-card ${role === 'FIELD_RESPONDER' ? 'selected' : ''}`}
            >
              <input
                type="radio"
                name="userRole"
                value="FIELD_RESPONDER"
                checked={role === 'FIELD_RESPONDER'}
                onChange={() => setRole('FIELD_RESPONDER')}
                className="role-radio"
              />
              <div className="role-card-content">
                <div className="role-card-header">
                  <Flame size={18} className="role-icon" />
                  <span className="role-title">Field Responder</span>
                </div>
                <p className="role-desc">
                  Paramedics, firefighters, rescue crews, search teams, and on-scene response units.
                </p>
              </div>
            </label>
          </div>

          {/* Section 3: Role-Specific Optional Information */}
          {role === 'EMERGENCY_OFFICIAL' && (
            <div className="role-fields-box">
              <div className="role-fields-title">
                <Building size={15} />
                <span>Emergency Official Department & Post Details (Optional)</span>
              </div>
              <div className="form-grid-3">
                <div className="form-group">
                  <label className="form-label" htmlFor="department">
                    Department / Agency
                  </label>
                  <div className="input-wrapper">
                    <span className="input-icon">
                      <Building size={15} />
                    </span>
                    <input
                      id="department"
                      type="text"
                      className="form-input"
                      placeholder="e.g. Central Dispatch Unit"
                      value={department}
                      onChange={(e) => setDepartment(e.target.value)}
                      disabled={loading}
                    />
                  </div>
                </div>

                <div className="form-group">
                  <label className="form-label" htmlFor="designation">
                    Official Designation
                  </label>
                  <div className="input-wrapper">
                    <span className="input-icon">
                      <Briefcase size={15} />
                    </span>
                    <input
                      id="designation"
                      type="text"
                      className="form-input"
                      placeholder="e.g. Lead Dispatcher"
                      value={designation}
                      onChange={(e) => setDesignation(e.target.value)}
                      disabled={loading}
                    />
                  </div>
                </div>

                <div className="form-group">
                  <label className="form-label" htmlFor="officeLocation">
                    Office / Command Post
                  </label>
                  <div className="input-wrapper">
                    <span className="input-icon">
                      <MapPin size={15} />
                    </span>
                    <input
                      id="officeLocation"
                      type="text"
                      className="form-input"
                      placeholder="e.g. Station 4, Wing B"
                      value={officeLocation}
                      onChange={(e) => setOfficeLocation(e.target.value)}
                      disabled={loading}
                    />
                  </div>
                </div>
              </div>
            </div>
          )}

          {role === 'FIELD_RESPONDER' && (
            <div className="role-fields-box">
              <div className="role-fields-title">
                <Flame size={15} />
                <span>Field Responder Operational Unit Details (Optional)</span>
              </div>
              <div className="form-grid-3">
                <div className="form-group">
                  <label className="form-label" htmlFor="responderCategory">
                    Service Category
                  </label>
                  <select
                    id="responderCategory"
                    className="form-input role-select-input"
                    value={responderCategory}
                    onChange={(e) => setResponderCategory(e.target.value)}
                    disabled={loading}
                  >
                    <option value="">Select Category...</option>
                    <option value="Medical/Ambulance">Medical / Ambulance</option>
                    <option value="Fire and Rescue">Fire & Rescue</option>
                    <option value="Police">Police / Law Enforcement</option>
                    <option value="Search and Rescue">Search & Rescue (SAR)</option>
                    <option value="Disaster Response">Disaster Response Unit</option>
                    <option value="Other">Other Specialist Unit</option>
                  </select>
                </div>

                <div className="form-group">
                  <label className="form-label" htmlFor="employeeId">
                    Badge / Employee ID
                  </label>
                  <div className="input-wrapper">
                    <span className="input-icon">
                      <Briefcase size={15} />
                    </span>
                    <input
                      id="employeeId"
                      type="text"
                      className="form-input"
                      placeholder="e.g. RES-4402"
                      value={employeeId}
                      onChange={(e) => setEmployeeId(e.target.value)}
                      disabled={loading}
                    />
                  </div>
                </div>

                <div className="form-group">
                  <label className="form-label" htmlFor="baseLocation">
                    Base Station / Outpost
                  </label>
                  <div className="input-wrapper">
                    <span className="input-icon">
                      <MapPin size={15} />
                    </span>
                    <input
                      id="baseLocation"
                      type="text"
                      className="form-input"
                      placeholder="e.g. Sector 7 Outpost"
                      value={baseLocation}
                      onChange={(e) => setBaseLocation(e.target.value)}
                      disabled={loading}
                    />
                  </div>
                </div>
              </div>
            </div>
          )}

          {/* Section 4: Security Credentials */}
          <div className="signup-section-label" style={{ marginTop: '6px' }}>
            3. Security Credentials
          </div>

          <div className="form-grid-2">
            {/* Password */}
            <div className="form-group">
              <label className="form-label" htmlFor="password">
                Password <span className="required-star">*</span>
              </label>
              <div className="input-wrapper">
                <span className="input-icon">
                  <Lock size={16} />
                </span>
                <input
                  id="password"
                  type={showPassword ? 'text' : 'password'}
                  className={`form-input ${validationErrors.password ? 'error' : ''}`}
                  placeholder="Min. 8 characters"
                  value={password}
                  onChange={(e) => {
                    setPassword(e.target.value);
                    if (validationErrors.password) {
                      setValidationErrors((prev) => ({ ...prev, password: null }));
                    }
                  }}
                  disabled={loading}
                  autoComplete="new-password"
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

            {/* Confirm Password */}
            <div className="form-group">
              <label className="form-label" htmlFor="confirmPassword">
                Confirm Password <span className="required-star">*</span>
              </label>
              <div className="input-wrapper">
                <span className="input-icon">
                  <Lock size={16} />
                </span>
                <input
                  id="confirmPassword"
                  type={showConfirmPassword ? 'text' : 'password'}
                  className={`form-input ${validationErrors.confirmPassword ? 'error' : ''}`}
                  placeholder="Re-enter password"
                  value={confirmPassword}
                  onChange={(e) => {
                    setConfirmPassword(e.target.value);
                    if (validationErrors.confirmPassword) {
                      setValidationErrors((prev) => ({ ...prev, confirmPassword: null }));
                    }
                  }}
                  disabled={loading}
                  autoComplete="new-password"
                />
                <button
                  type="button"
                  className="password-toggle-btn"
                  onClick={() => setShowConfirmPassword((prev) => !prev)}
                  aria-label={showConfirmPassword ? 'Hide confirm password' : 'Show confirm password'}
                  tabIndex={-1}
                >
                  {showConfirmPassword ? <EyeOff size={16} /> : <Eye size={16} />}
                </button>
              </div>
              {validationErrors.confirmPassword && (
                <span className="form-error-text">{validationErrors.confirmPassword}</span>
              )}
            </div>
          </div>

          {/* Password policy checks */}
          <div className="password-policy-card signup-password-policy">
            <div className="policy-list">
              <span className={`policy-item ${hasMinLength ? 'met' : ''}`}>
                {hasMinLength ? <Check size={12} /> : <X size={12} />} At least 8 characters
              </span>
              <span className={`policy-item ${hasUppercase ? 'met' : ''}`}>
                {hasUppercase ? <Check size={12} /> : <X size={12} />} Uppercase letter
              </span>
              <span className={`policy-item ${hasLowercase ? 'met' : ''}`}>
                {hasLowercase ? <Check size={12} /> : <X size={12} />} Lowercase letter
              </span>
              <span className={`policy-item ${hasNumber ? 'met' : ''}`}>
                {hasNumber ? <Check size={12} /> : <X size={12} />} Number
              </span>
              <span className={`policy-item ${hasSpecial ? 'met' : ''}`}>
                {hasSpecial ? <Check size={12} /> : <X size={12} />} Special character
              </span>
<span className={`policy-item ${hasMatch ? 'met' : ''}`}>
                {hasMatch ? <Check size={12} /> : <X size={12} />} Passwords match
              </span>
            </div>
          </div>

          {/* Terms & Conditions Checkbox */}
          <div className="terms-agreement-row">
            <label className="terms-checkbox-label">
              <input
                type="checkbox"
                checked={termsAccepted}
                onChange={(e) => {
                  setTermsAccepted(e.target.checked);
                  if (validationErrors.termsAccepted) {
                    setValidationErrors((prev) => ({ ...prev, termsAccepted: null }));
                  }
                }}
                className="terms-checkbox"
                disabled={loading}
              />
              <span className="terms-text">
                I hereby acknowledge and agree to comply with Aegis Emergency Response protocols, data confidentiality requirements, and authorized operational conduct.
              </span>
            </label>
            {validationErrors.termsAccepted && (
              <span className="form-error-text terms-error">
                {validationErrors.termsAccepted}
              </span>
            )}
          </div>

          {/* Submit Button */}
          <button
            type="submit"
            className="btn btn-primary login-btn"
            disabled={loading}
          >
            {loading ? (
              <>
                <Loader2 size={18} className="spin" />
                <span>Sending Verification Code...</span>
              </>
            ) : (
              <>
                <span>Send Verification Code</span>
                <ArrowRight size={16} />
              </>
            )}
          </button>
        </form>
        )}

        {/* Link back to login */}
        <div className="signup-switch-footer">
          <span>Already registered in the Aegis system?</span>
          <Link to="/login" className="signup-link">
            Sign In to Dashboard
          </Link>
        </div>

        <div className="login-security-notice">
          <div className="notice-icon">
            <Radio size={14} />
          </div>
          <span>Account enrollment is strictly for verified emergency and rescue personnel. Administrative clearance is granted exclusively by System Administrators.</span>
        </div>

        <div className="login-footer">
          <span>Aegis Preparedness & Emergency Response · Version 2.0</span>
        </div>
      </div>
    </div>
  );
};

export default SignUp;

