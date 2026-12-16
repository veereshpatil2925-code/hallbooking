import { useEffect, useRef, useState } from 'react';
import { createPortal } from 'react-dom';
import { Link } from 'react-router-dom';
import { rupees } from '../api';
import Kolam from './Kolam';
import Stars from './Stars';
import { calm, finePointer } from '../fx/motion';

const ACCENTS = ['#C2185B', '#0E8A8C', '#5B2A86', '#E06A00'];

function HallRow({ hall, index, date, onPeek }) {
  const ref = useRef(null);
  const [broken, setBroken] = useState(false);
  const to = `/halls/${hall.id}${date ? `?date=${date}` : ''}`;
  const photo = hall.imageUrl && !broken;

  useEffect(() => {
    const el = ref.current;
    if (calm() || !('IntersectionObserver' in window)) { el.classList.add('show'); return undefined; }
    const io = new IntersectionObserver(([e]) => {
      if (e.isIntersecting) {
        el.classList.add('show');
        io.disconnect();
        setTimeout(() => { el.style.transitionDelay = '0ms'; }, 1200);
      }
    }, { threshold: 0.15 });
    io.observe(el);
    return () => io.disconnect();
  }, []);

  return (
    <li
      ref={ref}
      className="hall"
      style={{ '--acc': ACCENTS[index % ACCENTS.length], transitionDelay: `${(index % 6) * 90}ms` }}
      onMouseEnter={(e) => onPeek(hall, index, photo, e)}
      onMouseMove={(e) => onPeek(hall, index, photo, e)}
      onMouseLeave={() => onPeek(null)}
    >
      <Link to={to} className="thumb" tabIndex={-1} aria-hidden="true">
        {photo ? <img src={hall.imageUrl} alt="" loading="lazy" onError={() => setBroken(true)} /> : <Kolam index={index} />}
      </Link>
      <div className="hall-info">
        <h3><Link to={to}>{hall.name}</Link></h3>
        <p className="meta">{hall.location}, up to {hall.capacity} guests {hall.reviews > 0 && <Stars rating={hall.rating} count={hall.reviews} />}</p>
        {hall.description && <p className="desc">{hall.description}</p>}
      </div>
      <div className="price">
        <div><strong>{rupees(hall.pricePerDay)}</strong><span>per day</span></div>
        <Link className="btn btn-line" to={to}>Check date</Link>
      </div>
    </li>
  );
}

// List of halls in rows. With a mouse, a large photo floats next to the pointer.
export default function HallList({ halls, date }) {
  const peekRef = useRef(null);
  const [peek, setPeek] = useState(null);
  const canPeek = finePointer() && !calm();

  const onPeek = (hall, index, photo, e) => {
    if (!canPeek) return;
    if (!hall) { setPeek(null); return; }
    if (!peek || peek.hall.id !== hall.id) setPeek({ hall, index, photo });
    const el = peekRef.current;
    if (el && e) el.style.transform = `translate(${e.clientX + 24}px, ${e.clientY - 60}px)`;
  };

  return (
    <>
      <ul className="list">
        {halls.map((h, i) => <HallRow key={h.id} hall={h} index={i} date={date} onPeek={onPeek} />)}
      </ul>
      {canPeek && createPortal(
        <div ref={peekRef} className={`peek${peek ? ' on' : ''}`} aria-hidden="true">
          {peek && (peek.photo ? <img src={peek.hall.imageUrl} alt="" /> : <Kolam index={peek.index} />)}
          {peek && <span className="peek-label">{peek.hall.name}</span>}
        </div>,
        document.body,
      )}
    </>
  );
}
