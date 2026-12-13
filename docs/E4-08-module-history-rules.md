# E4-08 · Undo and redo therapy module operations

These rules define which module changes are recorded and how they are restored.

- Record each successful module operation in the protocol's edit history.
- Support undo and redo for grouping, ungrouping, moving, duplicating, deleting, and adding exercises to a module.
- Undo operations in reverse order; redo them in the order in which they were undone.
- Restore the exact protocol structure, module names, item positions, and exercise order for each operation.
- Update exercise prescription counts to match the protocol after undo or redo.
- Do not record rejected requests or operations that do not change the protocol.
- Clear the redo history when a new operation is performed after undo.
- Do not apply undo or redo to a protocol currently used by a session.
- If a history operation is stale or cannot be applied, leave the protocol and its counts unchanged and show a clear message.
