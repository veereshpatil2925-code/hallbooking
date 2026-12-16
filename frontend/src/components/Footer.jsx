import { Link } from 'react-router-dom';

export default function Footer() {
  return (
    <footer className="foot">
      <div className="foot-in">
        <div>
          <p className="foot-brand">Function Hall Booking</p>
          <p className="foot-text">Halls for weddings, receptions, engagements and every celebration. Check a date, see the price and book in a minute.</p>
        </div>
        <div className="foot-links">
          <Link to="/halls">All halls</Link>
          <Link to="/my-bookings">My bookings</Link>
          <a href="/swagger-ui.html">API docs</a>
        </div>
      </div>
      <p className="foot-base">© {new Date().getFullYear()} Function Hall Booking</p>
    </footer>
  );
}
