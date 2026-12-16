import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { api, niceDate, rupees, todayIso } from '../api';
import HallCard from '../components/HallCard';

export default function Home() {
  const [halls, setHalls] = useState([]);
  const [date, setDate] = useState('');
  const [guests, setGuests] = useState(100);
  const [free, setFree] = useState(null);
  const [checking, setChecking] = useState(false);
  const [error, setError] = useState('');

  useEffect(() => {
    api('/halls/cards').then(setHalls).catch((e) => setError(e.message));
  }, []);

  const check = async (e) => {
    e.preventDefault();
    if (!date) { setError('Pick an event date first.'); return; }
    setError('');
    setChecking(true);
    try {
      setFree(await api(`/halls/free?date=${date}&guests=${guests}`));
    } catch (err) {
      setError(err.message);
    } finally {
      setChecking(false);
    }
  };

  const cheapest = halls.length ? Math.min(...halls.map((h) => Number(h.pricePerDay))) : 0;
  const biggest = halls.length ? Math.max(...halls.map((h) => h.capacity)) : 0;

  return (
    <>
      <section className="hero">
        <div className="hero-text">
          <h1>Find a hall for your <span className="accent">celebration</span></h1>
          <p className="lead">Pick your date and number of guests. See which halls are free, what it costs, and send a booking request in a minute.</p>
          {halls.length > 0 && (
            <div className="hero-facts">
              <div><b>{halls.length} halls</b><span>up to {biggest} guests</span></div>
              <div><b>From {rupees(cheapest)}</b><span>per day</span></div>
              <div><b>QR entry pass</b><span>after payment</span></div>
            </div>
          )}
        </div>

        <form className="card check" onSubmit={check}>
          <h2>Check your date</h2>
          <label>
            Event date
            <input type="date" min={todayIso()} value={date} onChange={(e) => { setDate(e.target.value); setFree(null); }} required />
          </label>
          <label>
            Guests
            <input type="number" min="1" max="5000" value={guests} onChange={(e) => { setGuests(Number(e.target.value)); setFree(null); }} required />
          </label>
          <button className="btn" disabled={checking}>{checking ? 'Checking…' : 'Show free halls'}</button>
          {error && <p className="msg error" role="alert">{error}</p>}
        </form>
      </section>

      {free && (
        <section className="page" aria-live="polite">
          <h2>Free on {niceDate(date)} for {guests} guests</h2>
          {free.length === 0
            ? <p className="muted">No hall is free for that day and guest count. Try another date, or <Link to="/halls">see all halls</Link> and join a waitlist.</p>
            : <div className="hall-grid">{free.map((h) => <HallCard key={h.id} hall={{ ...h, rating: 0, reviews: 0, ...halls.find((x) => x.id === h.id) }} date={date} />)}</div>}
        </section>
      )}

      <section className="page">
        <div className="section-head">
          <h2>Our halls</h2>
          <Link to="/halls">Search and compare →</Link>
        </div>
        <div className="hall-grid">
          {halls.map((h) => <HallCard key={h.id} hall={h} />)}
        </div>
      </section>

      <section className="page steps">
        <h2>How booking works</h2>
        <ol>
          <li><b>Check a date</b><span>See which halls are free and their price.</span></li>
          <li><b>Send a request</b><span>Choose extras like decoration and catering, and add a coupon.</span></li>
          <li><b>Pay</b><span>Pay online or at the venue. You get a receipt with a QR code.</span></li>
          <li><b>Celebrate</b><span>Show the QR code at the hall on your event day.</span></li>
        </ol>
      </section>
    </>
  );
}
