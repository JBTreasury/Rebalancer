import { useState } from "react";
import { type Order, type Portfolio, type Proposal, type Side, send } from "./api";
import { BAND, count, money } from "./format";
import type { RunAction } from "./App";

export function RebalancePanel({ portfolio, run }: { portfolio: Portfolio; run: RunAction }) {
  return (
    <section className="panel">
      <h2>Rebalance {portfolio.name}</h2>
      <Content portfolio={portfolio} run={run} />
    </section>
  );
}

function Content({ portfolio, run }: { portfolio: Portfolio; run: RunAction }) {
  const [busy, setBusy] = useState(false);
  const act = async (action: () => Promise<string>) => {
    setBusy(true);
    await run(action);
    setBusy(false);
  };

  if (portfolio.orders.some((order) => order.status !== "FILLED")) {
    return <OrdersInProgress orders={portfolio.orders} />;
  }
  if (portfolio.openProposal) {
    return <OpenProposal portfolio={portfolio} proposal={portfolio.openProposal} busy={busy} act={act} />;
  }
  const outsideBand = portfolio.maxDrift >= BAND;
  return (
    <>
      <p className="muted">
        {outsideBand
          ? "A holding has drifted more than 2% from its target."
          : "Every holding is within 2% of its target, so there is nothing to trade. Try a recession."}
      </p>
      <button
        disabled={!outsideBand || busy}
        onClick={() =>
          act(async () => {
            await send("POST", `/portfolios/${portfolio.id}/rebalance-proposals`);
            return `${portfolio.name}: proposal ready. Review the trades, then approve or reject them.`;
          })
        }
      >
        Propose rebalance
      </button>
    </>
  );
}

interface OpenProposalProps {
  portfolio: Portfolio;
  proposal: Proposal;
  busy: boolean;
  act: (action: () => Promise<string>) => Promise<void>;
}

function OpenProposal({ portfolio, proposal, busy, act }: OpenProposalProps) {
  return (
    <>
      <TradeTable
        lastColumn="Value"
        rows={proposal.trades.map((t) => ({ ...t, key: t.ticker, last: money(t.quantity * t.price) }))}
      />
      <ul className="checks">
        {proposal.compliance.map((check) => (
          <li key={check.rule}>
            <b>{check.status === "PASSED" ? "✓ Pass" : check.status === "FAILED" ? "✗ Fail" : "? Not checked"}</b>{" "}
            {check.rule}: {check.detail}
          </li>
        ))}
      </ul>
      {!proposal.approvable && <p className="muted">Approval needs every compliance rule to pass.</p>}
      <div className="buttons">
        <button
          disabled={!proposal.approvable || busy}
          onClick={() =>
            act(async () => {
              // The key belongs to the proposal, so a double click or a retry is the same request
              await send("POST", `/rebalance-proposals/${proposal.id}/approve`, {}, {
                "Idempotency-Key": `approve-${proposal.id}`,
              });
              return `${portfolio.name}: approved. The simulated broker is filling the orders.`;
            })
          }
        >
          Approve
        </button>
        <button
          className="quiet"
          disabled={busy}
          onClick={() =>
            act(async () => {
              await send("POST", `/rebalance-proposals/${proposal.id}/reject`);
              return `${portfolio.name}: rejected. Nothing was traded.`;
            })
          }
        >
          Reject
        </button>
      </div>
    </>
  );
}

function OrdersInProgress({ orders }: { orders: Order[] }) {
  // Orders come newest first, and one approval creates each ticker once. A repeat starts an older batch.
  const seen = new Set<string>();
  const firstRepeat = orders.findIndex((order) => seen.has(order.ticker) || !seen.add(order.ticker));
  const batch = firstRepeat === -1 ? orders : orders.slice(0, firstRepeat);
  const done = batch.filter((order) => order.status === "FILLED").length;
  return (
    <>
      <p>
        Filling orders: {done} of {batch.length} complete.
      </p>
      <TradeTable lastColumn="Filled" rows={batch.map((o) => ({ ...o, key: o.id, last: count(o.filledQuantity) }))} />
    </>
  );
}

interface TradeRow {
  key: string;
  side: Side;
  ticker: string;
  quantity: number;
  last: string;
}

function TradeTable({ rows, lastColumn }: { rows: TradeRow[]; lastColumn: string }) {
  return (
    <div className="scroll trades">
      <table>
        <thead>
          <tr>
            <th>Side</th>
            <th>Ticker</th>
            <th className="num">Shares</th>
            <th className="num">{lastColumn}</th>
          </tr>
        </thead>
        <tbody>
          {rows.map((row) => (
            <tr key={row.key}>
              <td>{row.side === "BUY" ? "Buy" : "Sell"}</td>
              <td>{row.ticker}</td>
              <td className="num">{count(row.quantity)}</td>
              <td className="num">{row.last}</td>
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  );
}
