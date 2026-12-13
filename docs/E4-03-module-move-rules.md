# E4-03 · Move a module as one item

These rules define the expected behavior before implementing module movement.

- Move only a module that is still a top-level item in the selected protocol.
- Move the entire module as one item; do not separate or reorder its exercises or nested modules.
- Place the module at the requested position among the protocol's top-level items.
- Treat the destination index as the module's final position after the move.
- Keep all other top-level items in their relative order.
- Do not change exercise prescription counts when moving a module.
- Do not move a module in the protocol currently used by a session. Choose New Session to release it first.
- Reject a null, stale, non-member module, or an invalid destination without changing the protocol.
- If the requested position is the module's current position, leave the protocol unchanged.
- On rejection, provide a clear message to the clinician.
