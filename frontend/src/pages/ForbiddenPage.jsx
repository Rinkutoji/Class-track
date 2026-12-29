import { Link } from 'react-router';

export default function ForbiddenPage() {
  return (
    <div className="space-y-2">
      <h1 className="text-2xl font-semibold text-navy">You do not have access to this page</h1>
      <Link to="/" className="text-brand hover:underline">
        Go to your home page
      </Link>
    </div>
  );
}
