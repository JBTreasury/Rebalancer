// Reads use GraphQL, writes use REST. The types mirror schema.graphqls.

export type Side = "BUY" | "SELL";

export interface Holding {
  ticker: string;
  name: string;
  sector: string;
  volatility: "CALM" | "MODERATE" | "JUMPY";
  price: number;
  weight: number;
  targetWeight: number;
  drift: number;
}

export interface ValuePoint {
  day: number;
  time: string;
  value: number;
}

export interface Proposal {
  id: string;
  approvable: boolean;
  trades: { ticker: string; side: Side; quantity: number; price: number }[];
  compliance: { rule: string; status: "PASSED" | "FAILED" | "NOT_CHECKED"; detail: string }[];
}

export interface Order {
  id: string;
  ticker: string;
  side: Side;
  quantity: number;
  filledQuantity: number;
  status: "NEW" | "PARTIALLY_FILLED" | "FILLED";
}

export interface Portfolio {
  id: string;
  name: string;
  totalValue: number;
  cashWeight: number;
  maxDrift: number;
  holdings: Holding[];
  valueHistory: ValuePoint[];
  openProposal: Proposal | null;
  orders: Order[];
}

export interface Market {
  day: number;
  time: string;
  speed: number;
  seed: number;
  recessionActive: boolean;
}

export interface ReviewCase {
  id: string;
  type: "DUPLICATE_REQUEST" | "DUPLICATE_FILL" | "KEY_REUSED" | "IP_BLOCKED";
  severity: "LOW" | "HIGH";
  subject: string;
  detail: string;
  likelyCause: string;
  status: "OPEN" | "ACKNOWLEDGED" | "RESOLVED";
  count: number;
  firstSeen: string;
  lastSeen: string;
  canUnblock: boolean;
}

export interface Dashboard {
  market: Market;
  portfolios: Portfolio[];
  reviewCases: ReviewCase[];
}

const DASHBOARD_QUERY = `{
  market { day time speed seed recessionActive }
  portfolios {
    id name totalValue cashWeight maxDrift
    holdings { ticker name sector volatility price weight targetWeight drift }
    valueHistory { day time value }
    openProposal {
      id approvable
      trades { ticker side quantity price }
      compliance { rule status detail }
    }
    orders { id ticker side quantity filledQuantity status }
  }
  reviewCases {
    id type severity subject detail likelyCause status count firstSeen lastSeen canUnblock
  }
}`;

export async function loadDashboard(signal: AbortSignal): Promise<Dashboard> {
  const response = await fetch("/graphql", {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ query: DASHBOARD_QUERY }),
    signal,
  });
  if (!response.ok) {
    throw new Error(await problem(response));
  }
  const result = await response.json();
  // GraphQL answers 200 even when a query fails
  if (result.errors?.length) {
    throw new Error(result.errors[0].message);
  }
  return result.data;
}

export async function send<T = void>(
  method: "POST" | "PUT",
  path: string,
  body?: unknown,
  headers: Record<string, string> = {},
): Promise<T> {
  const response = await fetch(`/api/v1${path}`, {
    method,
    headers: { "Content-Type": "application/json", ...headers },
    body: body === undefined ? undefined : JSON.stringify(body),
  });
  if (!response.ok) {
    throw new Error(await problem(response));
  }
  const text = await response.text();
  return (text ? JSON.parse(text) : undefined) as T;
}

/** Errors arrive as ProblemDetail, whose "detail" is written for people. */
async function problem(response: Response): Promise<string> {
  const body = await response.json().catch(() => null);
  return body?.detail ?? `The server answered ${response.status}`;
}
