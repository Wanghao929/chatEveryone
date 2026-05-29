import { useState, useEffect } from 'react';
import { useNavigate } from 'react-router-dom';
import { getProfile, updateProfile } from '../api';
import { useAuth } from '../context/AuthContext';

export default function Profile() {
  const { user } = useAuth();
  const navigate = useNavigate();
  const [profile, setProfile] = useState(null);
  const [nickname, setNickname] = useState('');
  const [email, setEmail] = useState('');
  const [error, setError] = useState('');
  const [message, setMessage] = useState('');
  const [loading, setLoading] = useState(false);

  useEffect(() => {
    loadProfile();
  }, []);

  const loadProfile = async () => {
    try {
      const res = await getProfile();
      setProfile(res.data);
      setNickname(res.data.nickname || '');
      setEmail(res.data.email || '');
    } catch (err) {
      setError('加载个人信息失败');
    }
  };

  const handleSave = async (e) => {
    e.preventDefault();
    setError('');
    setMessage('');
    setLoading(true);
    try {
      const res = await updateProfile({
        nickname: nickname.trim(),
        email: email.trim(),
      });
      setProfile(res.data);
      setMessage('个人信息已更新');
    } catch (err) {
      setError(err.response?.data?.message || err.message || '更新失败');
    } finally {
      setLoading(false);
    }
  };

  const formatDate = (dateStr) => {
    if (!dateStr) return '';
    const d = new Date(dateStr);
    return d.toLocaleDateString('zh-CN', {
      year: 'numeric',
      month: '2-digit',
      day: '2-digit',
      hour: '2-digit',
      minute: '2-digit',
    });
  };

  return (
    <div className="profile-container">
      <div className="profile-wrapper">
        <div className="profile-card">
          <div className="profile-header">
            <button className="profile-back-btn" onClick={() => navigate('/')}>
              ← 返回聊天
            </button>
            <h2>个人信息</h2>
          </div>

          {error && <div className="error-msg">{error}</div>}
          {message && <div className="profile-success-msg">{message}</div>}

          {profile && (
            <form onSubmit={handleSave}>
              <div className="profile-avatar-section">
                <div className="profile-avatar">
                  {(profile.nickname || profile.username || '?').charAt(0).toUpperCase()}
                </div>
                <span className="profile-username">@{profile.username}</span>
              </div>

              <div className="form-group">
                <label>用户名</label>
                <input type="text" value={profile.username} disabled className="input-disabled" />
              </div>

              <div className="form-group">
                <label>昵称</label>
                <input
                  type="text"
                  value={nickname}
                  onChange={(e) => setNickname(e.target.value)}
                  placeholder="输入昵称"
                />
              </div>

              <div className="form-group">
                <label>邮箱</label>
                <input
                  type="email"
                  value={email}
                  onChange={(e) => setEmail(e.target.value)}
                  placeholder="输入邮箱（用于密码找回）"
                />
              </div>

              <div className="form-group">
                <label>状态</label>
                <input
                  type="text"
                  value={profile.status === 'online' ? '在线' : '离线'}
                  disabled
                  className="input-disabled"
                />
              </div>

              <div className="form-group">
                <label>注册时间</label>
                <input
                  type="text"
                  value={formatDate(profile.createdAt)}
                  disabled
                  className="input-disabled"
                />
              </div>

              <button type="submit" className="login-btn" disabled={loading}>
                {loading ? '保存中...' : '保存修改'}
              </button>
            </form>
          )}

          {!profile && !error && (
            <div className="spinner" />
          )}
        </div>
      </div>
    </div>
  );
}
