import { useEffect, useState } from 'react';
import { Link, useNavigate, useParams, useSearchParams } from 'react-router-dom';
import { api, niceDate, rupees, todayIso } from '../api';

const EVENT_TYPES = ['Wedding', 'Reception', 'Engagement', 'Birthday', 'Naming ceremony', 'Corporate', 'Other'];

// Book a hall: date, event, guests, add-ons and coupon, with a live bill from the server.
export default function Book() {
  const { id } = useParams();
  const [params] = useSearchParams();
  const navigate = useNavigate();

  const [hall, setHall] = useState(null);
  const [addOns, setAddOns] = useState([]);
  const [date, setDate] = useState(params.get('date') || '');
  const [eventType, setEventType] = useState('Wedding');
  const [guests, setGuests] = useState(100);
  const [chosen, setChosen] = useState([]);
  const [coupon, setCoupon] = useState('');
  const [quote, setQuote] = useState(null);
  const [quoteError, setQuoteError] = useState('');
  const [error, setError] = useState('');
  const [busy, setBusy] = useState(false);

  useEffect(() => {
    api(`/halls/${id}/details`).then((d) => setHall(d.hall)).catch((e) => setError(e.message));
    api('/add-ons').then((d) => setAddOns(d.addOns)).catch(() => {});
  }, [id]);

  // Ask the server for the bill whenever a choice changes
  useEffect(() => {
    if (!date || !guests) { setQuote(null); return; }
    const q = new URLSearchParams({ hallId: id, date, eventType, guests: String(guests) });
    if (chosen.length) q.set('addOns', chosen.join(','));
    if (coupon.trim()) q.set('coupon', coupon.trim());
    const timer = setTimeout(() => {
      api('/quote?' + q.toString())
        .then((res) => { setQuote(res); setQuoteError(''); })
        .catch((e) => { setQuote(null); setQuoteError(e.message); });
    }, 250);
    return () => clearTimeout(timer);
  }, [id, date, eventType, guests, chosen, coupon]);

  const toggle = (name) => setChosen((list) => (list.includes(name) ? list.filter((n) => n !== name) : [...list, name]));

  const submit = async (e) => {
    e.preventDefault();
    setError('');
    setBusy(true);
    try {
      const booking = await api('/bookings', {
        method: 'POST',
        body: { hallId: Number(id), eventDate: date, eventType, guests: Number(guests), addOns: chosen, couponCode: coupon },
      });
      navigate(`/pay/${booking.id}`, { state: { justBooked: true } });
    } catch (err) {
      setError(err.message);
    } finally {
      setBusy(false);
    }
  };

  if (!hall) {
    return <div className="page">{error ? <p className="msg error">{error}</p> : <p className="muted">Loading…</p>}</div>;
  }

  return (
    <div className="page">
      <p className="crumb"><Link to="/halls">Halls</Link> / <Link to={`/halls/${id}${date ? `?date=${date}` : ''}`}>{hall.name}</Link> / Book</p>
      <h1>Book {hall.name}</h1>
      <p className="muted">{hall.location}. Up to {hall.capacity} guests, {rupees(hall.pricePerDay)} per day.</p>

      <form className="two-col" onSubmit={submit}>
        <div className="card form">
          <label>
            Event date
            <input type="date" min={todayIso()} value={date} onChange={(e) => setDate(e.target.value)} required />
          </label>
          <label>
            Event type
            <select value={eventType} onChange={(e) => setEventType(e.target.value)}>
              {EVENT_TYPES.map((t) => <option key={t}>{t}</option>)}
            </select>
          </label>
          <label>
            Number of guests
            <input type="number" min="1" max={hall.capacity} value={guests} onChange={(e) => setGuests(e.target.value)} required />
          </label>
          <fieldset className="addons">
            <legend>Add-ons</legend>
            {addOns.map((a) => (
              <label key={a.name} className="addon-row">
                <input type="checkbox" checked={chosen.includes(a.name)} onChange={() => toggle(a.name)} />
                <span>{a.name}</span>
                <span className="muted small">{rupees(a.price)}{a.perGuest ? ' per guest' : ''}</span>
              </label>
            ))}
          </fieldset>
          <label>
            Coupon code (optional)
            <input value={coupon} onChange={(e) => setCoupon(e.target.value.toUpperCase())} placeholder="e.g. FESTIVE10" />
          </label>
        </div>

        <div className="card bill" aria-live="polite">
          <h2>Your bill</h2>
          {!date && <p className="muted">Choose a date to see the price.</p>}
          {quoteError && <p className="msg error">{quoteError}</p>}
          {quote && (
            <>
              <p className="muted small">{niceDate(date)}, {eventType}, {guests} guests</p>
              <table className="bill-table">
                <tbody>
                  {quote.lines.map((l) => (
                    <tr key={l.item}><td>{l.item}</td><td>{rupees(l.amount)}</td></tr>
                  ))}
                  {Number(quote.discount) > 0 && <tr className="discount"><td>Coupon discount</td><td>− {rupees(quote.discount)}</td></tr>}
                  <tr className="total"><td>Total</td><td>{rupees(quote.total)}</td></tr>
                </tbody>
              </table>
              {quote.couponMessage && (
                <p className={`msg ${Number(quote.discount) > 0 ? 'ok' : 'error'}`}>{quote.couponMessage}</p>
              )}
            </>
          )}
          {error && <p className="msg error" role="alert">{error}</p>}
          <button className="btn wide" disabled={busy || !quote}>{busy ? 'Sending request…' : 'Request booking'}</button>
          <p className="muted small">The owner approves every request. You can pay now or at the venue.</p>
        </div>
      </form>
    </div>
  );
}
