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
    if (!date) { setError('Choose your event date first.'); return; }
    setError('');
    setChecking(true);
    try {
      setFree(await api(`/halls/free?date=${date}&guests=${guests}`));
      setTimeout(() => document.getElementById('results')?.scrollIntoView({ behavior: 'smooth' }), 50);
    } catch (err) {
      setError(err.message);
    } finally {
      setChecking(false);
    }
  };

  const cheapest = halls.length ? Math.min(...halls.map((h) => Number(h.pricePerDay))) : 0;
  const biggest = halls.length ? Math.max(...halls.map((h) => h.capacity)) : 0;
  const cover = halls.find((h) => h.imageUrl)?.imageUrl;

  return (
    <>
      <section className="hero" style={cover ? { '--cover': `url("${cover}")` } : undefined}>
        <div className="hero-in">
          <h1>Book the right hall for your celebration</h1>
          <p className="lead">See which halls in Bidar are free on your date, know the full price before you book, and get a QR entry pass for the day.</p>
        </div>
      </section>

      <form className="searchbar" onSubmit={check} aria-label="Check which halls are free">
        <label>
          <span>Event date</span>
          <input type="date" min={todayIso()} value={date} onChange={(e) => { setDate(e.target.value); setFree(null); }} required />
        </label>
        <label>
          <span>Guests</span>
          <input type="number" min="1" max="5000" value={guests} onChange={(e) => { setGuests(Number(e.target.value)); setFree(null); }} required />
        </label>
        <button className="btn" disabled={checking}>{checking ? 'Checking…' : 'Show free halls'}</button>
        {error && <p className="msg error searchbar-msg" role="alert">{error}</p>}
      </form>

      {halls.length > 0 && (
        <dl className="stats">
          <div><dt>Halls</dt><dd>{halls.length}</dd></div>
          <div><dt>Guests, largest hall</dt><dd>{biggest.toLocaleString('en-IN')}</dd></div>
          <div><dt>Prices from</dt><dd>{rupees(cheapest)}<small> per day</small></dd></div>
          <div><dt>Entry</dt><dd>QR pass</dd></div>
        </dl>
      )}

      {free && (
        <section id="results" className="page" aria-live="polite">
          <div className="section-head">
            <h2>Free on {niceDate(date)} for {guests} guests</h2>
          </div>
          {free.length === 0
            ? <div className="card empty"><p>No hall is free for that day and guest count.</p><p className="muted">Try another date, or open a hall and join its waitlist.</p><Link className="btn btn-outline" to="/halls">See all halls</Link></div>
            : <div className="hall-grid">{free.map((h) => <HallCard key={h.id} hall={{ rating: 0, reviews: 0, ...h, ...halls.find((x) => x.id === h.id) }} date={date} />)}</div>}
        </section>
      )}

      <section className="page">
        <div className="section-head">
          <h2>Our halls</h2>
          <Link to="/halls" className="text-link">Search and compare all halls</Link>
        </div>
        <div className="hall-grid">
          {halls.map((h) => <HallCard key={h.id} hall={h} />)}
        </div>
      </section>

      <section className="band">
        <div className="page">
          <h2>How booking works</h2>
          <ol className="steps">
            <li><b>Check your date</b><span>See which halls are free and what each one costs.</span></li>
            <li><b>Send a request</b><span>Add decoration, catering, DJ or photography, and a coupon if you have one.</span></li>
            <li><b>Pay</b><span>Pay online by UPI or card, or choose to pay at the venue.</span></li>
            <li><b>Celebrate</b><span>Show the QR code from your receipt at the entrance.</span></li>
          </ol>
        </div>
      </section>

      <section className="page policies">
        <div>
          <h2>Clear rules, no surprises</h2>
          <p className="muted">Every price and rule is shown before you pay, and the same rules apply to every booking.</p>
        </div>
        <dl>
          <div><dt>Full price upfront</dt><dd>The bill lists the hall, event type, weekend or festival extra, each add-on and your discount.</dd></div>
          <div><dt>Fair refunds</dt><dd>100% back if you cancel 30 or more days before, 50% at 7 to 29 days.</dd></div>
          <div><dt>One free date change</dt><dd>Move your booking once, up to 7 days before the event.</dd></div>
          <div><dt>No double bookings</dt><dd>A hall can only be booked once per day, even if two people book at the same moment.</dd></div>
        </dl>
      </section>
    </>
  );
}
