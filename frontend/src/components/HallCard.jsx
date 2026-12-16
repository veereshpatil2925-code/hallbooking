import { Link } from 'react-router-dom';
import { rupees } from '../api';
import Stars from './Stars';

export default function HallCard({ hall, date }) {
  const to = `/halls/${hall.id}${date ? `?date=${date}` : ''}`;
  return (
    <article className="hall-card">
      <Link to={to} className="hall-img">
        {hall.imageUrl
          ? <img src={hall.imageUrl} alt={hall.name} loading="lazy" />
          : <div className="hall-img-empty" aria-hidden="true">🏛️</div>}
      </Link>
      <div className="hall-body">
        <h3><Link to={to}>{hall.name}</Link></h3>
        <p className="muted">{hall.location}</p>
        <Stars rating={hall.rating} count={hall.reviews} />
        <div className="hall-facts">
          <span><b>{hall.capacity}</b> guests</span>
          <span><b>{rupees(hall.pricePerDay)}</b> / day</span>
        </div>
        <Link to={to} className="btn btn-outline">View hall</Link>
      </div>
    </article>
  );
}
