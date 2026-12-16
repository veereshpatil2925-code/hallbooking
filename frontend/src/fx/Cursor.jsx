import { useEffect, useRef } from 'react';
import { calm, finePointer } from './motion';

// Small dot with a ring that follows the mouse. The ring grows over links and buttons.
export default function Cursor() {
  const dot = useRef(null);
  const ring = useRef(null);
  useEffect(() => {
    if (!finePointer() || calm()) return undefined;
    let x = -100, y = -100, rx = -100, ry = -100, raf;
    const move = (e) => {
      x = e.clientX; y = e.clientY;
      document.body.classList.add('moved');
      dot.current.style.transform = `translate(${x}px, ${y}px)`;
      const t = e.target.closest ? e.target.closest('a, button, .hall, label, select') : null;
      ring.current.classList.toggle('big', !!t);
    };
    const loop = () => {
      rx += (x - rx) * 0.18; ry += (y - ry) * 0.18;
      ring.current.style.transform = `translate(${rx}px, ${ry}px)`;
      raf = requestAnimationFrame(loop);
    };
    const out = () => document.body.classList.remove('moved');
    window.addEventListener('mousemove', move);
    document.addEventListener('mouseleave', out);
    raf = requestAnimationFrame(loop);
    return () => { window.removeEventListener('mousemove', move); document.removeEventListener('mouseleave', out); cancelAnimationFrame(raf); };
  }, []);
  return (<><div ref={dot} className="cur" aria-hidden="true" /><div ref={ring} className="cur-ring" aria-hidden="true" /></>);
}
