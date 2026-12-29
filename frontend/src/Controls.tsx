import { useState } from "react";
import { type Dashboard, type Portfolio, send } from "./api";
import type { RunAction } from "./App";
import { count } from "./format";

interface Props {
  dashboard: Dashboard;
  portfolio: Portfolio;
  run: RunAction;
}

export function Controls({ dashboard, portfolio, run }: Props) {
  const [busy, setBusy] = useState(false);
  const { market, portfolios } = dashboard;
  const ipoDone = portfolios.some((p) => p.holdings.some((holding) => holding.ticker === "NOVA"));
  const hasFill = portfolio.orders.some((order) => order.filledQuantity > 0);

  const act = (action: () => Promise<string>) => async () => {
    setBusy(true);
    await run(action);
    setBusy(false);
  };
  const event = (type: string, message: string) =>
    act(async () => {
      await send("POST", "/market/events", { type });
      return message;
    });

  return (
    <div className="buttons controls" role="group" aria-label="Demo controls">
      <button disabled={busy} onClick={event("TECH_SELL_OFF", "Technology stocks are dropping 8%.")}>
        Tech sells off 8%
      </button>
      <button
        disabled={busy || market.recessionActive}
        onClick={event(
          "RECESSION",
          "Recession: over 2 minutes, stocks fall about 28% while gold and Treasuries rise. Watch the drift grow.",
        )}
      >
        {market.recessionActive ? "Recession under way" : "Recession"}
      </button>
      <button
        disabled={busy || ipoDone}
        title={ipoDone ? "NOVA is already trading" : undefined}
        onClick={event("TECH_IPO", "NOVA is now trading. Growth has a 3% target for it and owns none yet.")}
      >
        Booming tech IPO
      </button>
      <span className="gap" />
      <button
        className="quiet"
        disabled={busy || !hasFill}
        title={hasFill ? undefined : `Approve a rebalance for ${portfolio.name} first`}
        onClick={act(async () => {
          const result = await send<{ approvalsSent: number; fillsSent: number; newOrders: number }>(
            "POST",
            "/demo/retry-storm",
            { portfolioId: portfolio.id },
          );
          return `Sent ${portfolio.name}'s last approval ${result.approvalsSent} more times and its last fill ${result.fillsSent} more times. New orders: ${result.newOrders}. The duplicates are in the review inbox.`;
        })}
      >
        Retry storm
      </button>
      <button
        className="quiet"
        disabled={busy}
        onClick={act(async () => {
          const result = await send<{
            address: string;
            sent: number;
            allowed: number;
            refused: number;
            blocked: number;
          }>("POST", "/demo/click-storm");
          return `Simulated ${count(result.sent)} requests from ${result.address}: ${count(result.allowed)} allowed, ${count(result.refused)} refused, ${count(result.blocked)} blocked.`;
        })}
      >
        Click storm
      </button>
      <span className="gap" />
      <button
        className="quiet"
        disabled={busy}
        onClick={act(async () => {
          const speed = market.speed === 1 ? 10 : 1;
          await send("PUT", "/market/speed", { tradingMinutesPerSecond: speed });
          return `The market now runs at ${speed}x.`;
        })}
      >
        Speed: {market.speed}x
      </button>
    </div>
  );
}
