import { useState } from "react";
import { type Market, send } from "./api";
import { Controls } from "./Controls";
import { Holdings } from "./Holdings";
import { PortfolioCards } from "./PortfolioCards";
import { RebalancePanel } from "./RebalancePanel";
import { ReviewInbox } from "./ReviewInbox";
import { useDashboard } from "./useDashboard";
import { ValueChart } from "./ValueChart";

/** Runs a command, shows its result or its error, and refreshes the page. */
export type RunAction = (action: () => Promise<string>) => Promise<void>;

export function App() {
  const { dashboard, error, refresh } = useDashboard();
  const [chosenId, setChosenId] = useState<string | null>(null);
  const [message, setMessage] = useState("Trigger a market event, then rebalance the portfolio it disturbs.");
  const [page, setPage] = useState<"portfolios" | "inbox">(
    window.location.hash === "#inbox" ? "inbox" : "portfolios",
  );

  // Kept in the address, so the inbox survives a reload and can be linked to
  const open = (next: "portfolios" | "inbox") => {
    window.history.replaceState(null, "", `#${next}`);
    setPage(next);
  };

  if (!dashboard) {
    return <main className="muted">{error ? `Cannot load the dashboard: ${error}` : "Loading…"}</main>;
  }

  const { market, portfolios, reviewCases } = dashboard;
  const selected = portfolios.find((p) => p.id === chosenId) ?? portfolios.find((p) => p.name === "Growth") ?? portfolios[0];
  const toReview = reviewCases.filter((c) => c.status !== "RESOLVED").length;

  const run: RunAction = async (action) => {
    try {
      setMessage(await action());
    } catch (problem) {
      setMessage(problem instanceof Error ? problem.message : String(problem));
    }
    refresh();
  };

  const reset = () => {
    const key = window.prompt("Admin key");
    if (key) {
      run(async () => {
        await send("POST", "/demo/reset", undefined, { "X-Admin-Key": key });
        return "The demo is back to its starting data.";
      });
    }
  };

  return (
    <>
      <header>
        <div>
          <h1>Rebalancer</h1>
          <div className="muted">All data is simulated. Not investment advice.</div>
        </div>
        <Clock market={market} />
      </header>
      <main>
        <Controls dashboard={dashboard} portfolio={selected} run={run} />
        <p className="message" role="status">
          {error ? `Connection problem: ${error}. Trying again…` : message}
        </p>
        <nav className="tabs">
          <button aria-pressed={page === "portfolios"} onClick={() => open("portfolios")}>
            Portfolios
          </button>
          <button aria-pressed={page === "inbox"} onClick={() => open("inbox")}>
            Review inbox{toReview > 0 && ` (${toReview})`}
          </button>
        </nav>
        {page === "inbox" && <ReviewInbox cases={reviewCases} run={run} />}
        {page === "portfolios" && (
          <>
            <PortfolioCards portfolios={portfolios} selectedId={selected.id} onSelect={setChosenId} />
            <ValueChart portfolios={portfolios} />
            <div className="columns">
              <Holdings portfolio={selected} />
              <RebalancePanel key={selected.id} portfolio={selected} run={run} />
            </div>
          </>
        )}
      </main>
      <footer className="muted">
        Random seed: {market.seed}. Every visitor shares this market, so prices can move because of someone else.{" "}
        <button className="link" onClick={reset}>
          Reset demo
        </button>
      </footer>
    </>
  );
}

function Clock({ market }: { market: Market }) {
  const seconds = 390 / market.speed;
  return (
    <div className="clock">
      <b>
        Day {market.day}, {market.time}
      </b>
      <div className="muted">
        1 real second = {market.speed} trading {market.speed === 1 ? "minute" : "minutes"}. A trading day takes{" "}
        {seconds >= 60 ? `${seconds / 60} minutes` : `${seconds} seconds`}.
      </div>
    </div>
  );
}
