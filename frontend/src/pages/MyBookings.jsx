import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { api, niceDate, rupees, todayIso } from '../api';
import StatusBadge from '../components/StatusBadge';

// The customer's bookings, with pay, receipt, change-date and cancel actions.
export default function MyBookings() {
  const [data, setData] = useState(null);
  const [error, setError] = useState('');
  const [message, setMessage] = useState('');
  const [moving, setMoving] = useState(null);
  const [newDate, setNewDate] = useState('');

  const load = () => api('/my/booking-list').then(setData).catch((e) => setError(e.message));
  useEffect(() => { load(); }, []);

  const cancel = async (b) => {
    const refundText = b.refundIfCancelled != null ? ` Refund: ${rupees(b.refundIfCancelled)} (${b.refundPercent}%).` : '';
    if (!window.confirm(`Cancel your booking at ${b.hall} on ${niceDate(b.eventDate)}?${refundText}`)) return;
    try {
      const res = await api(`/bookings/${b.id}/cancel`, { method: 'POST' });
      setMessage(`Booking cancelled. ${res.reason || ''}`);
      load();
    } catch (e) { setMessage(e.message); }
  };

  const move = async (e) => {
    e.preventDefault();
    try {
      await api(`/bookings/${moving}/reschedule`, { method: 'POST', body: { newDate } });
      setMessage('Date changed. The owner will approve the new date.');
      setMoving(null);
      setNewDate('');
      load();
    } catch (err) { setMessage(err.message); }
  };

  if (error) return <div className="page"><p className="msg error">{error}</p></div>;
  if (!data) return <div className="page"><p className="muted">Loading…</p></div>;

  const { bookings } = data;
  return (
    <div className="page">
      <h1>My <span className="grad">bookings</span></h1>
      {message && <p className="msg info" aria-live="polite">{message}</p>}
      {bookings.length === 0 && (
        <div className="card empty">
          <p>You have no bookings yet.</p>
          <Link className="btn" to="/halls">Find a hall</Link>
        </div>
      )}
      <div className="booking-list">
        {bookings.map((b) => {
          const active = b.status === 'PENDING' || b.status === 'APPROVED';
          return (
            <article key={b.id} className="card booking">
              <div className="booking-top">
                <div>
                  <h2><Link to={`/halls/${b.hallId}`}>{b.hall}</Link></h2>
                  <p className="muted small">{b.location}</p>
                </div>
                <div className="badges"><StatusBadge value={b.status} /><StatusBadge value={b.paymentStatus} /></div>
              </div>
              <dl className="booking-facts">
                <div><dt>Date</dt><dd>{niceDate(b.eventDate)}{b.originalDate && <span className="muted small"> (moved from {niceDate(b.originalDate)})</span>}</dd></div>
                <div><dt>Event</dt><dd>{b.eventType}</dd></div>
                <div><dt>Guests</dt><dd>{b.guests}</dd></div>
                <div><dt>Total</dt><dd>{rupees(b.total)}</dd></div>
                {b.addOns && <div className="wide-fact"><dt>Add-ons</dt><dd>{b.addOns}</dd></div>}
                {Number(b.refundAmount) > 0 && <div><dt>Refunded</dt><dd>{rupees(b.refundAmount)}</dd></div>}
              </dl>
              <div className="actions">
                {active && b.paymentStatus === 'UNPAID' && <Link className="btn small" to={`/pay/${b.id}`}>Pay now</Link>}
                {active && <Link className="btn btn-outline small" to={`/receipt/${b.id}`}>Receipt</Link>}
                {active && !b.moveBlock && (
                  <button type="button" className="btn btn-outline small" onClick={() => { setMoving(b.id); setNewDate(''); }}>Change date</button>
                )}
                {b.canCancel && <button type="button" className="btn btn-danger small" onClick={() => cancel(b)}>Cancel</button>}
              </div>
              {active && b.moveBlock && <p className="muted small">Change date: {b.moveBlock}</p>}
              {b.canCancel && b.refundReason && <p className="muted small">If you cancel now: {b.refundReason}</p>}
              {moving === b.id && (
                <form className="move-form" onSubmit={move}>
                  <label>
                    New date
                    <input type="date" min={todayIso()} value={newDate} onChange={(e) => setNewDate(e.target.value)} required />
                  </label>
                  <button className="btn small">Move booking</button>
                  <button type="button" className="link-btn" onClick={() => setMoving(null)}>Close</button>
                </form>
              )}
            </article>
          );
        })}
      </div>
      <p className="muted small">
        Refund policy: 100% if you cancel {data.fullRefundDays}+ days before the event, 50% at {data.halfRefundDays}–{data.fullRefundDays - 1} days,
        nothing in the last {data.halfRefundDays} days. You can change the date once, at least {data.rescheduleDays} days before.
      </p>
    </div>
  );
}
