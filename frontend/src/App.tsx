import { useState } from "react";
import type { Market } from "./api";
import { Holdings } from "./Holdings";
import { PortfolioCards } from "./PortfolioCards";
import { useDashboard } from "./useDashboard";
import { ValueChart } from "./ValueChart";

export function App() {
  const { dashboard, error } = useDashboard();
  const [chosenId, setChosenId] = useState<string | null>(null);

  if (!dashboard) {
    return <main className="muted">{error ? `Cannot load the dashboard: ${error}` : "Loading…"}</main>;
  }

  const { market, portfolios } = dashboard;
  const selected = portfolios.find((p) => p.id === chosenId) ?? portfolios.find((p) => p.name === "Growth") ?? portfolios[0];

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
        {error && <p role="status">Connection problem: {error}. Trying again…</p>}
        <PortfolioCards portfolios={portfolios} selectedId={selected.id} onSelect={setChosenId} />
        <ValueChart portfolios={portfolios} />
        <Holdings portfolio={selected} />
      </main>
      <footer className="muted">
        Random seed: {market.seed}. Every visitor shares this market, so prices can move because of someone else.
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
