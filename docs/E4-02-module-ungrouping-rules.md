# E4-02 · Ungroup a therapy module

These rules define the expected behavior before implementing module ungrouping.

- Ungroup only a module that is still a top-level item in the selected protocol.
- Replace the selected module with its exercises in the same position in the protocol.
- Flatten nested modules recursively so the resulting items are individual exercises.
- Preserve the order and every occurrence of the exercises contained in the module.
- Keep all other protocol items in their original order and position.
- Do not add or remove exercises from the protocol; prescription counts remain unchanged.
- Do not ungroup a module in the protocol currently used by a session. Choose New Session to
  release it first.
- Reject a null, stale, or non-member module without changing the protocol or prescription counts.
- On rejection, provide a clear message to the clinician.
