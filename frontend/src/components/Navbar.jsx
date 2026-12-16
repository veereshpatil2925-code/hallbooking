import { Link, NavLink, useNavigate } from 'react-router-dom';
import { useAuth } from '../auth';

export default function Navbar() {
  const { user, logout } = useAuth();
  const navigate = useNavigate();

  const onLogout = async () => {
    await logout();
    navigate('/');
  };

  return (
    <header className="nav">
      <div className="nav-in">
        <Link to="/" className="brand">Function Hall Booking</Link>
        <nav className="nav-links" aria-label="Main">
          <NavLink to="/" end>Home</NavLink>
          <NavLink to="/halls">Halls</NavLink>
          {user ? (
            <>
              {user.role === 'ADMIN'
                ? <a href="/admin">Admin panel</a>
                : <NavLink to="/my-bookings">My bookings</NavLink>}
              <NavLink to="/notifications" className="bell" aria-label={user.unread ? `${user.unread} new notifications` : 'Notifications'}>
                🔔{user.unread > 0 && <span className="bell-count">{user.unread}</span>}
              </NavLink>
              <NavLink to="/profile">{user.name}</NavLink>
              <button type="button" className="link-btn" onClick={onLogout}>Log out</button>
            </>
          ) : (
            <>
              <NavLink to="/login">Log in</NavLink>
              <NavLink to="/register" className="nav-cta">Register</NavLink>
            </>
          )}
        </nav>
      </div>
    </header>
  );
}
