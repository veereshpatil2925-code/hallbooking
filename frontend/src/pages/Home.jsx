import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { api, niceDate, rupees, todayIso } from '../api';
import { useAuth } from '../auth';
import HallCard from '../components/HallCard';
import Toran from '../fx/Toran';
import Petals from '../fx/Petals';
import RotatingWord from '../fx/RotatingWord';
import { CountUp, Reveal, useTilt } from '../fx/motion';

const EVENTS = ['Weddings', 'Receptions', 'Engagements', 'Naming ceremonies', 'Birthdays', 'Anniversaries', 'Conferences', 'Get-togethers'];

export default function Home() {
  const { user } = useAuth();
  const [halls, setHalls] = useState([]);
  const [date, setDate] = useState('');
  const [guests, setGuests] = useState(100);
  const [free, setFree] = useState(null);
  const [checking, setChecking] = useState(false);
  const [error, setError] = useState('');
  const tilt = useTilt(5);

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
      setTimeout(() => document.getElementById('results')?.scrollIntoView({ behavior: 'smooth' }), 60);
    } catch (err) {
      setError(err.message);
    } finally {
      setChecking(false);
    }
  };

  const step = (n) => { setGuests((g) => Math.max(1, Number(g || 0) + n)); setFree(null); };
  const quick = (days) => {
    const d = new Date(); d.setDate(d.getDate() + days);
    const iso = new Date(d.getTime() - d.getTimezoneOffset() * 60000).toISOString().slice(0, 10);
    setDate(iso); setFree(null);
  };

  const cheapest = halls.length ? Math.min(...halls.map((h) => Number(h.pricePerDay))) : 0;
  const biggest = halls.length ? Math.max(...halls.map((h) => h.capacity)) : 0;

  return (
    <div className="home">
      <div className="glow" aria-hidden="true"><i /><i /><i /></div>
      <Toran />
      <Petals />

      <section className="hero">
        <div className="hero-text">
          <h1>
            <span className="line"><span>Find a hall</span></span>
            <span className="line"><span>for your</span></span>
            <span className="line"><span><RotatingWord words={['wedding', 'reception', 'engagement', 'birthday', 'celebration']} /></span></span>
          </h1>
          <p className="lead fade-up d1">Pick your date and number of guests. See which halls are free, what it costs, and send a booking request in a minute.</p>
          {halls.length > 0 && (
            <ul className="facts fade-up d2">
              <li><b><CountUp value={halls.length} /> halls</b><span>for {biggest.toLocaleString('en-IN')} guests at most</span></li>
              <li><b>From ₹<CountUp value={cheapest} /></b><span>per day</span></li>
              <li><b>QR entry pass</b><span>after approval</span></li>
            </ul>
          )}
          {user && user.role !== 'ADMIN' && <Link className="btn btn-line fade-up d3" to="/my-bookings">My bookings</Link>}
        </div>

        <div className="checker-wrap fade-up d2">
          <svg className="mandala" viewBox="-100 -100 200 200" aria-hidden="true">
            {Array.from({ length: 16 }, (_, i) => (
              <g key={i} transform={`rotate(${i * 22.5})`}>
                <ellipse rx="9" ry="34" cy="-52" fill="none" stroke="#C2185B" strokeOpacity=".35" />
                <circle cy="-92" r="3" fill="#F29F05" fillOpacity=".7" />
              </g>
            ))}
            <circle r="22" fill="none" stroke="#F29F05" strokeOpacity=".5" />
          </svg>
          <form ref={tilt} className="checker" onSubmit={check}>
            <span className="glare" aria-hidden="true" />
            <svg className="ck-flower" viewBox="-50 -50 100 100" aria-hidden="true">
              {Array.from({ length: 12 }, (_, i) => <ellipse key={i} rx="9" ry="22" cy="-22" fill={i % 2 ? '#F29F05' : '#E06A00'} transform={`rotate(${i * 30})`} />)}
              <circle r="11" fill="#C2185B" />
            </svg>
            <h2>Check your date</h2>
            <p className="muted">See which halls fit before you book.</p>
            <div className="row2">
              <label>
                Event date
                <input type="date" min={todayIso()} value={date} onChange={(e) => { setDate(e.target.value); setFree(null); }} required />
                <span className="chips">
                  <button type="button" onClick={() => quick(7)}>In a week</button>
                  <button type="button" onClick={() => quick(30)}>In a month</button>
                </span>
              </label>
              <label>
                Guests
                <span className="stepper">
                  <button type="button" onClick={() => step(-50)} aria-label="50 fewer guests">−</button>
                  <input type="number" min="1" value={guests} onChange={(e) => { setGuests(e.target.value); setFree(null); }} required />
                  <button type="button" onClick={() => step(50)} aria-label="50 more guests">+</button>
                </span>
                {halls.length > 0 && <span className="live">{halls.filter((h) => h.capacity >= Number(guests)).length} of {halls.length} halls fit {guests} guests</span>}
              </label>
            </div>
            <button className="btn btn-main wide" disabled={checking}>{checking ? 'Checking…' : 'Show halls for this date'}</button>
            {error && <p className="msg error" role="alert">{error}</p>}
            <small className="muted">No payment needed to send a request.</small>
          </form>
        </div>
      </section>

      <div className="marquee" aria-hidden="true">
        <div className="marquee-track">
          {[...EVENTS, ...EVENTS].map((w, i) => <span key={i}>{w}</span>)}
        </div>
      </div>

      {free && (
        <section id="results" className="page" aria-live="polite">
          <div className="section-head"><h2>Free on {niceDate(date)} for {guests} guests</h2></div>
          {free.length === 0
            ? <div className="card empty"><p>No hall is free for that day and guest count.</p><p className="muted">Try another date, or open a hall and join its waitlist.</p><Link className="btn btn-outline" to="/halls">See all halls</Link></div>
            : <div className="hall-grid">{free.map((h, i) => <Reveal key={h.id} delay={i * 90}><HallCard hall={{ rating: 0, reviews: 0, ...h, ...halls.find((x) => x.id === h.id) }} date={date} /></Reveal>)}</div>}
        </section>
      )}

      <section className="page">
        <Reveal className="section-head">
          <h2>Our <span className="grad">halls</span></h2>
          <Link to="/halls" className="text-link">Search and compare all halls</Link>
        </Reveal>
        <div className="hall-grid">
          {halls.map((h, i) => <Reveal key={h.id} delay={(i % 4) * 90}><HallCard hall={h} /></Reveal>)}
        </div>
      </section>

      <section className="page">
        <Reveal as="h2">How booking <span className="grad">works</span></Reveal>
        <ol className="steps">
          {[
            ['Check your date', 'See which halls are free and what each one costs.'],
            ['Send a request', 'Add decoration, catering, DJ or photography, and a coupon if you have one.'],
            ['Pay', 'Pay online by UPI or card, or choose to pay at the venue.'],
            ['Celebrate', 'Show the QR code from your receipt at the entrance.'],
          ].map(([t, d], i) => (
            <Reveal as="li" key={t} delay={i * 120}><b>{t}</b><span>{d}</span></Reveal>
          ))}
        </ol>
      </section>

      <section className="finale">
        <Reveal className="finale-in">
          <svg className="diya" viewBox="0 0 120 120" aria-hidden="true">
            <path className="flame" d="M60 18 C70 34 70 46 60 54 C50 46 50 34 60 18z" fill="#FFB300" />
            <path d="M60 30 C64 38 64 44 60 49 C56 44 56 38 60 30z" fill="#FFF3C4" />
            <path d="M18 66 Q60 108 102 66 Q60 78 18 66z" fill="#E06A00" />
            <path d="M24 66 Q60 74 96 66" stroke="#FFD36B" strokeWidth="3" fill="none" />
          </svg>
          <h2>Your celebration deserves the right hall</h2>
          <p>Every price and rule is shown before you pay: refunds of 100% up to 30 days before, one free date change, and no double bookings.</p>
          <Link className="btn btn-gold" to="/halls">Find your hall</Link>
        </Reveal>
      </section>
    </div>
  );
}
