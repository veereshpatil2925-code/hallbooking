// Rangoli (kolam) pattern shown for halls that have no photo yet. It draws itself in.
export const TONES = [['#F6D9E4', '#C2185B'], ['#DCEFE5', '#2E7D5B'], ['#FDEBCF', '#E06A00'], ['#E4E0F7', '#5B4BB7']];

export default function Kolam({ index = 0 }) {
  const [bg, fg] = TONES[index % TONES.length];
  const dots = [];
  for (let y = 0, k = 0; y < 4; y++) {
    for (let x = 0; x < 5; x++, k++) dots.push(<circle key={k} className="dot" style={{ transitionDelay: `${k * 40}ms` }} cx={14 + x * 28} cy={14 + y * 26} r="2.4" fill={fg} />);
  }
  return (
    <svg className="kolam" viewBox="0 0 140 105" preserveAspectRatio="xMidYMid slice" aria-hidden="true">
      <rect width="140" height="105" fill={bg} />
      {dots}
      <g fill="none" stroke={fg} strokeWidth="1.6" opacity=".8">
        <path className="draw" d="M28 14 Q42 27 56 14 T84 14 T112 14" />
        <path className="draw" d="M28 92 Q42 79 56 92 T84 92 T112 92" />
        <circle className="draw" cx="70" cy="53" r="20" />
        <g className="petalring">
          <path className="draw" d="M70 33 Q90 53 70 73 Q50 53 70 33z" />
          <path className="draw" d="M50 53 Q70 33 90 53 Q70 73 50 53z" />
        </g>
      </g>
    </svg>
  );
}
