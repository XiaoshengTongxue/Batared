# QA
- Full 12 Node regression suites passed (including actual extracted Java pull lifecycle harness compiled and run with JDK).
- Large 1345-user simulated DOM: 29 batches, 6573 ms; 2690 row style reads, no extra row style reads on idle. This is a synthetic desktop timing, not mobile FPS or network speed.
- Verified exact reply target, delayed editor mount, stable ref on rerender, nested/ProseMirror input, disabled button, cancellation, existing draft, ambiguous/wrong recipient rejection, and no duplicate submission in synthetic DOM.
- Real device log confirms 3.0.25/275, Android 17; no action-specific diagnostics in that earlier log. No accounts or raw logs bundled.
- Android simulator unavailable: ADB server start failed. Live account refresh/reply and real device performance are not verified.
