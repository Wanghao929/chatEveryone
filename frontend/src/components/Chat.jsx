import { useState, useEffect, useRef, useCallback } from 'react';
import { useAuth } from '../context/AuthContext';
import { useNavigate } from 'react-router-dom';
import {
  getFriends,
  getConversation,
  sendFriendRequest,
  getPendingRequests,
  acceptRequest,
  rejectRequest,
  deleteFriend,
  searchUsers,
  markAsRead,
} from '../api';

export default function Chat() {
  const { user, logout, token } = useAuth();
  const navigate = useNavigate();
  const [friends, setFriends] = useState([]);
  const [selectedFriend, setSelectedFriend] = useState(null);
  const [messages, setMessages] = useState([]);
  const [inputMsg, setInputMsg] = useState('');
  const [pendingRequests, setPendingRequests] = useState([]);
  const [searchKeyword, setSearchKeyword] = useState('');
  const [searchResults, setSearchResults] = useState([]);
  const [showSearch, setShowSearch] = useState(false);
  const [otherTyping, setOtherTyping] = useState(false); // 对方正在输入

  const wsRef = useRef(null);
  const messagesEndRef = useRef(null);
  const textareaRef = useRef(null);
  const typingTimeoutRef = useRef(null); // 输入状态超时定时器
  const selectedFriendRef = useRef(null);  // 解决 WS 闭包过期，始终指向当前选中的好友

  // 同步 ref，确保 WebSocket onmessage 中始终能读到最新值
  useEffect(() => {
    selectedFriendRef.current = selectedFriend;
  }, [selectedFriend]);

  // 滚动到底部
  const scrollToBottom = () => {
    messagesEndRef.current?.scrollIntoView({ behavior: 'smooth' });
  };

  // 加载好友列表
  const loadFriends = useCallback(async () => {
    try {
      const res = await getFriends();
      setFriends(res.data);
    } catch (e) {
      console.error('加载好友列表失败', e);
    }
  }, []);

  // 加载待处理请求
  const loadRequests = useCallback(async () => {
    try {
      const res = await getPendingRequests();
      setPendingRequests(res.data);
    } catch (e) {}
  }, []);

  useEffect(() => {
    loadFriends();
    loadRequests();
  }, [loadFriends, loadRequests]);

  // 连接 WebSocket
  useEffect(() => {
    if (!token) return;
    const protocol = window.location.protocol === 'https:' ? 'wss:' : 'ws:';
    const wsUrl = `${protocol}//${window.location.host}/ws/chat?token=${token}`;

    const ws = new WebSocket(wsUrl);
    wsRef.current = ws;

    ws.onopen = () => console.log('WebSocket 已连接');

    ws.onmessage = (event) => {
      try {
        const data = JSON.parse(event.data);
        if (data.type === 'message') {
          setMessages((prev) => [...prev, data]);
          loadFriends();
        } else if (data.type === 'message_sent') {
          // 消息确认
        } else if (data.type === 'friend_status') {
          setFriends((prev) =>
            prev.map((f) =>
              f.id === data.userId ? { ...f, online: data.status === 'online' } : f
            )
          );
        } else if (data.type === 'typing') {
          // 对方输入状态：只有聊天的对方发的才显示（用 ref 避免闭包过期）
          if (data.fromUserId === selectedFriendRef.current?.id) {
            setOtherTyping(data.isTyping);
          }
        }
      } catch (e) {}
    };

    ws.onclose = () => console.log('WebSocket 已断开');
    ws.onerror = () => console.log('WebSocket 连接错误');

    // 心跳
    const heartbeat = setInterval(() => {
      if (ws.readyState === WebSocket.OPEN) {
        ws.send(JSON.stringify({ type: 'heartbeat' }));
      }
    }, 30000);

    return () => {
      clearInterval(heartbeat);
      ws.close();
    };
  }, [token]);

  // 选中好友时加载聊天记录 + 重置输入状态
  useEffect(() => {
    if (selectedFriend) {
      getConversation(selectedFriend.id, 0, 100)
        .then((res) => {
          setMessages(res.data.reverse());
          setTimeout(scrollToBottom, 100);
        })
        .catch(console.error);
      markAsRead(selectedFriend.id).catch(() => {});
      loadFriends();
      setOtherTyping(false); // 切换好友时重置输入状态
    }
  }, [selectedFriend]);

  // 新消息时滚动到底部
  useEffect(() => {
    if (messages.length > 0) {
      scrollToBottom();
    }
  }, [messages.length]);

  // ===== 输入状态通知 =====
  const sendTypingStatus = (isTyping) => {
    if (!wsRef.current || wsRef.current.readyState !== WebSocket.OPEN || !selectedFriend) return;
    wsRef.current.send(JSON.stringify({
      type: 'typing',
      toUserId: selectedFriend.id,
      isTyping,
    }));
  };

  // 发送消息
  const handleSend = () => {
    const content = inputMsg.trim();
    if (!content || !selectedFriend || !wsRef.current) return;

    // 发送前先停止输入状态提示
    clearTimeout(typingTimeoutRef.current);
    sendTypingStatus(false);

    const msgData = {
      type: 'message',
      toUserId: selectedFriend.id,
      content,
    };

    wsRef.current.send(JSON.stringify(msgData));

    // 乐观更新
    const tempMsg = {
      id: Date.now(),
      fromUserId: user.id,
      toUserId: selectedFriend.id,
      content,
      createdAt: new Date().toISOString(),
    };
    setMessages((prev) => [...prev, tempMsg]);
    setInputMsg('');
    textareaRef.current?.focus();
  };

  const handleKeyDown = (e) => {
    if (e.key === 'Enter' && !e.shiftKey) {
      e.preventDefault();
      handleSend();
    }
  };

  // 搜索用户
  const handleSearch = async () => {
    if (!searchKeyword.trim()) return;
    setShowSearch(true);
    try {
      const res = await searchUsers(searchKeyword.trim());
      setSearchResults(res.data);
    } catch (e) {}
  };

  // 添加好友
  const handleAddFriend = async (toUserId) => {
    try {
      await sendFriendRequest(toUserId);
      alert('好友请求已发送');
      setSearchKeyword('');
      setShowSearch(false);
    } catch (e) {
      alert(e.response?.data?.message || '发送失败');
    }
  };

  // 处理好友请求
  const handleAccept = async (requestId) => {
    try {
      await acceptRequest(requestId);
      loadRequests();
      loadFriends();
    } catch (e) {
      alert(e.response?.data?.message || '操作失败');
    }
  };

  const handleReject = async (requestId) => {
    try {
      await rejectRequest(requestId);
      loadRequests();
    } catch (e) {}
  };

  const handleDeleteFriend = async (friendId) => {
    if (!window.confirm('确定要删除该好友吗？')) return;
    try {
      await deleteFriend(friendId);
      if (selectedFriend?.id === friendId) setSelectedFriend(null);
      loadFriends();
    } catch (e) {}
  };

  // 格式化时间
  const formatTime = (timeStr) => {
    if (!timeStr) return '';
    const d = new Date(timeStr);
    const now = new Date();
    const h = d.getHours().toString().padStart(2, '0');
    const m = d.getMinutes().toString().padStart(2, '0');
    if (d.toDateString() === now.toDateString()) return `${h}:${m}`;
    return `${d.getMonth() + 1}/${d.getDate()} ${h}:${m}`;
  };

  const getInitial = (name) => (name || '?').charAt(0).toUpperCase();

  return (
    <div className="main-layout">
      {/* 侧边栏 */}
      <div className="sidebar">
        <div className="sidebar-header">
          <h3>ChatEveryone</h3>
          <button className="logout-btn" onClick={logout}>
            退出
          </button>
        </div>

        <div className="user-info" onClick={() => navigate('/profile')} title="编辑个人信息">
          <div className="avatar">{getInitial(user?.nickname)}</div>
          <div>
            <div className="name">{user?.nickname || user?.username}</div>
            <div className="username">@{user?.username}</div>
          </div>
          <span className="profile-arrow">›</span>
        </div>

        <div className="search-bar">
          <input
            type="text"
            placeholder="搜索用户并添加好友..."
            value={searchKeyword}
            onChange={(e) => setSearchKeyword(e.target.value)}
            onKeyDown={(e) => e.key === 'Enter' && handleSearch()}
          />
          <button className="btn btn-primary btn-sm" onClick={handleSearch}>
            搜索
          </button>
        </div>

        {/* 搜索结果 */}
        {showSearch && (
          <div style={{ padding: '8px 16px', borderBottom: '1px solid #e5e7eb' }}>
            {searchResults.length === 0 ? (
              <p style={{ color: '#9ca3af', fontSize: 13 }}>暂无结果</p>
            ) : (
              searchResults.map((u) => (
                <div
                  key={u.id}
                  style={{
                    display: 'flex',
                    alignItems: 'center',
                    gap: 8,
                    padding: '8px 0',
                    justifyContent: 'space-between',
                  }}
                >
                  <span style={{ fontSize: 13 }}>{u.nickname || u.username}</span>
                  <button
                    className="btn btn-success btn-sm"
                    onClick={() => handleAddFriend(u.id)}
                  >
                    添加
                  </button>
                </div>
              ))
            )}
            <button
              className="btn btn-sm"
              style={{ color: '#6b7280', marginTop: 4 }}
              onClick={() => { setShowSearch(false); setSearchKeyword(''); }}
            >
              关闭
            </button>
          </div>
        )}

        {/* 好友请求 */}
        {pendingRequests.length > 0 && (
          <div className="request-section">
            <h4>好友请求 ({pendingRequests.length})</h4>
            {pendingRequests.map((req) => (
              <div className="request-item" key={req.requestId}>
                <span>{req.nickname || req.username}</span>
                <div className="actions">
                  <button
                    className="btn btn-success btn-sm"
                    onClick={() => handleAccept(req.requestId)}
                  >
                    接受
                  </button>
                  <button
                    className="btn btn-danger btn-sm"
                    onClick={() => handleReject(req.requestId)}
                  >
                    拒绝
                  </button>
                </div>
              </div>
            ))}
          </div>
        )}

        {/* 好友列表（按最近聊天排序，含最后消息预览） */}
        <div className="friend-list">
          {friends.map((friend) => (
            <div
              key={friend.id}
              className={`friend-item ${selectedFriend?.id === friend.id ? 'active' : ''}`}
              onClick={() => setSelectedFriend(friend)}
            >
              <div className="avatar">
                {getInitial(friend.nickname)}
                {friend.online && <div className="online-dot" />}
              </div>
              <div className="info">
                <div className="name-row">
                  <span className="name-text">{friend.nickname}</span>
                  <div className="msg-meta">
                    {friend.unread > 0 && <span className="unread-badge">{friend.unread > 99 ? '99+' : friend.unread}</span>}
                    <span className="msg-time">{friend.lastMsgTime ? formatTime(friend.lastMsgTime) : ''}</span>
                  </div>
                </div>
                <div className="last-msg">
                  {friend.lastMsg || (friend.online ? '在线' : '离线')}
                </div>
              </div>
              <div className="friend-actions">
                <button
                  className="btn btn-danger btn-sm"
                  onClick={(e) => {
                    e.stopPropagation();
                    handleDeleteFriend(friend.id);
                  }}
                >
                  删除
                </button>
              </div>
            </div>
          ))}
          {friends.length === 0 && (
            <p style={{ textAlign: 'center', color: '#9ca3af', marginTop: 40, fontSize: 14 }}>
              暂无好友，搜索用户并添加
            </p>
          )}
        </div>
      </div>

      {/* 聊天区域 */}
      <div className="chat-area">
        {selectedFriend ? (
          <>
            <div className="chat-header">
              <div className="avatar">{getInitial(selectedFriend.nickname)}</div>
              <div>
                <div className="name-text">{selectedFriend.nickname}</div>
                <div className="online-text">
                  {otherTyping ? '正在输入...' : selectedFriend.online ? '在线' : '离线'}
                </div>
              </div>
            </div>

            <div className="messages-container">
              {messages.map((msg, idx) => (
                <div
                  key={msg.id || idx}
                  className={`message-wrapper ${msg.fromUserId === user.id ? 'own' : ''}`}
                >
                  <div className="message-bubble">{msg.content}</div>
                  <div className="message-time">{formatTime(msg.createdAt)}</div>
                </div>
              ))}
              <div ref={messagesEndRef} />
            </div>

            <div className="message-input-area">
              <textarea
                ref={textareaRef}
                value={inputMsg}
                onChange={(e) => {
                  setInputMsg(e.target.value);
                  // 输入状态：通知对方正在输入，2 秒无操作后自动停止
                  sendTypingStatus(true);
                  clearTimeout(typingTimeoutRef.current);
                  typingTimeoutRef.current = setTimeout(() => sendTypingStatus(false), 2000);
                }}
                onKeyDown={handleKeyDown}
                placeholder="输入消息... (Enter 发送, Shift+Enter 换行)"
                rows={1}
              />
              <button onClick={handleSend} disabled={!inputMsg.trim()}>
                发送
              </button>
            </div>
          </>
        ) : (
          <div className="no-chat">
            <div className="icon">💬</div>
            <p>选择一个好友开始聊天</p>
          </div>
        )}
      </div>
    </div>
  );
}
