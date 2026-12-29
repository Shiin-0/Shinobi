package com.hamzazengin.shinobi.client.gui.tree;

/**
 * Pure, headless-testable camera/viewport math for {@code JutsuTab}'s visual Jutsu Tree.
 * Supports cursor-anchored multiplicative scroll zoom ({@code 50%..165%}), free 2D pan with
 * edge breathing room, and click-vs-drag disambiguation.
 */
public final class JutsuTreeViewport {

    public static final float MIN_ZOOM = 0.35F;
    public static final float MAX_ZOOM = 1.65F;
    public static final float ZOOM_STEP = 1.12F;
    public static final double DRAG_THRESHOLD_PX = 5.0D;
    public static final double PAN_MARGIN_PX = 60.0D;

    private double panX = 0.0D;
    private double panY = 0.0D;
    private float zoom = 1.0F;

    private boolean pointerDown = false;
    private int pointerButton = -1;
    private double downX = 0.0D;
    private double downY = 0.0D;
    private double lastX = 0.0D;
    private double lastY = 0.0D;
    private boolean didDrag = false;

    public double getPanX() {
        return this.panX;
    }

    public double getPanY() {
        return this.panY;
    }

    public float getZoom() {
        return this.zoom;
    }

    public int getZoomPercent() {
        return Math.round(this.zoom * 100.0F);
    }

    public boolean isPointerDown() {
        return this.pointerDown;
    }

    public int getPointerButton() {
        return this.pointerButton;
    }

    public boolean didDrag() {
        return this.didDrag;
    }

    public double screenToCanvasX(double screenX, int viewX) {
        return (screenX - viewX) / this.zoom + this.panX;
    }

    public double screenToCanvasY(double screenY, int viewY) {
        return (screenY - viewY) / this.zoom + this.panY;
    }

    public double canvasToScreenX(double canvasX, int viewX) {
        return viewX + (canvasX - this.panX) * this.zoom;
    }

    public double canvasToScreenY(double canvasY, int viewY) {
        return viewY + (canvasY - this.panY) * this.zoom;
    }

    public static float clampZoom(float rawZoom) {
        if (!Float.isFinite(rawZoom)) {
            return 1.0F;
        }
        return Math.max(MIN_ZOOM, Math.min(MAX_ZOOM, rawZoom));
    }

    public void zoomAt(double mouseX, double mouseY, double scrollDelta,
                       int viewX, int viewY, int viewW, int viewH,
                       int contentW, int contentH) {
        if (Math.abs(scrollDelta) < 1e-6D) {
            return;
        }
        double anchorCanvasX = screenToCanvasX(mouseX, viewX);
        double anchorCanvasY = screenToCanvasY(mouseY, viewY);

        float factor = scrollDelta > 0.0D ? ZOOM_STEP : (1.0F / ZOOM_STEP);
        float nextZoom = clampZoom(this.zoom * factor);
        if (Math.abs(nextZoom - this.zoom) < 1e-5F) {
            return;
        }
        this.zoom = nextZoom;
        this.panX = anchorCanvasX - (mouseX - viewX) / this.zoom;
        this.panY = anchorCanvasY - (mouseY - viewY) / this.zoom;
        clampPan(viewW, viewH, contentW, contentH);
    }

    public void zoomByCenter(double scrollDelta,
                             int viewX, int viewY, int viewW, int viewH,
                             int contentW, int contentH) {
        zoomAt(viewX + viewW * 0.5D, viewY + viewH * 0.5D, scrollDelta,
                viewX, viewY, viewW, viewH, contentW, contentH);
    }

    public void clampPan(int viewW, int viewH, int contentW, int contentH) {
        double visibleW = Math.max(1.0D, viewW) / this.zoom;
        double visibleH = Math.max(1.0D, viewH) / this.zoom;
        double marginX = Math.max(PAN_MARGIN_PX, visibleW * 0.5D);
        double marginY = Math.max(PAN_MARGIN_PX, visibleH * 0.5D);
        double minX = -marginX;
        double minY = -marginY;
        double maxX = Math.max(minX, contentW - visibleW + marginX);
        double maxY = Math.max(minY, contentH - visibleH + marginY);
        this.panX = Math.max(minX, Math.min(maxX, this.panX));
        this.panY = Math.max(minY, Math.min(maxY, this.panY));
    }

    public void resetView(int viewW, int viewH, int contentW, int contentH) {
        this.zoom = 1.0F;
        this.panX = 0.0D;
        this.panY = 0.0D;
        cancelPointer();
        clampPan(viewW, viewH, contentW, contentH);
    }

    public void beginPointer(double mouseX, double mouseY) {
        beginPointer(mouseX, mouseY, 0);
    }

    public void beginPointer(double mouseX, double mouseY, int button) {
        this.pointerDown = true;
        this.pointerButton = button;
        this.downX = mouseX;
        this.downY = mouseY;
        this.lastX = mouseX;
        this.lastY = mouseY;
        // Middle-click (button 2) immediately engages free 2D pan without threshold.
        this.didDrag = (button == 2);
    }

    public boolean dragPointer(double mouseX, double mouseY, double dragX, double dragY,
                               int viewW, int viewH, int contentW, int contentH) {
        if (!this.pointerDown) {
            return false;
        }
        double totalDx = mouseX - this.downX;
        double totalDy = mouseY - this.downY;
        boolean crossedThreshold = false;
        if (!this.didDrag && (totalDx * totalDx + totalDy * totalDy) >= DRAG_THRESHOLD_PX * DRAG_THRESHOLD_PX) {
            this.didDrag = true;
            crossedThreshold = true;
        }
        if (this.didDrag) {
            double stepX;
            double stepY;
            if (crossedThreshold) {
                stepX = totalDx;
                stepY = totalDy;
            } else {
                stepX = mouseX - this.lastX;
                stepY = mouseY - this.lastY;
                if (Math.abs(stepX) < 1e-6D && Math.abs(stepY) < 1e-6D) {
                    stepX = dragX;
                    stepY = dragY;
                }
            }
            this.panX -= stepX / this.zoom;
            this.panY -= stepY / this.zoom;
            clampPan(viewW, viewH, contentW, contentH);
        }
        this.lastX = mouseX;
        this.lastY = mouseY;
        return this.didDrag;
    }

    /**
     * Cancels any active pointer gesture (e.g. when closing the screen or switching tabs).
     */
    public void cancelPointer() {
        this.pointerDown = false;
        this.pointerButton = -1;
        this.didDrag = false;
    }

    /**
     * Ends a pointer gesture and returns {@code true} if it was a drag (suppress click selection),
     * or {@code false} if it was a short click.
     */
    public boolean endPointer() {
        boolean wasDrag = this.didDrag;
        this.pointerDown = false;
        this.pointerButton = -1;
        this.didDrag = false;
        return wasDrag;
    }
}
