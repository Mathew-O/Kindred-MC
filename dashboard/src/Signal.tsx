import { useRef, useState } from "react";
import { Check, ChevronDown, Search, X } from "lucide-react";
import { type Batch, fmt, total, sum, roster } from "./data";
import { Panel, InfoTip, type Props } from "./ui";
import { purpose } from "./batches";
import kindred from "../../assets/faces/kindred.png";
import sol from "../../assets/faces/sol.png";
import echo from "../../assets/faces/echo.png";

const faces: Record<string, string> = {
  Kindred: kindred,
  Sol: sol,
  Echo: echo,
};
export function Portrait({ name }: { name: string }) {
  return <img alt="" className="face" src={faces[name]} />;
}
export function BatchPicker({
  b,
  all,
  choose,
}: Pick<Props, "b" | "all" | "choose">) {
  const dialog = useRef<HTMLDialogElement>(null);
  const search = useRef<HTMLInputElement>(null);
  const [query, setQuery] = useState("");
  const matches = all.filter((x) =>
    [x.name, x.date, x.experiment?.purpose, x.experiment?.verdict, x.kind]
      .join(" ")
      .toLowerCase()
      .includes(query.trim().toLowerCase()),
  );
  function select(x: Batch) {
    dialog.current?.close();
    choose(x.id);
  }
  return (
    <>
      <button
        className="batch-trigger"
        aria-label={"Evaluation batch " + b.name}
        aria-haspopup="dialog"
        onClick={() => {
          dialog.current?.showModal();
          search.current?.focus();
        }}
      >
        {b.name} · {b.date.slice(5, 10)} <ChevronDown size={16} />
      </button>
      <dialog
        className="picker"
        ref={dialog}
        aria-label="Evaluation batch"
        onClose={() => setQuery("")}
      >
        <header>
          <h2>Choose a batch</h2>
          <button
            aria-label="Close picker"
            onClick={() => dialog.current?.close()}
          >
            <X size={20} />
          </button>
        </header>
        <label>
          <Search size={17} />
          <input
            type="search"
            ref={search}
            aria-label="Search batches"
            placeholder="Find a batch or objective"
            value={query}
            onChange={(e) => setQuery(e.target.value)}
            onKeyDown={(e) => {
              if (e.key === "Enter" && matches.length === 1) {
                e.preventDefault();
                select(matches[0]);
              }
            }}
          />
        </label>
        <div className="choices" key={query}>
          {matches.map((x) => (
            <button
              key={x.id}
              aria-current={x.id === b.id}
              onClick={() => select(x)}
            >
              <span>
                <b>{x.name}</b>
                <small>
                  {x.date.slice(0, 10)} · {x.kind}
                  {x.incomplete ? " · partial" : ""}
                </small>
              </span>
              <span>
                {purpose(x)}
                <small>{x.experiment?.verdict}</small>
              </span>
              {x.id === b.id && <Check size={17} />}
            </button>
          ))}
          {!matches.length && <p>No matching batches</p>}
        </div>
      </dialog>
    </>
  );
}
export function Deaths({ b, base }: { b: Batch; base?: Batch }) {
  const worlds = b.worlds.map((w) => ({ seed: w.seed, n: total(w, "deaths") }));
  const max = Math.max(0, ...worlds.map((w) => w.n).filter(Number.isFinite));
  const deaths = (batch: Batch, name: string) =>
    sum(batch.worlds.map((w) => w.players[name]?.deaths ?? NaN));
  if (!worlds.some((w) => Number.isFinite(w.n))) return null;
  const count = sum(worlds.map((w) => w.n));
  return (
    <div className="split">
      <Panel
        title={
          <span className="metric-label">
            Deaths by seed
            <InfoTip
              label="About world seeds"
              text="A seed is a number that generates a unique starting Minecraft world so runs can be repeated on the same terrain."
            />
          </span>
        }
        description="Total deaths recorded in each starting world. Shorter bars indicate better survival; lower is better."
        action={
          <small>
            {Number.isFinite(count) ? count + " total" : "Partial data"}
          </small>
        }
      >
        <div
          className="seed-bars"
          tabIndex={0}
          role="region"
          aria-label="Deaths by world seed"
        >
          {worlds.map(({ seed, n }, i) => (
            <div key={i}>
              <b>{fmt(n)}</b>
              <i
                style={{
                  height: max && Number.isFinite(n) ? (100 * n) / max : 0,
                }}
                className={
                  max > 0 && n === max && worlds.length > 1 ? "peak" : ""
                }
              />
              <small>{seed}</small>
            </div>
          ))}
        </div>
      </Panel>
      <Panel
        title="Player deaths"
        description="Combined deaths per player across the batch. Downward arrows mean fewer deaths than the baseline."
        action={base && <small>vs {base.name}</small>}
      >
        {roster(b.worlds).map((name) => {
          const n = deaths(b, name),
            diff = base ? n - deaths(base, name) : NaN;
          return (
            <div key={name} className="death-row">
              <Portrait name={name} />
              {name}
              <b>{fmt(n)}</b>
              {Number.isFinite(diff) && (
                <span className={diff > 0 ? "bad" : diff < 0 ? "good" : ""}>
                  {diff > 0 ? "↑" : diff < 0 ? "↓" : "→"} {Math.abs(diff)}
                </span>
              )}
            </div>
          );
        })}
      </Panel>
    </div>
  );
}
