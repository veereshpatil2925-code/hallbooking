import { useEffect, useState } from 'react';
import { calm } from './motion';

// Opening animation, once per visit: an invitation envelope, the gold seal pops off,
// the flap opens, the card rises, and the page appears. Tap anywhere to skip.
export default function Intro() {
  const [stage, setStage] = useState(() => {
    try { if (sessionStorage.getItem('introSeen')) return 'done'; } catch { /* storage blocked */ }
    return calm() ? 'done' : 'closed';
  });

  useEffect(() => {
    if (stage === 'done') return undefined;
    try { sessionStorage.setItem('introSeen', '1'); } catch { /* storage blocked */ }
    document.body.style.overflow = 'hidden';
    const t = [
      setTimeout(() => setStage('open'), 1100),
      setTimeout(() => setStage('rise'), 1650),
      setTimeout(() => setStage('out'), 3000),
      setTimeout(() => setStage('done'), 3900),
    ];
    return () => { t.forEach(clearTimeout); document.body.style.overflow = ''; };
  }, []); // eslint-disable-line react-hooks/exhaustive-deps

  useEffect(() => { if (stage === 'done') document.body.style.overflow = ''; }, [stage]);

  if (stage === 'done') return null;
  return (
    <div className={`intro ${stage}`} onClick={() => setStage('done')} role="presentation">
      <div className="intro-glow" />
      <div className={`env ${stage === 'open' || stage === 'rise' || stage === 'out' ? 'open' : ''} ${stage === 'rise' || stage === 'out' ? 'rise' : ''}`}>
        <div className="env-back" />
        <div className="env-card">
          <span className="env-invite">You are invited</span>
          <span className="env-name">Function Hall Booking</span>
          <span className="env-rule" />
          <span className="env-tag">Weddings, receptions and every celebration</span>
        </div>
        <div className="env-front" />
        <div className="env-flap" />
        <div className="env-seal">
          <svg viewBox="-50 -50 100 100" aria-hidden="true">
            <defs><radialGradient id="sealGold" cx="35%" cy="30%"><stop offset="0" stopColor="#FFE3A0" /><stop offset=".55" stopColor="#E8A322" /><stop offset="1" stopColor="#A8650A" /></radialGradient></defs>
            <circle r="46" fill="url(#sealGold)" />
            {[0, 45, 90, 135, 180, 225, 270, 315].map((a) => (
              <ellipse key={a} rx="7" ry="20" cy="-18" fill="none" stroke="#8A4A06" strokeWidth="2.2" transform={`rotate(${a})`} />
            ))}
            <circle r="7" fill="#8A4A06" />
          </svg>
        </div>
      </div>
      <button type="button" className="intro-skip" onClick={() => setStage('done')}>Skip</button>
    </div>
  );
}
