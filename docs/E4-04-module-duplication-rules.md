# E4-04 · Therapy module duplication rules

These rules define the expected behavior before implementing module duplication.

- Only a valid, non-empty therapy module can be duplicated. A module must contain at least two
  exercise occurrences, including exercises nested in child modules.
- The duplicate is inserted immediately after the source module in the protocol.
- The duplicate receives a distinct display name: `Original name (copy)`. Further copies use
  `Original name (copy 2)`, `Original name (copy 3)`, and so on when needed.
- Every module container is copied recursively. Child order and nested module names are preserved.
- Exercise leaves continue to reference the same catalog exercises. Their clinical settings are
  shared because they describe the catalog exercise, while each copied module has its own
  independent membership structure.
- Creating the duplicate does not modify the source module or its child order.
- Prescription counts increase for the duplicate's exercise occurrences only when the duplicate
  is added to the protocol.
- If the source module is missing or invalid, the protocol remains unchanged and the UI receives a
  clear error message.
