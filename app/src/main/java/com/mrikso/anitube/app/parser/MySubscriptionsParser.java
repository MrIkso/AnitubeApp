package com.mrikso.anitube.app.parser;

import com.mrikso.anitube.app.model.subscription.SubscriptionBadge;
import com.mrikso.anitube.app.model.subscription.SubscriptionModel;
import com.mrikso.anitube.app.utils.ParserUtils;

import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class MySubscriptionsParser {

    public List<SubscriptionModel> parseSubscriptions(Document doc) {
        List<SubscriptionModel> list = new ArrayList<>();
        if (doc == null)
            return list;

        Elements rows = doc.select(".subscription-row");
        for (Element row : rows) {
            String rowId = row.attr("id"); // e.g. "subscription-row-6124"
            int newsId = 0;
            if (rowId.contains("-")) {
                try {
                    newsId = Integer.parseInt(rowId.substring(rowId.lastIndexOf("-") + 1));
                } catch (Exception ignored) {
                }
            }

            Element posterImg = row.selectFirst(".subscription-poster");
            String posterUrl = posterImg != null ? posterImg.attr("src") : "";

            Element titleLink = row.selectFirst(".subscription-title");
            String title = titleLink != null ? titleLink.text().trim() : "";
            String url = titleLink != null ? titleLink.attr("href") : "";
            if (newsId == 0 && !url.isEmpty()) {
                newsId = ParserUtils.getAnimeId(url);
            }

            Elements badgeElements = row.select(".subscription-badge");
            List<SubscriptionBadge> badges = new ArrayList<>();
            for (Element badge : badgeElements) {
                String onclick = badge.attr("onclick");
                String team = "*";
                String type = "*";

                Pattern pattern = Pattern.compile("unsubscribeFromList\\((\\d+),\\s*'([^']+)'\\s*,\\s*'([^']+)'");
                Matcher matcher = pattern.matcher(onclick);
                if (matcher.find()) {
                    team = matcher.group(2);
                    type = matcher.group(3);
                } else {
                    Pattern patternAlt = Pattern.compile("unsubscribeFromList\\((\\d+),\\s*([^,]+),\\s*([^,]+)");
                    Matcher matcherAlt = patternAlt.matcher(onclick);
                    if (matcherAlt.find()) {
                        String t1 = matcherAlt.group(2).trim().replace("'", "").replace("\"", "");
                        String t2 = matcherAlt.group(3).trim().replace("'", "").replace("\"", "");
                        if (!t1.isEmpty())
                            team = t1;
                        if (!t2.isEmpty())
                            type = t2;
                    }
                }

                String label = badge.text().replace("×", "").trim();
                badges.add(new SubscriptionBadge(team, type, label));
            }

            if (!title.isEmpty() || newsId > 0) {
                list.add(new SubscriptionModel(newsId, title, url, posterUrl, badges));
            }
        }

        return list;
    }
}
