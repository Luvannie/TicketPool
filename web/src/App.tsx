import { BrowserRouter, Link, Route, Routes } from 'react-router';
import { AuthProvider } from './auth/AuthContext';
import { useAuth } from './auth/useAuth';
import { CallbackPage } from './auth/CallbackPage';
import { ErrorBoundary } from './components/ErrorBoundary';
import { EventDetailPage } from './pages/EventDetailPage';
import { BookingPage } from './pages/BookingPage';
import { EventListPage } from './pages/EventListPage';

function Shell() {
  const { user, login, logout } = useAuth();

  return (
    <>
      <header className="app-header">
        <Link to="/">TicketPool</Link>
        {user ? (
          <button onClick={() => void logout()}>Đăng xuất ({user.profile.preferred_username})</button>
        ) : (
          <button onClick={() => void login()}>Đăng nhập</button>
        )}
      </header>
      <main>
        <ErrorBoundary>
          <Routes>
            <Route path="/callback" element={<CallbackPage />} />
            <Route path="*" element={<Protected />} />
          </Routes>
        </ErrorBoundary>
      </main>
    </>
  );
}

function Protected() {
  const { user } = useAuth();
  if (user === undefined) return <p>Đang kiểm tra phiên…</p>;
  if (user === null) return <p>Vui lòng đăng nhập để xem sự kiện.</p>;
  return (
    <Routes>
      <Route path="/" element={<EventListPage />} />
      <Route path="/events/:id" element={<EventDetailPage />} />
      <Route path="/bookings/:id" element={<BookingPage />} />
      <Route path="*" element={<p>Không tìm thấy trang.</p>} />
    </Routes>
  );
}

export function App() {
  return (
    <BrowserRouter>
      <AuthProvider>
        <Shell />
      </AuthProvider>
    </BrowserRouter>
  );
}
