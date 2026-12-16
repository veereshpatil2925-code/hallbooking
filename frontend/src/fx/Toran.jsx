// Marigold garland (toran) with mango leaves: drops in, then sways gently.
const GOLD = '#F29F05', DEEP = '#E06A00', CORE = '#FFD36B';

function Bead({ x, y, r, i }) {
  return (<><circle cx={x} cy={y} r={r} fill={i % 2 ? GOLD : DEEP} /><circle cx={x} cy={y} r={r * 0.38} fill={CORE} /></>);
}

export default function Toran() {
  const gap = 150;
  const swags = [], strands = [], leaves = [];
  for (let x0 = 0, n = 0; x0 < 1200; x0 += gap, n++) {
    const beads = [];
    for (let i = 0; i <= 14; i++) { const t = i / 14; beads.push(<Bead key={i} x={x0 + gap * t} y={6 + 4 * 34 * t * (1 - t)} r={6.5} i={i} />); }
    swags.push(<g key={x0} className="swag" style={{ animationDelay: `${n * 0.06}s` }}>{beads}</g>);
  }
  for (let x = 0, n = 0; x <= 1200; x += gap, n++) {
    const beads = [];
    for (let i = 0; i < 6; i++) beads.push(<Bead key={i} x={x} y={14 + i * 12} r={5.5} i={i + 1} />);
    strands.push(
      <g key={x} className="strand" style={{ transformOrigin: `${x}px 6px`, animationDelay: `${n * 0.06}s, ${1 + n * 0.25}s` }}>
        {beads}<path d={`M${x} 84 q-9 14 0 28 q9 -14 0 -28z`} fill="#2E7D5B" />
      </g>);
  }
  for (let x = gap / 2; x < 1200; x += gap) {
    leaves.push(
      <g key={x} className="strand" style={{ transformOrigin: `${x}px 40px`, animationDelay: `.2s, ${1.3 + x / 1000}s` }}>
        <path d={`M${x} 44 q-7 11 0 22 q7 -11 0 -22z`} fill="#3C9A70" />
      </g>);
  }
  return (
    <div className="toran" aria-hidden="true">
      <svg viewBox="0 0 1200 120" preserveAspectRatio="xMidYMin slice">{swags}{strands}{leaves}</svg>
    </div>
  );
}
