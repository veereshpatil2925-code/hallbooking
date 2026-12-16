import { useEffect, useState } from 'react';
import { api, niceDate } from '../api';
import { useAuth } from '../auth';

// In-app notifications. Opening this page marks them as seen.
export default function Notifications() {
  const { refresh } = useAuth();
  const [list, setList] = useState(null);
  const [error, setError] = useState('');

  useEffect(() => {
    api('/my/notifications').then((data) => { setList(data); refresh(); }).catch((e) => setError(e.message));
  }, []); // eslint-disable-line react-hooks/exhaustive-deps

  if (error) return <div className="page"><p className="msg error">{error}</p></div>;
  if (!list) return <div className="page"><p className="muted">Loading…</p></div>;

  return (
    <div className="page narrow">
      <h1><span className="grad">Notifications</span></h1>
      {list.length === 0 && <div className="card empty"><p>No notifications yet.</p></div>}
      <ul className="notes">
        {list.map((n) => (
          <li key={n.id} className={`card note${n.seen ? '' : ' new'}`}>
            <p>{n.message}</p>
            <span className="muted small">{niceDate(n.createdAt)}</span>
          </li>
        ))}
      </ul>
    </div>
  );
}
