package com.codex.xhsweb;

import android.graphics.Canvas;
import android.view.View;

/** One live scene below chrome, either native page children or the actual embedded inbox. */
interface GlassScene {
    View surface();
    boolean hasScene();
    Object sceneNode();
    int paperArgb();
    void paintPageBackground(Canvas canvas);
    void paintSoftwareBody(Canvas canvas);
    void setSamplingDemand(boolean demand);
}
