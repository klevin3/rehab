# E4-06 · Skip a therapy module as one item

These rules define the expected behavior before implementing module skipping.

- Skipping is available only while a protocol session is running and the active exercise belongs
  to the active module.
- The skip action applies to the active module as a whole: mark its active and remaining exercises
  as skipped, without marking them completed.
- Exercises completed before the skip remain completed and are not changed.
- After the module is skipped, continue with the first exercise after that module in protocol order.
- If there is no exercise after the module, complete the protocol session normally.
- Reject the action when the session is paused, safety-paused, ended, completed, or running a single
  exercise rather than a protocol.
- Reject the action if the module is null, no longer part of the active protocol, or does not contain
  the active exercise.
- A rejected request leaves session state and progress unchanged and reports a clear message.
