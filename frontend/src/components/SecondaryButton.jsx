export default function SecondaryButton({ children, danger = false, className = '', ...props }) {
  return (
    <button
      type="button"
      {...props}
      className={`inline-flex min-h-11 items-center justify-center gap-2 rounded-lg border bg-white px-3 text-sm font-medium transition hover:bg-slate-50 focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-brand disabled:cursor-not-allowed disabled:opacity-60 ${
        danger ? 'border-red-300 text-red-700' : 'border-slate-300 text-navy'
      } ${className}`}
    >
      {children}
    </button>
  );
}
