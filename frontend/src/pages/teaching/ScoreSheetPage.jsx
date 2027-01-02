import { useEffect, useState } from 'react';
import { Link, useParams } from 'react-router';
import Alert from '../../components/Alert.jsx';
import Badge from '../../components/Badge.jsx';
import Button from '../../components/Button.jsx';
import LoadState from '../../components/LoadState.jsx';
import SecondaryButton from '../../components/SecondaryButton.jsx';
import TextField from '../../components/TextField.jsx';
import useLoad from '../../hooks/useLoad.js';
import { getScoreHistory, getScoreSheet, saveScores } from '../../services/teachingService.js';
import { errorMessage } from '../../utils/errors.js';
import { TYPE_LABELS } from './AssessmentsPage.jsx';

export default function ScoreSheetPage() {
  const { id } = useParams();
  return <ScoreSheet key={id} id={id} />;
}

const stored = (row) => ({ score: row.score === null || row.score === undefined ? '' : String(row.score), exempt: row.exempt });

function changed(row, draft) {
  if (!draft) return false;
  const before = stored(row);
  if (draft.exempt !== before.exempt) return true;
  if (draft.exempt) return false;
  if (draft.score.trim() === '' || before.score === '') return draft.score.trim() !== before.score;
  return Number(draft.score) !== Number(before.score);
}

/** A blank means "not entered". It is sent as null and never as zero. */
function problem(draft, maxScore) {
  if (draft.exempt || draft.score.trim() === '') return null;
  if (!/^\d+(\.\d{1,2})?$/.test(draft.score.trim())) return 'Enter a number with up to two decimals';
  return Number(draft.score) > maxScore ? `The maximum is ${maxScore}` : null;
}

function ScoreSheet({ id }) {
  const page = useLoad((signal) => getScoreSheet(id, signal), [id]);
  const [drafts, setDrafts] = useState({});
  const [reason, setReason] = useState('');
  const [failure, setFailure] = useState(null);
  const [saved, setSaved] = useState(null);
  const [busy, setBusy] = useState(false);
  const [showHistory, setShowHistory] = useState(false);
  const [round, setRound] = useState(0);

  const rows = page.data?.rows ?? [];
  const edits = rows.filter((row) => changed(row, drafts[row.enrollmentId]));

  // Warn before closing or reloading the tab while something is not saved.
  useEffect(() => {
    if (!edits.length) return undefined;
    const warn = (event) => event.preventDefault();
    window.addEventListener('beforeunload', warn);
    return () => window.removeEventListener('beforeunload', warn);
  }, [edits.length]);

  function reload() {
    setDrafts({});
    setFailure(null);
    setRound((value) => value + 1);
    page.reload();
  }

  if (!page.data) return <LoadState {...page} />;
  const { assessment, classSubject, editable } = page.data;
  const invalid = edits.some((row) => problem(drafts[row.enrollmentId], assessment.maxScore));

  function edit(row, change) {
    setSaved(null);
    setDrafts((current) => ({
      ...current,
      [row.enrollmentId]: { ...(current[row.enrollmentId] ?? stored(row)), ...change },
    }));
  }

  async function save(event) {
    event.preventDefault();
    setFailure(null);
    setSaved(null);
    setBusy(true);
    try {
      await saveScores(id, {
        reason: reason.trim() || null,
        entries: edits.map((row) => {
          const draft = drafts[row.enrollmentId];
          return {
            enrollmentId: row.enrollmentId,
            score: draft.exempt || draft.score.trim() === '' ? null : Number(draft.score),
            exempt: draft.exempt,
            version: row.version ?? null,
          };
        }),
      });
      setSaved(`Saved ${edits.length} ${edits.length === 1 ? 'score' : 'scores'}`);
      setDrafts({});
      setReason('');
      setRound((value) => value + 1);
      page.reload();
    } catch (error) {
      setFailure(errorMessage(error));
    } finally {
      setBusy(false);
    }
  }

  return (
    <>
      <Link to={`/class-subjects/${classSubject.id}`} className="inline-flex min-h-11 items-center text-sm text-brand">
        ← {classSubject.subjectName} · class {classSubject.className}
      </Link>
      <div>
        <h1 className="text-2xl font-semibold text-navy">{assessment.title}</h1>
        <p className="text-sm text-slate-500">
          {TYPE_LABELS[assessment.assessmentType]} · {assessment.gradingPeriodName} · {assessment.assessmentDate} · out of{' '}
          {assessment.maxScore}
        </p>
      </div>
      {!editable && <Alert tone="info">You can read these scores but not change them.</Alert>}
      {page.error && <LoadState {...page} />}
      {!rows.length && <p className="text-slate-500">No students in this class yet.</p>}

      {rows.length > 0 && (
        <form onSubmit={save} noValidate aria-label="Scores" className="space-y-3">
          <ul className="divide-y divide-slate-100 rounded-xl border border-slate-200 bg-white">
            {rows.map((row) => {
              const draft = drafts[row.enrollmentId] ?? stored(row);
              const error = problem(draft, assessment.maxScore);
              return (
                <li key={row.enrollmentId} className="flex flex-wrap items-center justify-between gap-2 p-3">
                  <div>
                    <p className="font-medium">
                      {row.studentName} {!row.active && <Badge>Left the class</Badge>}
                    </p>
                    <p className="text-sm text-slate-500">{row.studentCode}</p>
                    {error && (
                      <p id={`error-${row.enrollmentId}`} className="text-sm text-red-700">
                        {error}
                      </p>
                    )}
                  </div>
                  <div className="flex items-center gap-3">
                    <input
                      type="text"
                      inputMode="decimal"
                      aria-label={`Score of ${row.studentName} (${row.studentCode})`}
                      aria-invalid={error ? 'true' : undefined}
                      aria-describedby={error ? `error-${row.enrollmentId}` : undefined}
                      value={draft.exempt ? '' : draft.score}
                      disabled={!editable || draft.exempt || busy}
                      onChange={(event) => edit(row, { score: event.target.value })}
                      className={`min-h-11 w-24 rounded-lg border px-3 text-right text-base disabled:bg-slate-100 ${
                        error ? 'border-red-500' : 'border-slate-300'
                      }`}
                    />
                    <label className="flex min-h-11 items-center gap-1 text-sm text-slate-600">
                      <input
                        type="checkbox"
                        aria-label={`Exempt ${row.studentName} (${row.studentCode})`}
                        checked={draft.exempt}
                        disabled={!editable || busy}
                        onChange={(event) => edit(row, { exempt: event.target.checked })}
                        className="size-4"
                      />
                      Exempt
                    </label>
                  </div>
                </li>
              );
            })}
          </ul>
          {failure && (
            <div className="space-y-2">
              <Alert>{failure}</Alert>
              <SecondaryButton onClick={reload}>Discard my changes and reload</SecondaryButton>
            </div>
          )}
          {saved && <Alert tone="info">{saved}</Alert>}
          {editable && (
            <div className="flex flex-wrap items-end gap-2">
              <div className="grow">
                <TextField
                  label="Reason for the change (optional)"
                  maxLength={255}
                  value={reason}
                  onChange={(event) => setReason(event.target.value)}
                />
              </div>
              <Button type="submit" busy={busy} disabled={!edits.length || invalid}>
                Save scores
              </Button>
            </div>
          )}
        </form>
      )}

      <SecondaryButton aria-expanded={showHistory} onClick={() => setShowHistory((value) => !value)}>
        {showHistory ? 'Hide history' : 'Show change history'}
      </SecondaryButton>
      {showHistory && <History id={id} round={round} />}
    </>
  );
}

const shown = (score, status) => (status === 'EXEMPT' ? 'exempt' : (score ?? 'blank'));

function History({ id, round }) {
  const history = useLoad((signal) => getScoreHistory(id, signal), [id, round]);
  return (
    <section aria-label="Change history">
      <LoadState {...history} />
      {history.data && !history.data.length && <p className="text-slate-500">No changes yet.</p>}
      {history.data?.length > 0 && (
        <ul className="divide-y divide-slate-100 rounded-xl border border-slate-200 bg-white text-sm">
          {history.data.map((entry) => (
            <li key={entry.id} className="p-3">
              <p>
                {entry.studentName}: {entry.oldStatus ? shown(entry.oldScore, entry.oldStatus) : 'blank'} →{' '}
                {shown(entry.newScore, entry.newStatus)}
              </p>
              <p className="text-slate-500">
                {entry.changedBy} · {new Date(entry.changedAt).toLocaleString()}
                {entry.reason && ` · ${entry.reason}`}
              </p>
            </li>
          ))}
        </ul>
      )}
    </section>
  );
}
