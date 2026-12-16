import { Link } from 'react-router-dom';

export default function NotFound() {
  return (
    <div className="page narrow">
      <h1>Page not found</h1>
      <p>This page doesn't exist. <Link to="/">Go to the home page</Link>.</p>
    </div>
  );
}
