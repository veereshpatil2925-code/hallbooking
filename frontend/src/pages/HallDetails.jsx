import { useEffect, useState } from 'react';
import { Link, useNavigate, useParams, useSearchParams } from 'react-router-dom';
import { api, niceDate, rupees, todayIso } from '../api';
import { useAuth } from '../auth';
import Calendar from '../components/Calendar';
import Stars from '../components/Stars';
import HallCard from '../components/HallCard';

export default function HallDetails() {
  const { id } = useParams();
  const [params, setParams] = useSearchParams();
  const { user } = useAuth();
  const navigate = useNavigate();

  const [data, setData] = useState(null);
  const [error, setError] = useState('');
  const [photo, setPhoto] = useState(0);
  const [date, setDate] = useState(params.get('date') || '');
  const [check, setCheck] = useState(null);
  const [others, setOthers] = useState([]);
  const [note, setNote] = useState('');

  const [rating, setRating] = useState(5);
  const [comment, setComment] = useState('');
  const [reviewMsg, setReviewMsg] = useState('');

  const load = () => api(`/halls/${id}/details`).then(setData).catch((e) => setError(e.message));
  useEffect(() => { load(); }, [id]); // eslint-disable-line react-hooks/exhaustive-deps

  // Check the chosen date as soon as it changes
  useEffect(() => {
    setNote('');
    if (!date) { setCheck(null); return; }
    setParams(date ? { date } : {}, { replace: true });
    api(`/halls/${id}/availability?date=${date}`).then((res) => {
      setCheck(res);
      if (!res.available) api(`/halls/free?date=${date}`).then((list) => setOthers(list.filter((h) => String(h.id) !== String(id))));
      else setOthers([]);
    }).catch((e) => setCheck({ available: false, reason: e.message }));
  }, [date, id]); // eslint-disable-line react-hooks/exhaustive-deps

  const book = () => {
    const target = `/book/${id}?date=${date}`;
    if (!user) navigate('/login', { state: { from: target } });
    else navigate(target);
  };

  const joinWaitlist = async () => {
    if (!user) { navigate('/login', { state: { from: `/halls/${id}?date=${date}` } }); return; }
    try {
      const res = await api(`/halls/${id}/waitlist`, { method: 'POST', body: { date } });
      setNote(res.message);
    } catch (e) { setNote(e.message); }
  };

  const sendReview = async (e) => {
    e.preventDefault();
    try {
      const res = await api(`/halls/${id}/reviews`, { method: 'POST', body: { rating, comment } });
      setReviewMsg(res.message);
      setComment('');
      load();
    } catch (err) { setReviewMsg(err.message); }
  };

  if (error) return <div className="page"><p className="msg error">{error}</p><Link to="/halls">Back to halls</Link></div>;
  if (!data) return <div className="page"><p className="muted">Loading…</p></div>;

  const { hall, photos, panoramas, reviews } = data;
  const pictures = photos.length ? photos : (hall.imageUrl ? [hall.imageUrl] : []);

  return (
    <div className="page">
      <p><Link to="/halls">← All halls</Link></p>
      <div className="details">
        <div>
          <div className="gallery">
            {pictures.length
              ? <img src={pictures[photo]} alt={`${hall.name}, photo ${photo + 1}`} />
              : <div className="hall-img-empty big" aria-hidden="true">🏛️</div>}
          </div>
          {pictures.length > 1 && (
            <div className="thumbs">
              {pictures.map((p, i) => (
                <button key={p} type="button" className={i === photo ? 'on' : ''} onClick={() => setPhoto(i)} aria-label={`Show photo ${i + 1}`}>
                  <img src={p} alt="" />
                </button>
              ))}
            </div>
          )}
          {panoramas.length > 0 && (
            <p className="muted small">This hall also has a 360° view. <a href={`/halls/${id}`}>Open it on the classic page</a>.</p>
          )}
        </div>

        <div>
          <h1>{hall.name}</h1>
          <p className="muted">{hall.location}</p>
          <Stars rating={hall.rating} count={hall.reviews} />
          <div className="facts">
            <div><b>{hall.capacity}</b><span>guests</span></div>
            <div><b>{rupees(hall.pricePerDay)}</b><span>per day</span></div>
          </div>
          {hall.description && <p>{hall.description}</p>}
          <a className="btn btn-outline small" target="_blank" rel="noreferrer"
             href={`https://www.google.com/maps/search/?api=1&query=${encodeURIComponent(`${hall.name} ${hall.location}`)}`}>Open in Google Maps</a>
        </div>
      </div>

      <div className="two-col">
        <div className="card">
          <h2>Pick a date</h2>
          <Calendar booked={data.bookedDates} closed={data.closedDates} festival={data.festivalDates} selected={date} onPick={setDate} />
        </div>

        <div className="card">
          <h2>Check availability</h2>
          <input type="date" min={todayIso()} value={date} onChange={(e) => setDate(e.target.value)} aria-label="Event date" />
          {check && (
            <div aria-live="polite">
              {check.available ? (
                <>
                  <p className="msg ok">{niceDate(date)} is free{check.extraPercent > 0 ? ` (weekend or festival price: +${check.extraPercent}%)` : ''}.</p>
                  <button type="button" className="btn" onClick={book}>Book this date</button>
                </>
              ) : (
                <>
                  <p className="msg error">{niceDate(date)}: {check.reason}</p>
                  {check.reason === 'Already booked' && (
                    <button type="button" className="btn btn-outline" onClick={joinWaitlist}>Join the waitlist</button>
                  )}
                </>
              )}
              {note && <p className="msg info">{note}</p>}
            </div>
          )}
          {!date && <p className="muted">Tap a green date on the calendar, or pick one here.</p>}
        </div>
      </div>

      {others.length > 0 && (
        <section>
          <h2>Other halls free on {niceDate(date)}</h2>
          <div className="hall-grid">
            {others.map((h) => <HallCard key={h.id} hall={{ rating: 0, reviews: 0, ...h }} date={date} />)}
          </div>
        </section>
      )}

      <section className="card">
        <h2>Reviews</h2>
        {reviews.length === 0 && <p className="muted">No reviews yet. Be the first!</p>}
        <ul className="reviews">
          {reviews.map((r, i) => (
            <li key={i}>
              <div><b>{r.userName}</b> <span className="star-icons" aria-label={`${r.rating} stars`}>{'★'.repeat(r.rating)}{'☆'.repeat(5 - r.rating)}</span></div>
              <p>{r.comment}</p>
              <span className="muted small">{niceDate(r.createdAt)}</span>
            </li>
          ))}
        </ul>
        {user ? (
          <form className="review-form" onSubmit={sendReview}>
            <label>
              Your rating
              <select value={rating} onChange={(e) => setRating(Number(e.target.value))}>
                {[5, 4, 3, 2, 1].map((n) => <option key={n} value={n}>{'★'.repeat(n)} ({n})</option>)}
              </select>
            </label>
            <label>
              Your review
              <textarea rows="3" maxLength="500" value={comment} onChange={(e) => setComment(e.target.value)} required />
            </label>
            <button className="btn">Post review</button>
            {reviewMsg && <p className="msg info">{reviewMsg}</p>}
          </form>
        ) : (
          <p className="muted"><Link to="/login" state={{ from: `/halls/${id}` }}>Log in</Link> to write a review.</p>
        )}
      </section>
    </div>
  );
}
