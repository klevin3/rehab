# E4-05 · Delete a therapy module as one item

These rules define the expected behavior before implementing module deletion.

- A module can be deleted only if it is still a top-level item in the selected protocol.
- Deleting a module removes the module container and all of its nested modules from that protocol.
- Exercises contained by the module are removed from the protocol sequence, but remain in the exercise catalog.
- The order and contents of all other protocol items remain unchanged.
- Prescription counts are reduced once for every exercise occurrence removed with the module.
- Do not delete the active or completed module, or a module belonging to the protocol currently used by a session.
- Reject a null, stale, or non-member module without changing the protocol or prescription counts.
- On rejection, provide a clear message to the clinician.
