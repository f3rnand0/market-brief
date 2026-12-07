# Use one OpenAI-compatible LLM boundary

## Decision

Configure the extractor with one OpenAI-compatible chat model: endpoint, model
name, and API key. Switching to another compatible provider should require
configuration changes, not adapter changes.

## Consequences

Keep the two configuration kinds separate:

- Non-secret settings live in `config/application.yml`.
- The API key is injected at runtime through the environment. The composition
  root reads the configured variable and passes a plain
  `OpenAiCompatibleConfig` to the adapter. The repository stores no API key.

File and environment access stays in the composition root.
