package com.codex.xhsweb;

import java.util.*;

public final class NoteToolOrder297Test {
    public static void main(String[] args) {
        if (!Arrays.equals(NoteToolOrder.defaults(), new int[]{0,1,2,3,4,5,9,6,7,8}))
            throw new AssertionError("new install or restore-default");
        List<Integer> order = new ArrayList<>(Arrays.asList(8,7,4,6,0,1,3,5,2,9));
        Set<Integer> hidden = new HashSet<>(Arrays.asList(4,7,8));
        NoteToolOrder.migrate(order);
        if (!order.equals(Arrays.asList(8,7,4,9,6,0,1,3,5,2))) throw new AssertionError("custom order");
        NoteToolOrder.migrate(order);
        List<Integer> visible = new ArrayList<>(order); visible.removeAll(hidden);
        if (!visible.equals(Arrays.asList(9,6,0,1,3,5,2))) throw new AssertionError("visibility/idempotence");
        System.out.println("PASS fresh, restore, migration with hidden entries, repeat migration");
    }
}
