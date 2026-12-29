import type { Holding, Portfolio } from "./api";
import { percent, signedPercent } from "./format";

const VOLATILITY = { CALM: "Calm", MODERATE: "Moderate", JUMPY: "Jumpy" };

export function Holdings({ portfolio }: { portfolio: Portfolio }) {
  const cashTarget = 1 - portfolio.holdings.reduce((sum, holding) => sum + holding.targetWeight, 0);
  return (
    <section className="panel">
      <h2>{portfolio.name} holdings</h2>
      <div className="scroll">
        <table>
          <thead>
            <tr>
              <th>Ticker</th>
              <th>Sector</th>
              <th>Volatility</th>
              <th className="num">Price</th>
              <th className="num">Weight</th>
              <th className="num">Target</th>
              <th className="num">Drift</th>
              <th>Under / over</th>
            </tr>
          </thead>
          <tbody>
            {portfolio.holdings.map((holding) => (
              <Row key={holding.ticker} holding={holding} />
            ))}
            <tr>
              <td colSpan={4}>Cash</td>
              <td className="num">{percent(portfolio.cashWeight)}</td>
              <td className="num">{percent(cashTarget)}</td>
              <td colSpan={2} />
            </tr>
          </tbody>
        </table>
      </div>
    </section>
  );
}

function Row({ holding }: { holding: Holding }) {
  return (
    <tr>
      <td title={holding.name}>{holding.ticker}</td>
      <td>{holding.sector}</td>
      <td>
        <span className="badge">{VOLATILITY[holding.volatility]}</span>
      </td>
      <td className="num">${holding.price.toFixed(2)}</td>
      <td className="num">{percent(holding.weight)}</td>
      <td className="num">{percent(holding.targetWeight)}</td>
      <td className="num">{signedPercent(holding.drift)}</td>
      <td>
        <DriftBar drift={holding.drift} />
      </td>
    </tr>
  );
}

/** Half of the bar's width is 10% drift. */
function DriftBar({ drift }: { drift: number }) {
  const width = Math.min(50, Math.abs(drift) * 500);
  return (
    <div className="drift" aria-hidden="true">
      <i className={drift < 0 ? "under" : "over"} style={{ width: `${width}%`, left: `${drift < 0 ? 50 - width : 50}%` }} />
    </div>
  );
}
