package com.mrikso.anitube.app.parser;

import com.google.common.base.Strings;
import com.mrikso.anitube.app.model.NotificationModel;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;

import java.util.ArrayList;
import java.util.List;

public class NotificationsParser {

    public List<NotificationModel> parseNotifications(String html) {
        List<NotificationModel> list = new ArrayList<>();
        if (Strings.isNullOrEmpty(html)) {
            return list;
        }

        Document doc = Jsoup.parse(html);
        Elements items = doc.select(".notification, [data-notifid], .ntf-item, .alert-item");
        if (items.isEmpty()) {
            items = doc.select("li, div.item");
        }

        for (Element item : items) {
            String id = item.attr("data-notifid");
            if (Strings.isNullOrEmpty(id)) {
                String itemId = item.attr("id");
                if (!Strings.isNullOrEmpty(itemId) && itemId.contains("-")) {
                    id = itemId.substring(itemId.lastIndexOf("-") + 1);
                }
            }

            boolean isRead = item.selectFirst(".ntf-btn--read") == null;

            Element titleElem = item.selectFirst(".ntf-title, .title, strong, b");
            Element messageElem = item.selectFirst(".ntf-text, .text, .content, p, span.ntf-msg");
            Element dateElem = item.selectFirst(".ntf-date, .date, time, .time, small");
            Element linkElem = item.selectFirst("a[href]");
            Element imgElem = item.selectFirst("img");

            String title = titleElem != null ? titleElem.text().trim() : "";
            String message = messageElem != null ? messageElem.text().trim() : item.text().trim();
            String date = dateElem != null ? dateElem.text().trim() : "";
            String targetUrl = linkElem != null ? linkElem.attr("href") : "";
            String avatarUrl = imgElem != null ? imgElem.attr("src") : "";

            if (Strings.isNullOrEmpty(title) && linkElem != null) {
                title = linkElem.text().trim();
            }

            if (!Strings.isNullOrEmpty(title) || !Strings.isNullOrEmpty(message)) {
                list.add(new NotificationModel(id, title, message, date, targetUrl, avatarUrl, isRead));
            }
        }

        return list;
    }
}
