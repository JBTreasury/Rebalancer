export const money = (value: number) => `$${Math.round(value).toLocaleString("en-US")}`;

export const millions = (value: number) => `$${(value / 1e6).toFixed(2)}M`;

export const percent = (value: number) => `${(value * 100).toFixed(1)}%`;

export const signedPercent = (value: number, digits = 1) => {
  const rounded = Number((value * 100).toFixed(digits));
  const sign = rounded > 0 ? "+" : rounded < 0 ? "\u2212" : "";
  return `${sign}${Math.abs(rounded).toFixed(digits)}%`;
};

export const count = (value: number) => value.toLocaleString("en-US");

/** The rebalancer acts when a holding is this far from its target. */
export const BAND = 0.02;

/** A color per portfolio. It follows the name, so it never changes when the order does. */
export const seriesColor = (portfolio: string) =>
  ({ Growth: "var(--series-1)", Balanced: "var(--series-2)", Defensive: "var(--series-3)" })[portfolio] ??
  "var(--muted)";
