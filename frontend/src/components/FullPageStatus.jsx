import { LoaderCircle } from 'lucide-react';
import Button from './Button.jsx';

export default function FullPageStatus({ message, busy = false, onRetry }) {
  return (
    <main className="flex min-h-dvh flex-col items-center justify-center gap-4 p-6 text-center">
      {busy && <LoaderCircle aria-hidden="true" className="size-8 animate-spin text-brand" />}
      <p role="status" className="text-slate-600">
        {message}
      </p>
      {onRetry && <Button onClick={onRetry}>Try again</Button>}
    </main>
  );
}
