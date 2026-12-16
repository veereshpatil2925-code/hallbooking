import { useState } from 'react';
import { todayIso } from '../api';

const DAYS = ['Mon', 'Tue', 'Wed', 'Thu', 'Fri', 'Sat', 'Sun'];

function iso(y, m, d) {
  return `${y}-${String(m + 1).padStart(2, '0')}-${String(d).padStart(2, '0')}`;
}

// Month calendar: green = free, pink = booked, grey = closed, gold ring = festival price.
// Tapping a free date calls onPick(date).
export default function Calendar({ booked = [], closed = [], festival = {}, selected, onPick }) {
  const today = todayIso();
  const start = new Date();
  const [view, setView] = useState({ y: start.getFullYear(), m: start.getMonth() });

  const first = new Date(view.y, view.m, 1);
  const offset = (first.getDay() + 6) % 7; // Monday first
  const daysInMonth = new Date(view.y, view.m + 1, 0).getDate();
  const title = first.toLocaleDateString('en-IN', { month: 'long', year: 'numeric' });
  const isCurrentMonth = view.y === start.getFullYear() && view.m === start.getMonth();

  const move = (step) => setView(({ y, m }) => {
    const d = new Date(y, m + step, 1);
    return { y: d.getFullYear(), m: d.getMonth() };
  });

  const cells = [];
  for (let i = 0; i < offset; i++) cells.push(<span key={'e' + i} className="cal-cell empty" />);
  for (let d = 1; d <= daysInMonth; d++) {
    const date = iso(view.y, view.m, d);
    let state = 'free';
    if (date < today) state = 'past';
    else if (closed.includes(date)) state = 'closed';
    else if (booked.includes(date)) state = 'booked';
    const fest = festival[date] !== undefined && state === 'free';
    const label = `${date}: ${state === 'free' ? 'free' : state}${fest ? `, festival price +${festival[date]}%` : ''}`;
    cells.push(
      <button
        key={date}
        type="button"
        className={`cal-cell ${state}${fest ? ' fest' : ''}${selected === date ? ' picked' : ''}`}
        disabled={state !== 'free'}
        aria-label={label}
        aria-pressed={selected === date}
        onClick={() => onPick && onPick(date)}
      >
        {d}
      </button>
    );
  }

  return (
    <div className="cal">
      <div className="cal-head">
        <button type="button" className="cal-nav" onClick={() => move(-1)} disabled={isCurrentMonth} aria-label="Previous month">‹</button>
        <strong>{title}</strong>
        <button type="button" className="cal-nav" onClick={() => move(1)} aria-label="Next month">›</button>
      </div>
      <div className="cal-grid">
        {DAYS.map((d) => <span key={d} className="cal-day">{d}</span>)}
        {cells}
      </div>
      <div className="cal-key">
        <span><i className="dot free" />Free</span>
        <span><i className="dot booked" />Booked</span>
        <span><i className="dot closed" />Closed</span>
        <span><i className="dot fest" />Festival price</span>
      </div>
    </div>
  );
}
