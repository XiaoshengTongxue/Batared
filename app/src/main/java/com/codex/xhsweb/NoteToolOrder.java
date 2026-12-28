package com.codex.xhsweb;

import java.util.List;

/** Note tool IDs are preferences keys as well as action indices; never renumber them. */
final class NoteToolOrder {
    static final int ALL_PHOTOS = 6;
    static final int CURRENT_PHOTO = 9;
    private NoteToolOrder() {}

    static int[] defaults() {
        return new int[]{0, 1, 2, 3, 4, 5, CURRENT_PHOTO, ALL_PHOTOS, 7, 8};
    }

    /** Called once after loading a v296 or older user's saved order. */
    static void migrate(List<Integer> order) {
        if (!order.contains(CURRENT_PHOTO) || !order.contains(ALL_PHOTOS)) return;
        order.remove(Integer.valueOf(CURRENT_PHOTO));
        order.add(order.indexOf(ALL_PHOTOS), CURRENT_PHOTO);
    }
}
