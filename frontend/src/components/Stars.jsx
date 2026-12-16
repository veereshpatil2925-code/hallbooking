// Shows a rating like ★★★★☆ 4.2 (12)
export default function Stars({ rating, count }) {
  if (!count) return <span className="stars muted">No reviews yet</span>;
  const full = Math.round(rating);
  return (
    <span className="stars" aria-label={`${rating} out of 5 from ${count} reviews`}>
      <span className="star-icons" aria-hidden="true">{'★'.repeat(full)}{'☆'.repeat(5 - full)}</span>
      {' '}{rating.toFixed(1)} <span className="muted">({count})</span>
    </span>
  );
}
