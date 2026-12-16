import { useEffect, useState } from 'react';
import { calm } from './motion';

// Cycles through words with a slide-up change and a gold shimmer.
export default function RotatingWord({ words, every = 2400 }) {
  const [i, setI] = useState(0);
  useEffect(() => {
    if (calm()) return undefined;
    const t = setInterval(() => setI((n) => (n + 1) % words.length), every);
    return () => clearInterval(t);
  }, [words.length, every]);
  return (
    <span className="swap" aria-live="off">
      <span className="sr-only">{words.join(', ')}</span>
      <span key={i} className="swap-word" aria-hidden="true">{words[i]}</span>
    </span>
  );
}
