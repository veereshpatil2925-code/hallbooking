import { useEffect, useMemo, useState } from 'react';
import { api } from '../api';
import HallCard from '../components/HallCard';
import { Reveal } from '../fx/motion';

export default function Halls() {
  const [halls, setHalls] = useState(null);
  const [error, setError] = useState('');
  const [text, setText] = useState('');
  const [maxPrice, setMaxPrice] = useState('');
  const [guests, setGuests] = useState('');
  const [sort, setSort] = useState('');

  useEffect(() => {
    api('/halls/cards').then(setHalls).catch((e) => setError(e.message));
  }, []);

  // Filtering happens instantly in the browser: no page reload
  const shown = useMemo(() => {
    if (!halls) return [];
    const q = text.trim().toLowerCase();
    let list = halls.filter((h) =>
      (!q || `${h.name} ${h.location} ${h.description || ''}`.toLowerCase().includes(q)) &&
      (!maxPrice || Number(h.pricePerDay) <= Number(maxPrice)) &&
      (!guests || h.capacity >= Number(guests)));
    if (sort === 'price') list = [...list].sort((a, b) => a.pricePerDay - b.pricePerDay);
    if (sort === 'capacity') list = [...list].sort((a, b) => b.capacity - a.capacity);
    if (sort === 'rating') list = [...list].sort((a, b) => b.rating - a.rating);
    return list;
  }, [halls, text, maxPrice, guests, sort]);

  const clear = () => { setText(''); setMaxPrice(''); setGuests(''); setSort(''); };

  return (
    <div className="page">
      <h1>Find your <span className="grad">venue</span></h1>
      <p className="lead">Weddings, receptions, birthdays and conferences.</p>

      <div className="card filters">
        <input type="search" placeholder="Search by name or location" value={text} onChange={(e) => setText(e.target.value)} aria-label="Search by name or location" />
        <input type="number" min="0" placeholder="Max price per day" value={maxPrice} onChange={(e) => setMaxPrice(e.target.value)} aria-label="Maximum price per day" />
        <input type="number" min="1" placeholder="Guests" value={guests} onChange={(e) => setGuests(e.target.value)} aria-label="Number of guests" />
        <select value={sort} onChange={(e) => setSort(e.target.value)} aria-label="Sort by">
          <option value="">Sort by</option>
          <option value="price">Lowest price</option>
          <option value="capacity">Most guests</option>
          <option value="rating">Best rated</option>
        </select>
        <button type="button" className="btn btn-outline" onClick={clear}>Clear</button>
      </div>

      {error && <p className="msg error" role="alert">{error}</p>}
      {halls && <p className="muted" aria-live="polite">Showing {shown.length} of {halls.length} halls</p>}
      {halls && shown.length === 0 && <p>No hall matches. Try a higher price or fewer guests.</p>}
      <div className="hall-grid">
        {shown.map((h, i) => <Reveal key={h.id} delay={(i % 4) * 80}><HallCard hall={h} /></Reveal>)}
      </div>
    </div>
  );
}
