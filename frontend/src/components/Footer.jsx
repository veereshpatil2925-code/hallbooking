import { Link } from 'react-router-dom';
import { Mark } from './Navbar';

export default function Footer() {
  return (
    <footer className="foot">
      <div className="foot-in">
        <div className="foot-about">
          <p className="foot-brand"><Mark /> Function Hall Booking</p>
          <p className="foot-text">Halls in Bidar for weddings, receptions, engagements, birthdays and conferences. Check a date, see the full price and book online.</p>
        </div>
        <div className="foot-col">
          <p className="foot-head">Book</p>
          <Link to="/halls">All halls</Link>
          <Link to="/my-bookings">My bookings</Link>
          <Link to="/notifications">Notifications</Link>
        </div>
        <div className="foot-col">
          <p className="foot-head">Account</p>
          <Link to="/login">Log in</Link>
          <Link to="/register">Create account</Link>
          <a href="/forgot-password">Forgot password</a>
        </div>
        <div className="foot-col">
          <p className="foot-head">More</p>
          <a href="/classic">Classic website</a>
          <a href="/swagger-ui.html">API documentation</a>
        </div>
      </div>
      <p className="foot-base">© {new Date().getFullYear()} Function Hall Booking, Bidar</p>
    </footer>
  );
}
