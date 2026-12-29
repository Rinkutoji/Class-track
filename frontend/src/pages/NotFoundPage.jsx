import { Link } from 'react-router';

export default function NotFoundPage() {
  return (
    <div className="space-y-2">
      <h1 className="text-2xl font-semibold text-navy">Page not found</h1>
      <Link to="/" className="text-brand hover:underline">
        Go to your home page
      </Link>
    </div>
  );
}
