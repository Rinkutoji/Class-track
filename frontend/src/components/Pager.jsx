import SecondaryButton from './SecondaryButton.jsx';

export default function Pager({ page, pages, onPage }) {
  if (pages <= 1) return null;
  return (
    <nav aria-label="Pages" className="flex items-center justify-between gap-2">
      <SecondaryButton disabled={page === 0} onClick={() => onPage(page - 1)}>
        Previous
      </SecondaryButton>
      <p className="text-sm text-slate-500">
        Page {page + 1} of {pages}
      </p>
      <SecondaryButton disabled={page + 1 >= pages} onClick={() => onPage(page + 1)}>
        Next
      </SecondaryButton>
    </nav>
  );
}
