import { useEffect, useState } from 'react';
import { Link, NavLink, useLocation, useNavigate } from 'react-router-dom';
import { useAuth } from '../auth';

// Simple arch mark used as the logo
export function Mark() {
  return (
    <svg className="mark" viewBox="0 0 32 32" aria-hidden="true">
      <path d="M5 29V14a11 11 0 0 1 22 0v15" fill="none" stroke="currentColor" strokeWidth="2.4" />
      <path d="M11 29v-9a5 5 0 0 1 10 0v9" fill="none" stroke="currentColor" strokeWidth="2.4" />
      <circle cx="16" cy="7.5" r="1.8" fill="currentColor" />
    </svg>
  );
}

export default function Navbar() {
  const { user, logout } = useAuth();
  const navigate = useNavigate();
  const { pathname } = useLocation();
  const [open, setOpen] = useState(false);

  const [stuck, setStuck] = useState(false);
  const [hidden, setHidden] = useState(false);

  useEffect(() => { setOpen(false); }, [pathname]);

  useEffect(() => {
    let last = window.scrollY;
    const onScroll = () => {
      const y = window.scrollY;
      setStuck(y > 40);
      setHidden(y > 300 && y > last + 4);
      if (y < last - 4) setHidden(false);
      last = y;
    };
    window.addEventListener('scroll', onScroll, { passive: true });
    return () => window.removeEventListener('scroll', onScroll);
  }, []);

  const onLogout = async () => {
    await logout();
    navigate('/');
  };

  return (
    <header className={`nav${stuck ? ' stuck' : ''}${hidden && !open ? ' hide' : ''}`}>
      <div className="nav-in">
        <Link to="/" className="brand"><Mark /><span>Function Hall Booking</span></Link>
        <button type="button" className="menu-btn" aria-expanded={open} aria-controls="main-menu" onClick={() => setOpen(!open)}>
          {open ? 'Close' : 'Menu'}
        </button>
        <nav id="main-menu" className={`nav-links${open ? ' open' : ''}`} aria-label="Main">
          <NavLink to="/" end>Home</NavLink>
          <NavLink to="/halls">Halls</NavLink>
          {user ? (
            <>
              {user.role === 'ADMIN'
                ? <a href="/admin">Admin panel</a>
                : <NavLink to="/my-bookings">My bookings</NavLink>}
              <NavLink to="/notifications" className="bell" aria-label={user.unread ? `Notifications, ${user.unread} new` : 'Notifications'}>
                <svg viewBox="0 0 24 24" aria-hidden="true"><path d="M6 16V11a6 6 0 0 1 12 0v5l1.5 2h-15zM10 20a2 2 0 0 0 4 0" fill="none" stroke="currentColor" strokeWidth="1.8" /></svg>
                <span className="only-menu">Notifications</span>
                {user.unread > 0 && <span className="bell-count">{user.unread}</span>}
              </NavLink>
              <NavLink to="/profile" className="nav-user"><span className="avatar" aria-hidden="true">{user.name.charAt(0).toUpperCase()}</span>{user.name.split(' ')[0]}</NavLink>
              <button type="button" className="link-btn" onClick={onLogout}>Log out</button>
            </>
          ) : (
            <>
              <NavLink to="/login">Log in</NavLink>
              <NavLink to="/register" className="btn small nav-cta">Create account</NavLink>
            </>
          )}
        </nav>
      </div>
    </header>
  );
}
