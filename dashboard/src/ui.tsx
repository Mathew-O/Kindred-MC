import { useId, useState, type ReactNode } from "react";
import {
  AreaChart,
  Area,
  ResponsiveContainer,
  XAxis,
  YAxis,
  Tooltip,
  CartesianGrid,
  BarChart,
  Bar,
} from "recharts";
import { ArrowUpRight } from "lucide-react";
import { type Batch, type Run, fmt, repo } from "./data";
export const colors = ["#51f38d", "#76a9ff", "#f4bb67", "#b398ff", "#ff9482"];
export function Panel({
  title,
  action,
  children,
  cls = "",
}: {
  title: ReactNode;
  action?: ReactNode;
  children: ReactNode;
  cls?: string;
}) {
  return (
    <section className={cls}>
      <header>
        <h2>{title}</h2>
        {action}
      </header>
      {children}
    </section>
  );
}
export function Select({
  label,
  value,
  set,
  items,
}: {
  label: string;
  value: string;
  set: (s: string) => void;
  items: (string | [string, string])[];
}) {
  return (
    <select
      aria-label={label}
      value={value}
      onChange={(e) => set(e.target.value)}
    >
      {items.map((i) => {
        const [k, v] = typeof i === "string" ? [i, i] : i;
        return (
          <option key={k} value={k}>
            {v}
          </option>
        );
      })}
    </select>
  );
}
export function Table({ heads, rows }: { heads: string; rows: ReactNode[][] }) {
  const [limit, set] = useState(30);
  return (
    <div className="scroll">
      <table>
        <thead>
          <tr>
            {heads.split("|").map((h, i) => (
              <th key={i}>{h}</th>
            ))}
          </tr>
        </thead>
        <tbody>
          {rows.slice(0, limit).map((row, i) => (
            <tr key={i}>
              {row.map((v, j) => (
                <td key={j}>{v ?? "—"}</td>
              ))}
            </tr>
          ))}
        </tbody>
      </table>
      {!rows.length ? (
        <p>No matching records</p>
      ) : (
        rows.length > limit && (
          <button onClick={() => set(limit + 50)}>
            Show more · {rows.length - limit} remaining
          </button>
        )
      )}
    </div>
  );
}
export function Link({
  path,
  children,
}: {
  path: string;
  children: ReactNode;
}) {
  return (
    <a href={repo + "/" + path} target="_blank" rel="noreferrer">
      {children} <ArrowUpRight size={13} />
    </a>
  );
}
export function Badge({ value }: { value: string }) {
  return (
    <span
      className={
        "badge " +
        (/failure|cancelled|regress/.test(value)
          ? "bad"
          : /success|earned|Complete/.test(value)
            ? "good"
            : "warn")
      }
    >
      {value}
    </span>
  );
}
export function Metrics({ rows }: { rows: [string, ReactNode][] }) {
  return (
    <div className="metrics">
      {rows.map(([k, v]) => (
        <div key={k}>
          <small>{k}</small>
          <strong>{v ?? "—"}</strong>
        </div>
      ))}
    </div>
  );
}
export function Chart({
  values,
  color = colors[0],
  small = false,
  bars = false,
}: {
  values: { name: string; value: number }[];
  color?: string;
  small?: boolean;
  bars?: boolean;
}) {
  const id = "fill" + useId().replaceAll(":", "");
  if (!values.some((v) => isFinite(v.value)))
    return small ? null : <p>No measurements available</p>;
  const points = values.map((v) => ({
    ...v,
    value: isFinite(v.value) ? +v.value.toFixed(2) : null,
  }));
  const C = bars ? BarChart : AreaChart;
  return (
    <div
      style={{
        height: small ? 44 : 228,
        width: small ? "38%" : "100%",
        minWidth: 0,
      }}
    >
      <ResponsiveContainer>
        <C
          data={points}
          margin={
            small
              ? { top: 3, right: 0, left: 0, bottom: 2 }
              : { top: 14, right: 18, left: -20, bottom: 6 }
          }
        >
          <defs>
            <linearGradient id={id} x1="0" y1="0" x2="0" y2="1">
              <stop offset="0%" stopColor={color} stopOpacity={0.3} />
              <stop offset="100%" stopColor={color} stopOpacity={0.01} />
            </linearGradient>
          </defs>
          {!small && (
            <CartesianGrid
              vertical={false}
              stroke="#303230"
              strokeDasharray="4 4"
            />
          )}
          {!small && (
            <XAxis
              dataKey="name"
              tickLine={false}
              axisLine={false}
              tickMargin={10}
              minTickGap={12}
              tick={{ fill: "#adb5af", fontSize: 11 }}
            />
          )}
          <YAxis
            hide={small}
            domain={small ? ["dataMin", "dataMax"] : [0, "auto"]}
            tickLine={false}
            axisLine={false}
            tick={{ fill: "#adb5af", fontSize: 11 }}
          />
          {!small && (
            <Tooltip
              contentStyle={{
                background: "#181918",
                border: "1px solid #414642",
                borderRadius: 8,
              }}
              cursor={{ stroke: "#506076", fill: "#ffffff09" }}
            />
          )}
          {bars ? (
            <Bar
              dataKey="value"
              fill={color}
              radius={[4, 4, 0, 0]}
              isAnimationActive={false}
            />
          ) : (
            <Area
              dataKey="value"
              type="linear"
              strokeWidth={2}
              stroke={color}
              fill={"url(#" + id + ")"}
              dot={small ? false : { r: 3, strokeWidth: 2, fill: "#181918" }}
              isAnimationActive={false}
            />
          )}
        </C>
      </ResponsiveContainer>
    </div>
  );
}
export function Bars({ rows }: { rows: [string, number, string?][] }) {
  const max = Math.max(1, ...rows.map((r) => r[1]));
  return (
    <div className="bars">
      {rows.map(([key, v, c]) => (
        <div key={key}>
          <span>{key}</span>
          <div className="track">
            <div
              style={{
                width: (100 * v) / max + "%",
                background: c ?? colors[0],
              }}
            />
          </div>
          <b>{fmt(v)}</b>
        </div>
      ))}
    </div>
  );
}
export function Source({ b }: { b: Batch }) {
  return <Link path={b.source}>{b.name}</Link>;
}
export type Props = {
  b: Batch;
  all: Batch[];
  history: Batch[];
  stages: string[];
  choose: (id: string) => void;
  runs: Run[];
};
