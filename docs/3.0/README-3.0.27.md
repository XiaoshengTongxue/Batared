# Batared 3.0.27 (277)
Targeted comment reply compatibility update. The previous release's own real-device log showed two successful refreshes and incremental follower pages, but a native reply stopped at recipient verification before actual submit.

The owner supplied a screenshot of the real official reply panel: a separate recipient heading and quoted original comment, a blank text editor and Send / Cancel. This release checks both the recipient and quoted original content in that scoped panel, including detached modal editors. It does not send to the top-level editor or a mismatched/ambiguous quote. Stable comment-ID and existing placeholder verification remain guarded. Native composer stays native, no original-page redirect. Diagnostic failure output contains counts of structural evidence only, no private content.

The previously working refresh and relation-list code are unchanged. The JS adapter is already patched and packed; old 276 patch scripts are historical, do not reapply.
