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
        <span className="price-tag">{rupees(hall.pricePerDay)}<small>/day</small></span>
      </Link>
      <div className="hall-body">
        <div className="hall-title">
          <h3><Link to={to}>{hall.name}</Link></h3>
          <Stars rating={hall.rating} count={hall.reviews} />
        </div>
        <p className="hall-loc">{hall.location}</p>
        <div className="hall-facts">
          <span className="cap-badge">Up to {hall.capacity} guests</span>
          <span className="go">View hall</span>
        </div>
      </div>
    </article>
  );
}
