const TONES = {
  good: 'bg-green-100 text-green-800',
  info: 'bg-blue-100 text-blue-800',
  muted: 'bg-slate-100 text-slate-600',
};

export default function Badge({ tone = 'muted', children }) {
  return <span className={`rounded-full px-2 py-0.5 text-xs font-medium ${TONES[tone]}`}>{children}</span>;
}
