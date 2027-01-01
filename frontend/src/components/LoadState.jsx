import Alert from './Alert.jsx';
import SecondaryButton from './SecondaryButton.jsx';

/** Shows "loading" or the error with a retry button. Renders nothing once data is there. */
export default function LoadState({ loading, error, data, reload }) {
  if (error) {
    return (
      <div className="space-y-2">
        <Alert>{error}</Alert>
        <SecondaryButton onClick={reload}>Try again</SecondaryButton>
      </div>
    );
  }
  return loading && !data ? (
    <p role="status" className="text-slate-500">
      Loading
    </p>
  ) : null;
}
