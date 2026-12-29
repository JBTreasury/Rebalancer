import { type KeyboardEvent, type PointerEvent, useEffect, useRef, useState } from "react";
import type { Portfolio } from "./api";
import { money, seriesColor, signedPercent } from "./format";

const HEIGHT = 260;
const LEFT = 66;
const RIGHT = 84;
const TOP = 10;
const BOTTOM = 26;

/**
 * How much each portfolio has gained or lost since the left edge of the chart. In dollars, portfolios of
 * different sizes would share one tall scale and every line would look flat. Drawn by hand in SVG.
 */
export function ValueChart({ portfolios }: { portfolios: Portfolio[] }) {
  const box = useRef<HTMLDivElement>(null);
  const [width, setWidth] = useState(800);
  const [hover, setHover] = useState<number | null>(null);

  useEffect(() => {
    const observer = new ResizeObserver(([entry]) => setWidth(entry.contentRect.width));
    observer.observe(box.current!);
    return () => observer.disconnect();
  }, []);

  const points = Math.min(...portfolios.map((p) => p.valueHistory.length));
  const series = portfolios.map((p) => {
    const history = p.valueHistory.slice(-points);
    return { name: p.name, history, changes: history.map((point) => point.value / history[0].value - 1) };
  });
  const ready = Number.isFinite(points) && points >= 2;
  const times = ready ? series[0].history.map((point) => `Day ${point.day}, ${point.time}`) : [];

  const scale = ready ? niceScale(series.flatMap((s) => s.changes)) : null;
  const plotWidth = Math.max(1, width - LEFT - RIGHT);
  const x = (index: number) => LEFT + (plotWidth * index) / (points - 1);
  const y = (change: number) =>
    TOP + ((HEIGHT - TOP - BOTTOM) * (scale!.high - change)) / (scale!.high - scale!.low);
  const selected = hover === null || !ready ? null : Math.min(hover, points - 1);

  function onPointerMove(event: PointerEvent<SVGSVGElement>) {
    const left = event.currentTarget.getBoundingClientRect().left;
    const index = Math.round(((event.clientX - left - LEFT) / plotWidth) * (points - 1));
    setHover(Math.max(0, Math.min(points - 1, index)));
  }

  function onKeyDown(event: KeyboardEvent) {
    const step = event.key === "ArrowLeft" ? -1 : event.key === "ArrowRight" ? 1 : 0;
    if (step !== 0 && ready) {
      event.preventDefault();
      setHover(Math.max(0, Math.min(points - 1, (selected ?? points - 1) + step)));
    }
  }

  return (
    <section className="panel">
      <h2>
        Change in value {ready && <span className="muted">since {times[0]}</span>}
      </h2>
      <div className="legend">
        {portfolios.map((p) => (
          <span key={p.id}>
            <Key name={p.name} />
            {p.name}
          </span>
        ))}
      </div>
      <div className="chart" ref={box}>
        {!ready || !scale ? (
          <p className="muted">Collecting the first prices…</p>
        ) : (
          <>
            <svg
              viewBox={`0 0 ${width} ${HEIGHT}`}
              tabIndex={0}
              role="img"
              aria-label="Percent change of each portfolio over time. Use the left and right arrow keys to read them."
              onPointerMove={onPointerMove}
              onPointerLeave={() => setHover(null)}
              onBlur={() => setHover(null)}
              onKeyDown={onKeyDown}
            >
              {scale.ticks.map((tick) => (
                <g key={tick}>
                  <line x1={LEFT} x2={width - RIGHT} y1={y(tick)} y2={y(tick)} stroke={tick === 0 ? "var(--axis)" : "var(--grid)"} />
                  <text x={LEFT - 8} y={y(tick) + 4} textAnchor="end">
                    {signedPercent(tick, scale.digits)}
                  </text>
                </g>
              ))}
              {timeLabels(points, width).map(({ index, anchor }) => (
                <text key={index} x={x(index)} y={HEIGHT - 6} textAnchor={anchor}>
                  {times[index]}
                </text>
              ))}
              {series.map((s) => (
                <path
                  key={s.name}
                  d={s.changes
                    .map((change, i) => `${i ? "L" : "M"}${x(i).toFixed(1)} ${y(change).toFixed(1)}`)
                    .join("")}
                  fill="none"
                  stroke={seriesColor(s.name)}
                  strokeWidth={2}
                  strokeLinejoin="round"
                />
              ))}
              {endLabels(series.map((s) => ({ name: s.name, y: y(s.changes[points - 1]) }))).map((end) => (
                <g key={end.name}>
                  <circle
                    cx={x(points - 1)}
                    cy={end.y}
                    r={4}
                    fill={seriesColor(end.name)}
                    stroke="var(--surface)"
                    strokeWidth={2}
                  />
                  <text x={x(points - 1) + 10} y={end.labelY + 4}>
                    {end.name}
                  </text>
                </g>
              ))}
              {selected !== null && (
                <line x1={x(selected)} x2={x(selected)} y1={TOP} y2={HEIGHT - BOTTOM} stroke="var(--axis)" />
              )}
            </svg>
            {selected !== null && (
              <div
                className="tooltip"
                style={x(selected) > width / 2 ? { right: width - x(selected) + 12 } : { left: x(selected) + 12 }}
              >
                <div className="muted">{times[selected]}</div>
                {series.map((s) => (
                  <div key={s.name}>
                    <Key name={s.name} />
                    <b>{signedPercent(s.changes[selected], 2)}</b>
                    <span className="muted">
                      {s.name}, {money(s.history[selected].value)}
                    </span>
                  </div>
                ))}
              </div>
            )}
          </>
        )}
      </div>
      {ready && (
        <details>
          <summary>Show as a table</summary>
          <div className="scroll">
            <table>
              <thead>
                <tr>
                  <th>Time</th>
                  {series.map((s) => (
                    <th key={s.name} className="num">
                      {s.name}
                    </th>
                  ))}
                </tr>
              </thead>
              <tbody>
                {times
                  .map((time, index) => ({ time, index }))
                  .filter(({ index }) => index % 30 === (points - 1) % 30)
                  .reverse()
                  .map(({ time, index }) => (
                    <tr key={index}>
                      <td>{time}</td>
                      {series.map((s) => (
                        <td key={s.name} className="num">
                          {signedPercent(s.changes[index], 2)} ({money(s.history[index].value)})
                        </td>
                      ))}
                    </tr>
                  ))}
              </tbody>
            </table>
          </div>
        </details>
      )}
    </section>
  );
}

export function Key({ name }: { name: string }) {
  return <i className="key" style={{ background: seriesColor(name) }} />;
}

/** Rounds the axis to steps of 1, 2 or 5, so its labels are easy to read. */
function niceScale(values: number[]) {
  const smallest = Math.min(...values);
  const largest = Math.max(...values);
  const rough = Math.max(largest - smallest, 0.002) / 3;
  const power = 10 ** Math.floor(Math.log10(rough));
  const step = [1, 2, 5, 10].map((n) => n * power).find((n) => n >= rough)!;
  const low = Math.floor(smallest / step) * step;
  let high = Math.ceil(largest / step) * step;
  if (high === low) {
    high += step;
  }
  // Counted in whole steps, because adding small decimals again and again drifts away from exact zero
  const first = Math.round(low / step);
  const last = Math.round(high / step);
  const ticks = Array.from({ length: last - first + 1 }, (_, i) => (first + i) * step);
  return { low, high, ticks, digits: Math.max(1, Math.ceil(-Math.log10(step * 100))) };
}

function timeLabels(points: number, width: number) {
  const parts = Math.min(width < 600 ? 1 : 4, points - 1);
  return Array.from({ length: parts + 1 }, (_, i) => ({
    index: Math.round(((points - 1) * i) / parts),
    anchor: (i === 0 ? "start" : i === parts ? "end" : "middle") as "start" | "middle" | "end",
  }));
}

/** Moves labels apart when lines end close together. */
function endLabels(ends: { name: string; y: number }[]) {
  const sorted = [...ends].sort((a, b) => a.y - b.y).map((end) => ({ ...end, labelY: Math.max(end.y, TOP + 6) }));
  for (let i = 1; i < sorted.length; i++) {
    sorted[i].labelY = Math.max(sorted[i].labelY, sorted[i - 1].labelY + 15);
  }
  const overflow = Math.max(0, (sorted.at(-1)?.labelY ?? 0) - (HEIGHT - BOTTOM));
  return sorted.map((end) => ({ ...end, labelY: end.labelY - overflow }));
}
