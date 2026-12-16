import { useEffect, useState } from 'react';
import { Link, useLocation, useNavigate, useParams } from 'react-router-dom';
import { api, niceDate, rupees } from '../api';

const METHODS = [
  { id: 'UPI', title: 'UPI', text: 'Google Pay, PhonePe, Paytm' },
  { id: 'CARD', title: 'Card', text: 'Debit or credit card' },
  { id: 'CASH', title: 'Pay at the venue', text: 'Pay in cash when you arrive' },
];

// Payment page. Payment is simulated: no real money is taken.
export default function Pay() {
  const { id } = useParams();
  const location = useLocation();
  const navigate = useNavigate();
  const [b, setB] = useState(null);
  const [method, setMethod] = useState('UPI');
  const [error, setError] = useState('');
  const [busy, setBusy] = useState(false);

  useEffect(() => { api(`/bookings/${id}`).then(setB).catch((e) => setError(e.message)); }, [id]);

  const pay = async () => {
    setError('');
    setBusy(true);
    try {
      await api(`/bookings/${id}/pay`, { method: 'POST', body: { method } });
      navigate(`/receipt/${id}`, { state: { paid: true } });
    } catch (e) {
      setError(e.message);
    } finally {
      setBusy(false);
    }
  };

  if (!b) return <div className="page">{error ? <p className="msg error">{error}</p> : <p className="muted">Loading…</p>}</div>;

  const done = b.paymentStatus !== 'UNPAID';
  return (
    <div className="page narrow">
      {location.state?.justBooked && (
        <p className="msg ok">Booking request sent! The owner will approve it soon. You can pay now or later.</p>
      )}
      <div className="card">
        <h1>Payment</h1>
        <p><b>{b.hall}</b> · {niceDate(b.eventDate)} · {b.eventType}</p>
        <p className="big-amount">{rupees(b.total)}</p>
        {done ? (
          <>
            <p className="msg info">This booking is already handled ({b.paymentStatus.replaceAll('_', ' ').toLowerCase()}).</p>
            <Link className="btn" to={`/receipt/${id}`}>See receipt</Link>
          </>
        ) : (
          <>
            <div className="pay-methods" role="radiogroup" aria-label="Payment method">
              {METHODS.map((m) => (
                <label key={m.id} className={`pay-method${method === m.id ? ' on' : ''}`}>
                  <input type="radio" name="method" value={m.id} checked={method === m.id} onChange={() => setMethod(m.id)} />
                  <b>{m.title}</b>
                  <span className="muted small">{m.text}</span>
                </label>
              ))}
            </div>
            {error && <p className="msg error" role="alert">{error}</p>}
            <button type="button" className="btn wide" onClick={pay} disabled={busy}>
              {busy ? 'Please wait…' : method === 'CASH' ? 'Confirm pay at venue' : `Pay ${rupees(b.total)}`}
            </button>
            <p className="muted small">Demo payment: no real money is taken.</p>
            <p className="small"><Link to="/my-bookings">Pay later</Link></p>
          </>
        )}
      </div>
    </div>
  );
}
