import { useEffect, useRef } from 'react';

// Thin colour bar at the top that fills as you scroll down the page.
export default function ScrollProgress() {
  const bar = useRef(null);
  useEffect(() => {
    let raf;
    const update = () => {
      const h = document.documentElement.scrollHeight - window.innerHeight;
      bar.current.style.transform = `scaleX(${h > 0 ? window.scrollY / h : 0})`;
    };
    const onScroll = () => { cancelAnimationFrame(raf); raf = requestAnimationFrame(update); };
    window.addEventListener('scroll', onScroll, { passive: true });
    update();
    return () => window.removeEventListener('scroll', onScroll);
  });
  return <div ref={bar} className="progress" aria-hidden="true" />;
}
