package org.telegram.ui.Components;

import org.telegram.messenger.MediaController;
import org.telegram.messenger.UserConfig;

/**
 * Compatibility shim for the 13.1.x {@code PipRoundVideoView} singleton.
 *
 * <p>13.4 replaced it with {@link RoundVideoPip} driven by
 * {@link org.telegram.utils.pip.PipCoordinator}; the round-video window itself is still owned by
 * {@link MediaController}, so this class forwards to it instead of reporting "no pip".
 */
public final class PipRoundVideoView {

    private static final PipRoundVideoView INSTANCE = new PipRoundVideoView();

    private PipRoundVideoView() {
    }

    /** @return non-null while the round-video picture-in-picture window is on screen. */
    public static PipRoundVideoView getInstance() {
        return MediaController.getInstance(UserConfig.selectedAccount).isPiPShown() ? INSTANCE : null;
    }

    /** Shows or temporarily hides the round-video window. */
    public void showTemporary(boolean show) {
        MediaController.getInstance(UserConfig.selectedAccount).setRoundPipHidden(!show);
    }

    public void close() {
        MediaController.getInstance(UserConfig.selectedAccount).setRoundPipHidden(true);
    }
}
