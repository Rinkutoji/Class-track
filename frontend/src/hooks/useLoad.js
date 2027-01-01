import { useCallback, useEffect, useState } from 'react';
import { errorMessage } from '../utils/errors.js';

/** Loads data when the dependencies change. A reply that arrives too late is ignored. */
export default function useLoad(load, dependencies) {
  const [state, setState] = useState({ data: null, error: null, loading: true });
  const [version, setVersion] = useState(0);

  useEffect(() => {
    const controller = new AbortController();
    setState((current) => ({ ...current, error: null, loading: true }));
    load(controller.signal)
      .then((data) => {
        if (!controller.signal.aborted) setState({ data, error: null, loading: false });
      })
      .catch((failure) => {
        if (!controller.signal.aborted) setState({ data: null, error: errorMessage(failure), loading: false });
      });
    return () => controller.abort();
    // The caller lists what "load" depends on.
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [...dependencies, version]);

  const reload = useCallback(() => setVersion((value) => value + 1), []);
  return { ...state, reload };
}
