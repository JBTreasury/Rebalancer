import { type ReviewCase, send } from "./api";
import type { RunAction } from "./App";
import { count } from "./format";

const TITLES = {
  DUPLICATE_REQUEST: "Repeated request",
  DUPLICATE_FILL: "Repeated fill",
  KEY_REUSED: "Idempotency key reused",
  IP_BLOCKED: "Address blocked",
};

const STATUSES = { OPEN: "Open", ACKNOWLEDGED: "Acknowledged", RESOLVED: "Resolved" };

const time = (instant: string) => new Date(instant).toLocaleTimeString();

export function ReviewInbox({ cases, run }: { cases: ReviewCase[]; run: RunAction }) {
  const unresolved = cases.filter((c) => c.status !== "RESOLVED");
  const resolved = cases.filter((c) => c.status === "RESOLVED");
  return (
    <>
      <section className="panel">
        <h2>Needs review</h2>
        {unresolved.length === 0 && <p className="muted">Nothing to review. Try a retry storm or a click storm.</p>}
        {unresolved.map((c) => (
          <Case key={c.id} reviewCase={c} run={run} />
        ))}
      </section>
      {resolved.length > 0 && (
        <section className="panel">
          <h2>Resolved</h2>
          {resolved.map((c) => (
            <Case key={c.id} reviewCase={c} run={run} />
          ))}
        </section>
      )}
    </>
  );
}

function Case({ reviewCase: c, run }: { reviewCase: ReviewCase; run: RunAction }) {
  const act = (action: string, message: string) => () =>
    run(async () => {
      await send("POST", `/review-cases/${c.id}/${action}`);
      return message;
    });
  return (
    <article className="case">
      <h3>
        {TITLES[c.type]} <span className="badge">{c.severity === "HIGH" ? "⚠ High severity" : "Low severity"}</span>{" "}
        <span className="badge">{STATUSES[c.status]}</span>
      </h3>
      <p>{c.detail}.</p>
      <p>
        <b>Likely cause:</b> {c.likelyCause}
      </p>
      <p className="muted">
        {c.count === 1 ? "Happened once" : `Happened ${count(c.count)} times`} · first {time(c.firstSeen)} · last{" "}
        {time(c.lastSeen)} · <code>{c.subject}</code>
      </p>
      {c.status !== "RESOLVED" && (
        <div className="buttons">
          {c.status === "OPEN" && (
            <button className="quiet" onClick={act("acknowledge", "Case acknowledged.")}>
              Acknowledge
            </button>
          )}
          <button className="quiet" onClick={act("resolve", "Case resolved.")}>
            Resolve
          </button>
          {c.canUnblock && (
            <button className="quiet" onClick={act("unblock", `${c.subject} is unblocked.`)}>
              Unblock
            </button>
          )}
        </div>
      )}
    </article>
  );
}
