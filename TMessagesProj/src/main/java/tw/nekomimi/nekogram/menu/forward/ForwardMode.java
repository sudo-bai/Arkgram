package tw.nekomimi.nekogram.menu.forward;

import org.telegram.messenger.ChatObject;
import org.telegram.tgnet.TLRPC;

/** Routing for the primary forward action. The optional no-quote menu is independent. */
public enum ForwardMode {
    NORMAL, COPY, RESTRICTED;

    public static ForwardMode forSelection(TLRPC.Chat chat, boolean peerRestricted,
                                           boolean messageRestricted, boolean canSendAsCopy) {
        if (!peerRestricted) {
            return messageRestricted ? RESTRICTED : NORMAL;
        }
        if (canSendAsCopy && chat != null && !ChatObject.isChannelAndNotMegaGroup(chat)
                && !ChatObject.isMonoForum(chat)) {
            return COPY;
        }
        return RESTRICTED;
    }
}
