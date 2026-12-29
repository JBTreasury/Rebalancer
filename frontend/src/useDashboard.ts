import { useCallback, useEffect, useRef, useState } from "react";
import { type Dashboard, loadDashboard } from "./api";

/** Loads the dashboard every second. Each request waits for the last one, so a slow server is not flooded. */
export function useDashboard() {
  const [dashboard, setDashboard] = useState<Dashboard | null>(null);
  const [error, setError] = useState<string | null>(null);
  const refreshNow = useRef<() => void>(() => {});

  useEffect(() => {
    const abort = new AbortController();
    let timer: number | undefined;
    let loading = false;

    async function load() {
      if (loading) {
        return;
      }
      loading = true;
      window.clearTimeout(timer);
      let failed = false;
      try {
        setDashboard(await loadDashboard(abort.signal));
        setError(null);
      } catch (problem) {
        failed = true;
        if (!abort.signal.aborted) {
          setError(problem instanceof Error ? problem.message : String(problem));
        }
      } finally {
        loading = false;
        if (!abort.signal.aborted) {
          timer = window.setTimeout(load, failed ? 5000 : 1000);
        }
      }
    }

    refreshNow.current = load;
    load();
    return () => {
      abort.abort();
      window.clearTimeout(timer);
    };
  }, []);

  const refresh = useCallback(() => refreshNow.current(), []);
  return { dashboard, error, refresh };
}
