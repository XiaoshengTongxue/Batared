# 305 → 306 homepage static regression proof

Compared actual preceding source archive against 306; the selected old-45 core implementations remain byte-identical. Shared source changes are explicit search-only dispatch/timeout guards. This is separate from Android runtime verification.

- NativeApp.java.void home() sha256=6490cd488f16ed2e7fdf2bb4ac371bf4e42e962b6ea7484192d3f1385c621eae
- NativeApp.java.void more() sha256=f070c7c533e1a406d4a27e0e9eed9129931898276417ccdcd4767b36b697328d
- NativeApp.java.void requestMore() sha256=6766757345c0787b832a085b88fd6c9735b2a32192c338b7eb340b840ec97357
- NativeApp.java.void beginPull() sha256=18cf6d4ec042598d988ae2f7fb2091aeb26c51a683db82e91085c751bd62adaf
- NativeApp.java.void pullMove(MotionEvent e) sha256=1930c4a01eae2f472f47d6a5c70ac7b276a14492af7d718d0a965de17b6ae9b3
- NativeApp.java.void pullEnd(MotionEvent e) sha256=714e94f68cac8c97b391a267a77c051fad081a6cb7c7a91cf0123a300d30a4dc
- NativeApp.java.void drainQueuedPull() sha256=b220eaa1bda7da8a9306f5862b51d6496727c27372885fb62ce2f8b46dd9bf25
- NativeApp.java.void resetPull() sha256=96da19fa8ec46316da4834d6aa7507cfab2cb707694965e383ca844c85ef5b68
- NativeApp.java.void refilterHome() sha256=976b48514131ea2d58c48804a20c9f5c3ee52b1b9beed93ad1d8e3046512268b
- NativeApp.java.void merge(JSONArray rows) sha256=f4e01160228f32566040e855356b9af5b816dfaac3623de6ef1684105d9e56f8
- NativeApp.java.boolean allowsRefreshCard(JSONObject row) sha256=dcddba6c9241904b61e930376b82b79d626516879713e44bf27bad836788b87e
- NativeApp.java.void applyColumns( sha256=7616ad46c9015ef8ae7ed96d2963ce99061701248e8ac179d899293db17b8141
- NativeApp.java.void finishMore() sha256=af51216b597aa6254b2d51fc1b55d32111daafc028788947b82f1f9d4306b6ab
- NativeApp.java.void accept(JSONObject d) sha256=769dc4ffb9c2d20b3ee2e841bb52ff3e1bd9da1f336d91cc3af14173b603a203
- OfficialSource.java.void navigate(String url) sha256=b55a2b099ac5a4f9cd24ab7cb57e65e41414c713ccc4ac58e62fef4823d133c1
- OfficialSource.java.void reloadFeed(String address) sha256=977c48103825b92c46ef3c5bc259cddb515450961398a21bf205d670589fc731
- OfficialSource.java.void refresh() sha256=868520acc19f32e75311d4bee77648b65ea23eee036648d8ce996dbc253b4474
- OfficialSource.java.void bind(String kind,Consumer<JSONObject> callback) sha256=058c2e08b061ea2cbd63bce732904c50489a023939ac6d96dc3e7c99587b7fd0
- OfficialSource.java.void schedule(long delay) sha256=5466988e4a4420bc2feb12abf09d4c201623b214af7e9faaf8bb73f5230203ef
- p.bin sha256=65cd959d8ab3a677bf6f058d39323d8a4a522a31830e89f4b76f2bcb70f0ad5f
- compat-feed.js sha256=bd279192a25f8d3a2f2b74c12be949aba2f5eff99f89c1d5010c014bb5daa094
- PagingFooter.java byte identical
- PageLayout.java byte identical
- NativeImages.java byte identical
- MineCache.java byte identical
- StartThumbs.java byte identical
- StartupIdentity.java byte identical
- BarScrollIntent.java byte identical
