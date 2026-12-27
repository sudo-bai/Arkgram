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
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ChatActivity;

import java.util.ArrayList;
import java.util.List;

public class MessageCopyTest {
    private static class CopyHelper extends MessageHelper {
        final ArrayList<MessageObject> copies = new ArrayList<>();
        final ArrayList<MessageObject> cached = new ArrayList<>();
        final ArrayList<MessageObject> downloads = new ArrayList<>();
        Runnable afterDownload;
        MessageObject rejected;
        boolean downloadFailed;

        CopyHelper() {
            super(0);
        }

        @Override
        String getCopyFilePath(MessageObject message) {
            return cached.contains(message) ? "cached.jpg" : null;
        }

        @Override
        void downloadCopyMedia(BaseFragment fragment, List<MessageObject> missing, Runnable onReady) {
            downloads.addAll(missing);
            afterDownload = onReady;
        }

        @Override
        void showCopyDownloadError(BaseFragment fragment) {
            downloadFailed = true;
        }

        @Override
        public boolean sendMessageAsCopy(MessageObject message, MessageObject.GroupedMessages group,
                long dialogId, MessageObject replyTo, MessageObject top, ChatActivity.ReplyQuote quote,
                boolean notify, int date, int mode, String shortcut, int shortcutId, long stars,
                long forumPeer, MessageSuggestionParams suggestion) {
            if (message == rejected) {
                return false;
            }
            copies.add(message);
            return true;
        }
    }

    private static MessageObject photo(String caption) {
        TLRPC.TL_message owner = new TLRPC.TL_message();
        owner.message = caption;
        owner.media = new TLRPC.TL_messageMediaPhoto();
        owner.media.photo = new TLRPC.TL_photo();
        MessageObject message = new MessageObject(0, owner, caption, "", "", false, false, true, false);
        message.type = MessageObject.TYPE_PHOTO;
        message.caption = caption;
        return message;
    }

    @Test
    public void uncachedPhotoDefersTheWholeForwardUntilDownloaded() {
        CopyHelper helper = new CopyHelper();
        MessageObject first = photo("already cached");
        MessageObject second = photo("caption");
        List<MessageObject> messages = List.of(first, second);
        helper.cached.add(first);
        ArrayList<MessageObject> forwarded = new ArrayList<>();
        Runnable send = () -> forwarded.addAll(messages);
        assertFalse(helper.ensureCopyMedia(null, messages, send));
        assertTrue(forwarded.isEmpty());
        assertEquals(List.of(second), helper.downloads);

        helper.cached.add(second);
        helper.afterDownload.run();
        assertEquals(messages, forwarded);
        assertEquals("caption", forwarded.get(1).caption);
        assertTrue(helper.ensureCopyMedia(null, messages, send));
        assertEquals(List.of(second), helper.downloads);
        assertEquals(2, forwarded.size());
    }

    @Test
    public void missingPhotoBlocksEarlierTextBeforeAnyPartIsSent() {
        CopyHelper helper = new CopyHelper();
        ArrayList<MessageObject> messages = new ArrayList<>(List.of(link(null), photo("caption")));
        assertFalse(helper.sendMessagesAsCopy(messages, 1, null, null, null, true, 0, 0, null, 0, 0, 0, null));
        assertTrue(helper.copies.isEmpty());
    }

    @Test
    public void downloadCompletionWithoutTheFileDoesNotResumeOrRetry() {
        CopyHelper helper = new CopyHelper();
        MessageObject message = photo("missing");
        assertFalse(helper.ensureCopyMedia(null, List.of(message), () -> helper.copies.add(message)));
        helper.afterDownload.run();
        assertTrue(helper.copies.isEmpty());
        assertTrue(helper.downloadFailed);
        assertEquals(List.of(message), helper.downloads);
    }

    @Test
    public void documentsRequireALocalFileButStickersDoNot() {
        CopyHelper helper = new CopyHelper();
        MessageObject document = link(null);
        document.type = MessageObject.TYPE_FILE;
        document.messageOwner.media = new TLRPC.TL_messageMediaDocument();
        document.messageOwner.media.document = new TLRPC.TL_document();
        MessageObject sticker = link(null);
        sticker.type = MessageObject.TYPE_STICKER;
        sticker.messageOwner.media = new TLRPC.TL_messageMediaDocument();
        sticker.messageOwner.media.document = new TLRPC.TL_document();
        assertFalse(helper.ensureCopyMedia(null, List.of(document, sticker), () -> {}));
        assertEquals(List.of(document), helper.downloads);
    }

    @Test
    public void aRejectedCopyCannotReportSuccessForTheWholeSelection() {
        CopyHelper helper = new CopyHelper();
        MessageObject first = link(null);
        helper.rejected = link(null);
        ArrayList<MessageObject> messages = new ArrayList<>(List.of(first, helper.rejected));
        assertFalse(helper.sendMessagesAsCopy(messages, 1, null, null, null, true, 0, 0, null, 0, 0, 0, null));
        assertEquals(List.of(first), helper.copies);
    }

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
        CopyHelper helper = new CopyHelper();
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

        assertTrue(helper.ensureCopyMedia(null, messages, () -> {}));
        assertTrue(helper.downloads.isEmpty());
        assertTrue(helper.sendMessagesAsCopy(messages, 1, null, null, null, true, 0, 0, null, 0, 0, 0, null));
        assertEquals(messages, helper.copies);
    }
}
