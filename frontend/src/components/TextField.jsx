import { Eye, EyeOff } from 'lucide-react';
import { useId, useState } from 'react';

export default function TextField({ label, error, hint, type = 'text', ...props }) {
  const id = useId();
  const [revealed, setRevealed] = useState(false);
  const isPassword = type === 'password';
  const noteId = error || hint ? `${id}-note` : undefined;

  return (
    <div>
      <label htmlFor={id} className="mb-1 block text-sm font-medium text-slate-700">
        {label}
      </label>
      <div className="relative">
        <input
          {...props}
          id={id}
          type={isPassword && revealed ? 'text' : type}
          aria-invalid={error ? 'true' : undefined}
          aria-describedby={noteId}
          className={`min-h-11 w-full rounded-lg border bg-white px-3 text-base outline-none transition focus:ring-2 focus:ring-brand/40 ${
            isPassword ? 'pr-11' : ''
          } ${error ? 'border-red-500' : 'border-slate-300 focus:border-brand'}`}
        />
        {isPassword && (
          <button
            type="button"
            onClick={() => setRevealed((value) => !value)}
            aria-label={revealed ? `Hide ${label.toLowerCase()}` : `Show ${label.toLowerCase()}`}
            className="absolute inset-y-0 right-0 flex w-11 items-center justify-center text-slate-500 hover:text-slate-800"
          >
            {revealed ? <EyeOff aria-hidden="true" className="size-4" /> : <Eye aria-hidden="true" className="size-4" />}
          </button>
        )}
      </div>
      {noteId && (
        <p id={noteId} className={`mt-1 text-sm ${error ? 'text-red-700' : 'text-slate-500'}`}>
          {error || hint}
        </p>
      )}
    </div>
  );
}
