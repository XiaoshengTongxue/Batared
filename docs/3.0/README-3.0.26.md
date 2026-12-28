# Batared 3.0.26 (276)
Three focused stability fixes, with the original 3.0.25 project left untouched.

- Feed refresh: serialized gesture/pull lifecycle and a new official-document load; duplicates request additional official pages, no fabricated data. Existing cards remain on network failure or no fresh results.
- Native reply: exact target resolved from stable comment data, asynchronous real editor proof and send-ready observation, one submit per native transaction. Draft preserved on failure and ambiguous target. Never send without proof of the target. No jump to the original site.
- Relations: bounded 48-person data batches, cached metadata and incremental RecyclerView updates with stable IDs. Pending async loads continue polling; idle polling doesn't rescan rows.
- Diagnostics: PullRefresh, Relations and Comment phases, timings, counts and failure reason; no note IDs, user identities, URLs or comment bodies in new diagnostic events.

The JS adapter has already been patched and packed into p.bin. Do not reapply the two historical patch scripts to this source. Rebuild adapter with tools/obfuscate-js.mjs after editing it.
