import { Navigate, Route, Routes, useLocation } from 'react-router-dom';
import { useEffect } from 'react';
import Navbar from './components/Navbar';
import Footer from './components/Footer';
import { useAuth } from './auth';
import Home from './pages/Home';
import Halls from './pages/Halls';
import HallDetails from './pages/HallDetails';
import Login from './pages/Login';
import Register from './pages/Register';
import NotFound from './pages/NotFound';
import Book from './pages/Book';
import Pay from './pages/Pay';
import MyBookings from './pages/MyBookings';
import Receipt from './pages/Receipt';
import Notifications from './pages/Notifications';
import Profile from './pages/Profile';
import Intro from './fx/Intro';
import Cursor from './fx/Cursor';
import ScrollProgress from './fx/ScrollProgress';

// Pages that need a login send visitors to the login page first,
// and bring them back afterwards.
export function RequireLogin({ children }) {
  const { user, ready } = useAuth();
  const location = useLocation();
  if (!ready) return <div className="page"><p className="muted">Loading…</p></div>;
  if (!user) return <Navigate to="/login" replace state={{ from: location.pathname + location.search }} />;
  return children;
}

export default function App() {
  const { pathname } = useLocation();
  useEffect(() => { window.scrollTo(0, 0); }, [pathname]);

  return (
    <>
      {pathname === '/' && <Intro />}
      <ScrollProgress />
      <Cursor />
      <Navbar />
      <main key={pathname} className="page-in">
        <Routes>
          <Route path="/" element={<Home />} />
          <Route path="/halls" element={<Halls />} />
          <Route path="/halls/:id" element={<HallDetails />} />
          <Route path="/login" element={<Login />} />
          <Route path="/register" element={<Register />} />
          <Route path="/book/:id" element={<RequireLogin><Book /></RequireLogin>} />
          <Route path="/pay/:id" element={<RequireLogin><Pay /></RequireLogin>} />
          <Route path="/my-bookings" element={<RequireLogin><MyBookings /></RequireLogin>} />
          <Route path="/receipt/:id" element={<RequireLogin><Receipt /></RequireLogin>} />
          <Route path="/notifications" element={<RequireLogin><Notifications /></RequireLogin>} />
          <Route path="/profile" element={<RequireLogin><Profile /></RequireLogin>} />
          <Route path="*" element={<NotFound />} />
        </Routes>
      </main>
      <Footer />
    </>
  );
}
