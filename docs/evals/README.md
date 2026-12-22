# Eval results

- `latest.json` and `latest.md`: the most recent `RunEval` report, overwritten on
  every run (see `storage.latestEvalsDir`).
- `gold-<n>-model-comparison.md`: a Gold-set model comparison (see
  [the comparison guide](../evaluation/langchain4j-model-comparison.md)). Named by
  the Gold version it scored. Each is a historical snapshot; it is not comparable
  with a later Gold version without a rerun.
- Every run is also summarized in [`../eval-history.md`](../eval-history.md).
