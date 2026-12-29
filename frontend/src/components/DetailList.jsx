export default function DetailList({ title, items }) {
  return (
    <section className="rounded-xl border border-slate-200 bg-white p-5">
      <h2 className="mb-3 font-semibold text-navy">{title}</h2>
      <dl className="divide-y divide-slate-100">
        {items.map(([label, value]) => (
          <div key={label} className="flex flex-col py-2 sm:flex-row sm:gap-4">
            <dt className="w-40 shrink-0 text-sm text-slate-500">{label}</dt>
            <dd className="break-words">{value || '—'}</dd>
          </div>
        ))}
      </dl>
    </section>
  );
}
