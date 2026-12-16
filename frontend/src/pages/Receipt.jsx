import { useEffect, useState } from 'react';
import { Link, useLocation, useParams } from 'react-router-dom';
import QRCode from 'qrcode';
import { api, niceDate, rupees } from '../api';
import StatusBadge from '../components/StatusBadge';

// Receipt with the QR entry pass. "Print / Save as PDF" uses the browser's print window.
export default function Receipt() {
  const { id } = useParams();
  const location = useLocation();
  const [b, setB] = useState(null);
  const [qr, setQr] = useState('');
  const [error, setError] = useState('');

  useEffect(() => {
    api(`/bookings/${id}`).then((data) => {
      setB(data);
      if (data.ticketCode) QRCode.toDataURL(data.ticketCode, { width: 220, margin: 1 }).then(setQr);
    }).catch((e) => setError(e.message));
  }, [id]);

  if (!b) return <div className="page">{error ? <p className="msg error">{error}</p> : <p className="muted">Loading…</p>}</div>;

  return (
    <div className="page narrow">
      {location.state?.paid && <p className="msg ok no-print">Done! Your payment is recorded.</p>}
      <div className="card receipt">
        <div className="receipt-head">
          <div>
            <p className="muted small">Booking receipt</p>
            <h1>{b.hall}</h1>
            <p className="muted">{b.location}</p>
          </div>
          {qr && <img className="qr" src={qr} alt={`QR entry pass, ticket ${b.ticketCode}`} />}
        </div>
        {b.ticketCode && <p className="ticket">Ticket code: <b>{b.ticketCode}</b></p>}
        <dl className="booking-facts">
          <div><dt>Booking no.</dt><dd>{b.id}</dd></div>
          <div><dt>Name</dt><dd>{b.customerName}</dd></div>
          <div><dt>Phone</dt><dd>{b.customerPhone}</dd></div>
          <div><dt>Date</dt><dd>{niceDate(b.eventDate)}</dd></div>
          <div><dt>Event</dt><dd>{b.eventType}</dd></div>
          <div><dt>Guests</dt><dd>{b.guests}</dd></div>
          {b.addOns && <div className="wide-fact"><dt>Add-ons</dt><dd>{b.addOns}</dd></div>}
          {b.couponCode && <div><dt>Coupon</dt><dd>{b.couponCode} (− {rupees(b.discount)})</dd></div>}
          <div><dt>Total</dt><dd><b>{rupees(b.total)}</b></dd></div>
          <div><dt>Booking</dt><dd><StatusBadge value={b.status} /></dd></div>
          <div><dt>Payment</dt><dd><StatusBadge value={b.paymentStatus} /></dd></div>
          {b.paymentMethod && <div><dt>Paid by</dt><dd>{b.paymentMethod}</dd></div>}
          {b.transactionId && <div className="wide-fact"><dt>Transaction ID</dt><dd>{b.transactionId}</dd></div>}
        </dl>
        <p className="muted small">Show the QR code at the entrance on the event day.</p>
      </div>
      <div className="actions no-print">
        <button type="button" className="btn" onClick={() => window.print()}>Print / Save as PDF</button>
        <Link className="btn btn-outline" to="/my-bookings">My bookings</Link>
      </div>
    </div>
  );
}
