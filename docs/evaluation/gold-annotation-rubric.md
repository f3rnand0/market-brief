# Gold annotation rubric

Gold labels contain every distinct, investor-relevant claim stated in an
Article. They are an extraction reference, not a ranking of what belongs in a
short Report.

## Relevance threshold

Include claims about material company, market, sector, economic, or policy
developments. This includes company results and guidance, material strategy or
financing decisions, significant market moves, sector-wide changes, economic
data and central-bank actions, and policy or regulatory changes with a direct
market or business connection.

Exclude generic background, opinion, consumer anecdotes, and tangents unless
the Article connects them to a material company, market, sector, economic, or
policy development. Do not add implications or causes that the Article does
not state. An Article may have no claims above this threshold.

## Priority

- `CORE`: the central development in the headline or lead, or another
  explicitly material result, decision, risk, or change that defines the
  Article's investor-relevant news.
- `SECONDARY`: a distinct, relevant development that adds material context,
  evidence, a related consequence, or another important facet, but is not
  central to the Article.

Priority does not determine whether a claim is included. Capture all distinct
claims above the relevance threshold, then mark each one `CORE` or `SECONDARY`.

## Claim and evidence shape

- Keep each `NewsItem` to one fact or one tightly connected event.
- Quote exact spans from the Article body (or headline when the body does not
  contain the wording) that support the complete assertion.
- Preserve material numbers and units, dates and time frames, direction,
  attribution, and uncertainty. A quote must support each of those details.
- Use consistent `type`, `region`, `subjects`, `direction`, `cause`, and
  `metrics` values. A `Metric` keeps the value and unit separately.
- Do not merge independent developments into one claim or split one event into
  redundant claims.

