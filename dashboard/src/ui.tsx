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
export const colors = ["#44e3b0", "#76a9ff", "#f4bb67", "#b398ff", "#ff828e"];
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
              stroke="#253042"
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
              tick={{ fill: "#95a3ba", fontSize: 11 }}
            />
          )}
          <YAxis
            hide={small}
            domain={small ? ["dataMin", "dataMax"] : [0, "auto"]}
            tickLine={false}
            axisLine={false}
            tick={{ fill: "#95a3ba", fontSize: 11 }}
          />
          {!small && (
            <Tooltip
              contentStyle={{
                background: "#121d2c",
                border: "1px solid #394657",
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
              dot={small ? false : { r: 3, strokeWidth: 2, fill: "#101722" }}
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
export function Landscape() {
  const pixels: ReactNode[] = [];
  for (let i = 0; i < 58; i++)
    pixels.push(
      <rect
        key={i}
        x={(i * 151) % 480}
        y={(i * 73) % 106}
        width={i % 4 ? 1 : 2}
        height={i % 4 ? 1 : 2}
        fill="#98ffdf"
        opacity={0.2 + (i % 6) / 9}
      />,
    );
  for (let layer = 0; layer < 3; layer++)
    for (let i = 0; i < 62; i++) {
      const y =
        8 *
        Math.round(
          10 +
            3 * layer +
            Math.sin(i * 0.23 + layer * 4) * 2 +
            Math.cos(i * 0.47 + layer) * 0.9,
        );
      pixels.push(
        <rect
          key={layer + "-" + i}
          x={i * 8}
          y={y}
          width="8"
          height="160"
          fill={["#195257", "#12383e", "#0b232e"][layer]}
        />,
      );
    }
  return (
    <svg
      className="scene"
      viewBox="0 0 480 168"
      preserveAspectRatio="xMaxYMax meet"
      shapeRendering="crispEdges"
      aria-hidden="true"
    >
      <defs>
        <linearGradient id="sky" x2="0" y2="1">
          <stop stopColor="#0c1c2c" />
          <stop offset=".65" stopColor="#21726b" />
        </linearGradient>
        <linearGradient id="veil">
          <stop stopColor="#101c26" />
          <stop offset=".65" stopColor="#101c26" stopOpacity="0" />
        </linearGradient>
      </defs>
      <path fill="url(#sky)" d="M0 0H480V168H0z" />
      {pixels}
      <path fill="#82ffe1" opacity=".12" d="M302 20h48v48h-48z" />
      <path fill="#afffe6" d="M311 29h30v30h-30z" />
      <path fill="#75dbc4" d="M315 44h6v7h-6zm14-12h8v6h-8z" />
      {[128, 180, 222, 407, 440, 478].map((x, i) => (
        <g
          transform={
            "translate(" +
            x +
            " " +
            [74, 94, 79, 61, 26, 50][i] +
            ") scale(" +
            [1, 0.7, 0.95, 1.1, 1.5, 1.3][i] +
            ")"
          }
          key={x}
        >
          <path
            fill="#081c27"
            d="M-4 0h8v10h6v8h6v8h-6v6h10v9h-7v6h12v12h-21v45h-8v-45h-21v-12h12v-6h-7v-9h10v-6h-6v-8h6v-8h6z"
          />
        </g>
      ))}
      <path fill="#071821" d="M195 168v-14h50v-11h55v-12h45v-10h62v-9h73v56z" />
      <path
        fill="#21947b"
        d="M245 143h55v-12h45v-10h62v-9h73v5h-73v9h-62v10h-45v12h-55z"
      />
      {[274, 317, 367].map((x, i) => (
        <g key={x} transform={"translate(" + x + " " + [109, 97, 87][i] + ")"}>
          <path
            fill="#07141e"
            d="M-7 0H7V13H9V26H5V34H1V26H-1V34H-5V26H-9V13H-7z"
          />
          <path fill={colors[i]} d="M-7 0H7V3H-7zM-7 14H7V23H-7z" />
          <path fill="#ffffff" opacity=".25" d="M-7 3H-4V12H-7z" />
        </g>
      ))}
      <path fill="url(#veil)" d="M0 0h480v168H0z" />
    </svg>
  );
}
