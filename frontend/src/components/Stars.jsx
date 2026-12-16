// Shows a rating like ★ 4.2 (12 reviews)
export default function Stars({ rating, count }) {
  if (!count) return <span className="stars new">New</span>;
  return (
    <span className="stars" aria-label={`${rating} out of 5 from ${count} reviews`}>
      <span className="star-icon" aria-hidden="true">★</span> {Number(rating).toFixed(1)} <span className="muted">({count})</span>
    </span>
  );
}
