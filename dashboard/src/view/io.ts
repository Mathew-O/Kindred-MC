export async function read(
  url: string,
  signal: AbortSignal,
  compressed = false,
) {
  const r = await fetch(url, {
    signal,
    cache: compressed ? "default" : "no-store",
    credentials: "omit",
    redirect: "error",
  });
  if (!r.ok || !r.body) throw Error("Telemetry unavailable");
  const stream =
    compressed && !r.headers.get("content-encoding")
      ? r.body.pipeThrough(new DecompressionStream("gzip"))
      : r.body;
  const reader = stream.getReader(),
    chunks: Uint8Array<ArrayBuffer>[] = [];
  let total = 0;
  for (;;) {
    const { value, done } = await reader.read();
    if (done) break;
    if ((total += value.length) > 12_000_000) {
      await reader.cancel();
      throw Error("Recording too large");
    }
    chunks.push(value);
  }
  return JSON.parse(await new Blob(chunks).text());
}
