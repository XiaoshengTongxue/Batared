package com.codex.xhsweb;

/** One signed distance signal. Minor reversals undo travel instead of counting twice. */
final class BarScrollIntent {
    private int travel;
    void reset(){ travel=0; }
    // -1 hides, +1 shows. The caller supplies RecyclerView's consumed (not requested) dy.
    int step(int dy, boolean hidden, boolean canUp, boolean canDown, int hideAt, int showAt) {
        if (!canUp) { reset(); return hidden ? 1 : 0; }
        if (dy==0) return 0;
        if (!hidden && !canDown) { reset(); return 0; }
        int limit=hidden?showAt:hideAt;
        long distance=(long)travel+(hidden?-(long)dy:(long)dy);
        travel=(int)Math.min(limit,Math.max(0L,distance));
        if (travel<limit) return 0;
        reset();return hidden?1:-1;
    }
}