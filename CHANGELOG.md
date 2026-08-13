# Changelog

All externally visible API changes follow a compatibility window of at least two
minor releases. New response fields are optional for clients; existing fields are
not removed within that window.

## Unreleased

- Added `version`, `requestId`, and `timestamp` to the standard API response envelope.
- Added provider-level AI circuit breaking and bounded crawler execution.
- Added centralized outbound HTTP timeouts and readiness probes.
- Added structured JSON application logs.
