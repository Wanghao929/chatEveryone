import { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { forgotPassword, resetPassword } from '../api';

export default function ForgotPassword() {
  const navigate = useNavigate();
  const [step, setStep] = useState(1); // 1=输入邮箱, 2=输入验证码和新密码
  const [email, setEmail] = useState('');
  const [code, setCode] = useState('');
  const [newPassword, setNewPassword] = useState('');
  const [confirmPassword, setConfirmPassword] = useState('');
  const [error, setError] = useState('');
  const [message, setMessage] = useState('');
  const [loading, setLoading] = useState(false);
  const [sending, setSending] = useState(false);
  const [success, setSuccess] = useState(false);

  const handleSendCode = async (e) => {
    e.preventDefault();
    setError('');
    setMessage('');
    if (!email.trim()) {
      setError('请输入注册邮箱');
      return;
    }
    setSending(true);
    try {
      await forgotPassword(email.trim());
      setMessage('验证码已发送至 ' + email.trim() + '，请查收邮件');
      setStep(2);
    } catch (err) {
      setError(err.response?.data?.message || err.message || '发送失败，请确认邮箱是否正确');
    } finally {
      setSending(false);
    }
  };

  const handleResetPassword = async (e) => {
    e.preventDefault();
    setError('');
    if (!code.trim()) {
      setError('请输入验证码');
      return;
    }
    if (newPassword.length < 6) {
      setError('新密码至少6位');
      return;
    }
    if (newPassword !== confirmPassword) {
      setError('两次输入的密码不一致');
      return;
    }
    setLoading(true);
    try {
      await resetPassword({ email: email.trim(), code: code.trim(), newPassword });
      setSuccess(true);
    } catch (err) {
      setError(err.response?.data?.message || err.message || '密码重置失败，验证码可能已过期');
    } finally {
      setLoading(false);
    }
  };

  if (success) {
    return (
      <div className="login-page">
        <div className="login-left" />
        <div className="login-right">
          <div className="login-card" style={{ textAlign: 'center' }}>
            <h2>PASSWORD RESET</h2>
            <div className="forgot-message">
              <p>密码重置成功！请使用新密码登录。</p>
            </div>
            <button className="login-btn" onClick={() => navigate('/login')}>
              返回登录
            </button>
          </div>
        </div>
      </div>
    );
  }

  if (step === 2) {
    return (
      <div className="login-page">
        <div className="login-left" />
        <div className="login-right">
          <div className="login-card">
            <h2>RESET PASSWORD</h2>
            {message && <div className="success-msg">{message}</div>}
            {error && <div className="error-msg">{error}</div>}
            <form onSubmit={handleResetPassword}>
              <div className="login-input-group">
                <input
                  type="text"
                  value={code}
                  onChange={(e) => setCode(e.target.value)}
                  placeholder="Enter verification code"
                  maxLength={6}
                />
              </div>
              <div className="login-input-group">
                <input
                  type="password"
                  value={newPassword}
                  onChange={(e) => setNewPassword(e.target.value)}
                  placeholder="New password (min. 6 characters)"
                />
              </div>
              <div className="login-input-group">
                <input
                  type="password"
                  value={confirmPassword}
                  onChange={(e) => setConfirmPassword(e.target.value)}
                  placeholder="Confirm new password"
                />
              </div>
              <button type="submit" className="login-btn" disabled={loading}>
                {loading ? '重置中...' : 'RESET PASSWORD'}
              </button>
            </form>
            <div className="login-footer">
              记起密码了？<Link to="/login">立即登录</Link>
            </div>
          </div>
        </div>
      </div>
    );
  }

  return (
    <div className="login-page">
      <div className="login-left" />
      <div className="login-right">
        <div className="login-card">
          <h2>FORGOT PASSWORD</h2>
          {error && <div className="error-msg">{error}</div>}
          <p className="forgot-desc">
            请输入您的注册邮箱，系统将发送验证码到您的邮箱。
          </p>
          <form onSubmit={handleSendCode}>
            <div className="login-input-group">
              <input
                type="email"
                value={email}
                onChange={(e) => setEmail(e.target.value)}
                placeholder="Enter your email"
              />
            </div>
            <button type="submit" className="login-btn" disabled={sending}>
              {sending ? '发送中...' : 'SEND CODE'}
            </button>
          </form>
          <div className="login-footer">
            记起密码了？<Link to="/login">立即登录</Link>
          </div>
        </div>
      </div>
    </div>
  );
}
