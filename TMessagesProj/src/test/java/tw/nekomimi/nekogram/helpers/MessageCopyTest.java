package tw.nekomimi.nekogram.helpers;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import org.junit.Test;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.MessageSuggestionParams;
import org.telegram.messenger.SendMessagesHelper;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ChatActivity;

import java.util.ArrayList;

public class MessageCopyTest {
    private static MessageObject link(TLRPC.WebPage page) {
        TLRPC.TL_message owner = new TLRPC.TL_message();
        owner.message = "Read https://example.org/article";
        if (page != null) {
            owner.media = new TLRPC.TL_messageMediaWebPage();
            owner.media.webpage = page;
        }
        MessageObject message = new MessageObject(0, owner, owner.message, "", "", false, false, true, false);
        message.type = MessageObject.TYPE_TEXT;
        return message;
    }

    @Test
    public void textCopyKeepsTheSelectedPreviewAndLinkFormatting() {
        TLRPC.WebPage page = new TLRPC.TL_webPage();
        page.url = "https://example.org/article";
        page.photo = new TLRPC.TL_photo();
        MessageObject message = link(page);
        message.messageOwner.invert_media = true;
        message.messageOwner.media.force_small_media = true;
        TLRPC.MessageEntity url = new TLRPC.TL_messageEntityUrl();
        url.offset = 5;
        url.length = page.url.length();
        message.messageOwner.entities.add(url);

        SendMessagesHelper.SendMessageParams params = MessageHelper.createTextCopyParams(message,
                message.messageOwner.message, 1, null, null, true, 0, true);
        assertEquals("Read https://example.org/article", params.message);
        assertEquals(message.messageOwner.entities, params.entities);
        assertSame(page, params.webPage);
        assertSame(page, params.mediaWebPage.webpage);
        assertTrue(params.mediaWebPage.force_small_media);
        assertTrue(params.invert_media);
        assertNull(params.photo);
        assertNull(params.document);
    }

    @Test
    public void textCopyDoesNotAddAnAbsentPreview() {
        MessageObject message = link(null);
        SendMessagesHelper.SendMessageParams params = MessageHelper.createTextCopyParams(message,
                message.messageOwner.message, 1, null, null, true, 0, true);
        assertFalse(params.searchLinks);
        assertNull(params.webPage);
        assertNull(params.mediaWebPage);
    }

    @Test
    public void pendingPreviewCanResolveWithoutAnExplicitMediaUrl() {
        MessageObject message = link(new TLRPC.TL_webPagePending());
        SendMessagesHelper.SendMessageParams params = MessageHelper.createTextCopyParams(message,
                message.messageOwner.message, 1, null, null, true, 0, true);
        assertTrue(params.searchLinks);
        assertNull(params.mediaWebPage);
    }

    @Test
    public void chatWithoutEmbedPermissionGetsOnlyTheLinkText() {
        TLRPC.WebPage page = new TLRPC.TL_webPage();
        page.url = "https://example.org/article";
        MessageObject message = link(page);
        SendMessagesHelper.SendMessageParams params = MessageHelper.createTextCopyParams(message,
                message.messageOwner.message, -1, null, null, true, 0, false);
        assertEquals(message.messageOwner.message, params.message);
        assertFalse(params.searchLinks);
        assertNull(params.webPage);
        assertNull(params.mediaWebPage);
    }

    @Test
    public void previewAttachmentsNeverRequireDownloadsOrJoinMediaGroups() {
        ArrayList<MessageObject> copies = new ArrayList<>();
        MessageHelper helper = new MessageHelper(0) {
            @Override
            public boolean sendMessageAsCopy(MessageObject message, MessageObject.GroupedMessages group,
                    long dialogId, MessageObject replyTo, MessageObject top, ChatActivity.ReplyQuote quote,
                    boolean notify, int date, int mode, String shortcut, int shortcutId, long stars,
                    long forumPeer, MessageSuggestionParams suggestion) {
                copies.add(message);
                return true;
            }
        };
        TLRPC.WebPage photo = new TLRPC.TL_webPage();
        photo.photo = new TLRPC.TL_photo();
        TLRPC.WebPage video = new TLRPC.TL_webPage();
        video.document = new TLRPC.TL_document();
        video.document.mime_type = "video/mp4";
        video.document.attributes.add(new TLRPC.TL_documentAttributeVideo());
        TLRPC.WebPage file = new TLRPC.TL_webPage();
        file.document = new TLRPC.TL_document();
        ArrayList<MessageObject> messages = new ArrayList<>();
        messages.add(link(photo));
        messages.add(link(null));
        messages.add(link(video));
        messages.add(link(file));

        assertTrue(helper.sendMessagesAsCopy(messages, 1, null, null, null, true, 0, 0, null, 0, 0, 0, null));
        assertEquals(messages, copies);
    }
}
