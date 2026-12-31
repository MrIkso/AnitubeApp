package com.mrikso.anitube.app.parser;

import com.google.common.base.Strings;
import com.mrikso.anitube.app.model.NotificationModel;

import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;

import java.util.ArrayList;
import java.util.List;

public class AllNotificationsParser {

    public static class AllNotificationsResult {
        public final List<NotificationModel> notifications;
        public final boolean hasNextPage;

        public AllNotificationsResult(List<NotificationModel> notifications, boolean hasNextPage) {
            this.notifications = notifications;
            this.hasNextPage = hasNextPage;
        }
    }

    public AllNotificationsResult parse(Document doc) {
        List<NotificationModel> list = new ArrayList<>();
        if (doc == null)
            return new AllNotificationsResult(list, false);

        Elements items = doc.select(".notification, .ntf-item");
        for (Element item : items) {
            String id = item.attr("data-notifid");
            if (id.isEmpty()) {
                String itemId = item.attr("id");
                if (itemId != null && itemId.contains("-")) {
                    id = itemId.substring(itemId.lastIndexOf("-") + 1);
                }
            }

            boolean isRead = !item.hasClass("unread");

            Element titleElem = item.selectFirst(".ntf-title a, .ntf-title");
            Element textElem = item.selectFirst(".ntf-text");
            Element timeElem = item.selectFirst(".ntf-time");
            Element imgElem = item.selectFirst("img");
            Element linkElem = item.selectFirst(".ntf-title a, a[href]");

            String title = titleElem != null ? titleElem.text().trim() : "";
            String message = textElem != null ? textElem.text().trim() : item.text().trim();
            String date = timeElem != null ? timeElem.text().trim() : "";
            String targetUrl = linkElem != null ? linkElem.attr("href") : "";
            String avatarUrl = imgElem != null ? imgElem.attr("src") : "";

            if (Strings.isNullOrEmpty(title) && linkElem != null) {
                title = linkElem.text().trim();
            }

            if (!title.isEmpty() || !message.isEmpty()) {
                list.add(new NotificationModel(id, title, message, date, targetUrl, avatarUrl, isRead));
            }
        }

        boolean hasNextPage = false;
        Elements pageLinks = doc.select(".anime-pagination a, .navigation a");
        for (Element link : pageLinks) {
            String text = link.text();
            if (text.contains("Наступна") || text.contains("2") || link.attr("href").contains("/page/")) {
                // Check if it's actually a next page link
                if (text.contains("Наступна") || !text.matches("\\d+")) {
                    hasNextPage = true;
                    break;
                }
            }
        }

        return new AllNotificationsResult(list, hasNextPage);
    }
}
