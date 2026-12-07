package org.telegram.ui.Components;

/**
 * Compatibility shim for the 13.1.x {@code PipRoundVideoView} singleton, which was removed in 13.4
 * in favour of {@link org.telegram.ui.Components.RoundVideoPip} + {@link org.telegram.utils.pip.PipCoordinator}.
 *
 * <p>Only the surface still referenced by the pinned local screens is provided. {@link #getInstance()}
 * intentionally reports "no round-video pip" so that callers take the inactive branch instead of
 * touching the new pipeline with a half-ported state.
 */
public final class PipRoundVideoView {

    private static final PipRoundVideoView NONE = null;

    private PipRoundVideoView() {
    }

    public static PipRoundVideoView getInstance() {
        return NONE;
    }

    public void showTemporary(boolean show) {
    }

    public void close() {
    }
}
