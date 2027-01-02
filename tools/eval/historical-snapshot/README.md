# Restore the original historical evidence snapshot (F-26-index)

This is a frozen, one-time recovery path for the Research Data maintainer. It
contains only the original public CI artifact inventory, recovery code, archive
layout metadata and aggregate coverage — not gameplay records or credentials.

The source copy is in Mathew's ChatGPT Library, with **632 episode rows** (630
historical plus two verification episodes), 390,572,901 bytes, SHA-256
`e9227b5a1b8074791543771d7daa464f4080c8101e3290de241b5745e5a9a365`.
It is independent backup/diagnostic evidence; do not count its episodes again
or treat them as approved training samples.

The original inputs are time-limited GitHub artifacts. Recover them promptly.
The pinned IDs, raw byte counts and SHA-256 digests are verified on download.
The packer's original metadata order and ZIP timestamps are restored; the
uncompressed member fingerprint and exact original ZIP digest must match.
The frozen pack/recover scripts are not the current collector. Never execute
archive contents.

From repo root with Python 3.12+ and GitHub CLI authorized to read Actions:

```sh
python tools/eval/historical-snapshot/restore.py
```

The output is `Kindred-Evidence.zip` in the current directory. Do not commit it.
On an authorized machine with a private dataset write token in the environment
(NOT the command line or chat), upload the exact ZIP:

```sh
python -m pip install huggingface_hub==1.10.0
python tools/eval/historical-snapshot/restore.py --upload-only
```

The target is [the private Kindred dataset](https://huggingface.co/datasets/Mathew-K/Kindred-MC-experience).
The uploader refuses public datasets, a conflicting existing file, or a
nonmatching local snapshot, and verifies the remote LFS digest after upload.

The dedicated Actions workflow verifies reconstruction on PRs and uploads on
protected main only, using the existing `kindred-archive` environment. It
doesn't upload the private ZIP as a public Actions artifact. If rebuilding
fails (expired input or compression mismatch), preserve the original Library
copy and transfer it with an authorized private upload route rather than
changing the expected digest or silently substituting different data.

This does not modify the ongoing archival workflow, dashboard or recorder.
