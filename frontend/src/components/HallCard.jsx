import { Link } from 'react-router-dom';
import { rupees } from '../api';
import Stars from './Stars';
import HallImage from './HallImage';

export default function HallCard({ hall, date }) {
  const to = `/halls/${hall.id}${date ? `?date=${date}` : ''}`;
  return (
    <article className="hall-card">
      <Link to={to} className="hall-img" tabIndex={-1} aria-hidden="true">
        <HallImage src={hall.imageUrl} name={hall.name} />
      </Link>
      <div className="hall-body">
        <div className="hall-title">
          <h3><Link to={to}>{hall.name}</Link></h3>
          <Stars rating={hall.rating} count={hall.reviews} />
        </div>
        <p className="muted hall-loc">{hall.location}</p>
        <div className="hall-facts">
          <span>Up to <b>{hall.capacity}</b> guests</span>
          <span className="price"><b>{rupees(hall.pricePerDay)}</b> per day</span>
        </div>
      </div>
    </article>
  );
}
