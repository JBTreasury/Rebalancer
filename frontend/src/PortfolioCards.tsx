import type { Portfolio } from "./api";
import { BAND, millions, percent } from "./format";
import { Key } from "./ValueChart";

interface Props {
  portfolios: Portfolio[];
  selectedId: string;
  onSelect: (id: string) => void;
}

export function PortfolioCards({ portfolios, selectedId, onSelect }: Props) {
  return (
    <div className="cards">
      {portfolios.map((p) => (
        <button key={p.id} className="card" aria-pressed={p.id === selectedId} onClick={() => onSelect(p.id)}>
          <span className="name">
            <Key name={p.name} />
            {p.name}
          </span>
          <span className="value">{millions(p.totalValue)}</span>
          <span className="muted">
            Max drift {percent(p.maxDrift)}
            {p.maxDrift >= BAND && " · ⚠ outside 2% band"}
          </span>
        </button>
      ))}
    </div>
  );
}
