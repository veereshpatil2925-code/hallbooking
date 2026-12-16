import { useState } from 'react';

// Hall photo, or a calm placeholder with the hall's initials when there is no photo (or it fails to load).
export default function HallImage({ src, name, className = '' }) {
  const [broken, setBroken] = useState(false);
  if (!src || broken) {
    const initials = name.split(/\s+/).filter(Boolean).slice(0, 2).map((w) => w[0].toUpperCase()).join('');
    return <div className={`hall-img-empty ${className}`} role="img" aria-label={`${name} (no photo yet)`}><span>{initials}</span></div>;
  }
  return <img className={className} src={src} alt={name} loading="lazy" onError={() => setBroken(true)} />;
}
