package tw.nekomimi.nekogram.menu.forward;

import static org.junit.Assert.assertEquals;

import org.junit.Test;
import org.telegram.messenger.MessageObject;
import org.telegram.tgnet.TLRPC;

import java.util.ArrayList;

import tw.nekomimi.nekogram.helpers.MessageHelper;

public class ForwardModeTest {
    private static MessageObject message(int type, TLRPC.MessageMedia media) {
        TLRPC.TL_message owner = new TLRPC.TL_message();
        owner.media = media;
        owner.message = "test";
        MessageObject message = new MessageObject(0, owner, owner.message, "", "", false, false, true, false);
        message.type = type;
        return message;
    }

    @Test
    public void groupRestrictionSwitchesPrimaryActionToCopy() {
        TLRPC.Chat group = new TLRPC.TL_chat();
        assertEquals(ForwardMode.COPY, ForwardMode.forSelection(group, true, false, true));
        TLRPC.Chat supergroup = new TLRPC.TL_channel();
        supergroup.megagroup = true;
        assertEquals(ForwardMode.COPY, ForwardMode.forSelection(supergroup, true, true, true));
    }

    @Test
    public void mixedSelectionRequiresEveryMessageToSupportCopy() {
        TLRPC.Chat group = new TLRPC.TL_chat();
        MessageHelper helper = new MessageHelper(0);
        ArrayList<MessageObject> selection = new ArrayList<>();
        TLRPC.TL_messageMediaDocument sticker = new TLRPC.TL_messageMediaDocument();
        sticker.document = new TLRPC.TL_document();
        selection.add(message(MessageObject.TYPE_STICKER, sticker));
        assertEquals(ForwardMode.COPY, ForwardMode.forSelection(group, true, false, helper.canSendMessagesAsCopy(selection)));
        selection.add(message(MessageObject.TYPE_TEXT, null));
        selection.add(message(MessageObject.TYPE_ANIMATED_STICKER, sticker));
        selection.add(message(MessageObject.TYPE_PHOTO, new TLRPC.TL_messageMediaPhoto()));
        assertEquals(ForwardMode.COPY, ForwardMode.forSelection(group, true, false, helper.canSendMessagesAsCopy(selection)));
        MessageObject poll = message(MessageObject.TYPE_POLL, new TLRPC.TL_messageMediaPoll());
        selection.add(poll);
        assertEquals(ForwardMode.RESTRICTED, ForwardMode.forSelection(group, true, false, helper.canSendMessagesAsCopy(selection)));
        selection.remove(poll);
        assertEquals(ForwardMode.COPY, ForwardMode.forSelection(group, true, false, helper.canSendMessagesAsCopy(selection)));
    }

    @Test
    public void ordinaryGroupKeepsNormalForwardingAndMessageLevelRestrictions() {
        TLRPC.Chat group = new TLRPC.TL_chat();
        assertEquals(ForwardMode.NORMAL, ForwardMode.forSelection(group, false, false, false));
        assertEquals(ForwardMode.RESTRICTED, ForwardMode.forSelection(group, false, true, true));
    }

    @Test
    public void privateAndBroadcastChatsNeverAutoSwitch() {
        assertEquals(ForwardMode.RESTRICTED, ForwardMode.forSelection(null, true, false, true));
        assertEquals(ForwardMode.NORMAL, ForwardMode.forSelection(null, false, false, false));
        TLRPC.Chat channel = new TLRPC.TL_channel();
        assertEquals(ForwardMode.RESTRICTED, ForwardMode.forSelection(channel, true, false, true));
        channel.megagroup = true;
        channel.monoforum = true;
        assertEquals(ForwardMode.RESTRICTED, ForwardMode.forSelection(channel, true, false, true));
    }
}
