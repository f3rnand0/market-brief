# Evaluation backlog

Track proposed evaluation work here. Current evaluation behavior is in
[the architecture guide](ARCHITECTURE.md#6-evaluation-pipeline).

## Gold set

- Confirm reviewer capacity to independently check every Article and label in
  the current Gold set. With that capacity, adopt a labeling guide, re-review
  the full set, and resolve disagreements. Until then, keep the existing labels
  as the baseline without implying protocol-based review.
- Expand coverage across topics, regions, outlets, and writing styles when
  reviewers can label and review additional Articles. Establish a separately
  reviewed holdout set before using new data for tuning.

## Citation judge

- Once reviewer capacity is available, record human verdicts for a representative
  citation sample and compare them with judge outcomes to measure judge quality.
- Evaluate candidate judge and provider combinations against human-reviewed
  examples before relying on their verdicts.
