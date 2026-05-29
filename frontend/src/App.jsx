import { Routes, Route, Navigate } from 'react-router-dom';
import { useAuth } from './context/AuthContext';
import Login from './components/Login';
import Register from './components/Register';
import ForgotPassword from './components/ForgotPassword';
import Chat from './components/Chat';
import Profile from './components/Profile';

function App() {
  const { token, loading } = useAuth();

  if (loading) {
    return <div className="spinner" />;
  }

  return (
    <Routes>
      <Route path="/login" element={token ? <Navigate to="/" /> : <Login />} />
      <Route path="/register" element={token ? <Navigate to="/" /> : <Register />} />
      <Route path="/forgot-password" element={token ? <Navigate to="/" /> : <ForgotPassword />} />
      <Route path="/profile" element={token ? <Profile /> : <Navigate to="/login" />} />
      <Route path="/*" element={token ? <Chat /> : <Navigate to="/login" />} />
    </Routes>
  );
}

export default App;
