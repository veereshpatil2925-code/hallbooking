import { useEffect, useState } from 'react';
import { calm } from './motion';

const COLORS = ['#C2185B', '#F29F05', '#E06A00', '#D81B60', '#FFB300', '#8E24AA'];

// A short shower of falling petals over the hero. Fewer on phones, none for reduced motion.
export default function Petals() {
  const [petals, setPetals] = useState([]);
  useEffect(() => {
    if (calm()) return;
    const count = window.innerWidth < 720 ? 10 : 26;
    setPetals(Array.from({ length: count }, (_, i) => ({
      id: i,
      left: Math.random() * 100,
      delay: Math.random() * 5,
      dur: 6 + Math.random() * 5,
      dx: (Math.random() * 160 - 80).toFixed(0),
      rot: (Math.random() * 720 - 360).toFixed(0),
      size: 9 + Math.random() * 8,
      color: COLORS[i % COLORS.length],
    })));
  }, []);
  return (
    <div className="petals" aria-hidden="true">
      {petals.map((p) => (
        <i key={p.id} className="petal" style={{
          left: `${p.left}%`, width: `${p.size}px`, height: `${p.size * 0.7}px`, background: p.color,
          animationDelay: `${p.delay}s`, animationDuration: `${p.dur}s`, '--dx': `${p.dx}px`, '--rot': `${p.rot}deg`,
        }} />
      ))}
    </div>
  );
}
