package com.mrikso.anitube.app.parser;

import com.google.common.base.Strings;
import com.mrikso.anitube.app.model.BaseAnimeModel;
import com.mrikso.anitube.app.model.ProfileListStatus;
import com.mrikso.anitube.app.model.UserProfileModel;
import com.mrikso.anitube.app.utils.ParserUtils;

import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.nodes.Node;
import org.jsoup.nodes.TextNode;
import org.jsoup.select.Elements;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class UserProfileParser {

    private static final String[] LIST_ORDER = {
            ProfileListStatus.TYPE_WATCH,
            ProfileListStatus.TYPE_WILL,
            ProfileListStatus.TYPE_SEEN,
            ProfileListStatus.TYPE_PONED,
            ProfileListStatus.TYPE_ABAND
    };


    private static final Map<String, String> LIST_TYPE_BY_SUFFIX = new HashMap<>();

    static {
        LIST_TYPE_BY_SUFFIX.put("2", ProfileListStatus.TYPE_WILL);
        LIST_TYPE_BY_SUFFIX.put("3", ProfileListStatus.TYPE_WATCH);
        LIST_TYPE_BY_SUFFIX.put("4", ProfileListStatus.TYPE_SEEN);
        LIST_TYPE_BY_SUFFIX.put("5", ProfileListStatus.TYPE_PONED);
        LIST_TYPE_BY_SUFFIX.put("6", ProfileListStatus.TYPE_ABAND);
    }

    private static final Pattern LIST_CLASS_PATTERN = Pattern.compile("new-profile__watch-(?:type|bar)--(\\d+)");
    private static final Pattern FIRST_NUMBER_PATTERN = Pattern.compile("(\\d[\\d\\s\\u00A0]*)");
    private static final Pattern STYLE_WIDTH_PATTERN = Pattern.compile("width\\s*:\\s*([0-9]+(?:[.,][0-9]+)?)");

    private final Document doc;

    public UserProfileParser(Document doc) {
        this.doc = doc;
        HomePageParser.getInstance().parseUserData(doc);
    }

    public UserProfileModel getUserProfile() {
        UserProfileModel model = new UserProfileModel();
        Element container = doc.selectFirst("#dle-content");
        if (container == null) {
            container = doc.selectFirst("form#userinfo");
        }
        if (container == null) {
            container = doc.body();
        }
        if (container == null) {
            return model;
        }

        parseProfileBackground(container, model);
        parseUsername(container, model);

        Element userDetails = container.selectFirst("div.user_info");
        if (userDetails == null) {
            userDetails = container;
        }

        parseAvatarAndOnline(userDetails, model);
        parseUserInfo(userDetails, model);
        parseLinks(container, userDetails, model);
        parseLists(container, model);
        parseWatching(container, model);
        parseAchievements(container, userDetails, model);

        return model;
    }

    private void parseProfileBackground(Element container, UserProfileModel model) {
        Element box = container.selectFirst("div.lcol > div.box");
        String style = box != null ? box.attr("style") : "";
        if (Strings.isNullOrEmpty(style)) {
            // No custom background on the profile -> the UI shows the default gradient banner.
            model.setProfileBackground(null);
            return;
        }
        String bg = ParserUtils.getMatcherResult("background\\s*:\\s*url\\(['\"]?(.+?)['\"]?\\)", style, 1);
        model.setProfileBackground(Strings.isNullOrEmpty(bg) ? null : ParserUtils.normalizeUrl(bg.trim()));
    }

    private void parseUsername(Element container, UserProfileModel model) {
        Element name = container.selectFirst("h1 > span:not(.useredit)");
        if (name == null) {
            name = container.selectFirst("h1 span");
        }
        if (name != null) {
            model.setUsername(name.text().trim());
        }
    }

    private void parseAvatarAndOnline(Element userDetails, UserProfileModel model) {
        Element avatar = userDetails.selectFirst("div.avatar img");
        if (avatar != null) {
            model.setUserAvatarUrl(avatar.attr("src"));
        }

        Element online = userDetails.selectFirst("div.user_info_l span.blue a");
        if (online == null) {
            online = userDetails.selectFirst("div.user_info_l span a");
        }
        if (online != null) {
            model.setUserOnline(online.text().trim());
        }
    }

    private void parseUserInfo(Element userDetails, UserProfileModel model) {
        String group = valueAfter(findLabel(userDetails, "Група"));
        if (!Strings.isNullOrEmpty(group)) {
            model.setUserGroup(clean(group));
        }

        String name = valueAfter(findLabel(userDetails, "Ім'я"));
        if (!Strings.isNullOrEmpty(name)) {
            model.setName(clean(name));
        }

        String register = valueAfter(findLabel(userDetails, "Реєстрація"));
        if (!Strings.isNullOrEmpty(register)) {
            model.setUserRegisterData(clean(register));
        }

        String lastActivity = valueAfter(findLabel(userDetails, "Відвідини"));
        if (!Strings.isNullOrEmpty(lastActivity)) {
            model.setUserLastActivityData(clean(lastActivity));
        }

        String signature = valueAfter(findLabel(userDetails, "Підпис"));
        if (!Strings.isNullOrEmpty(signature)) {
            model.setUserStatus(clean(signature));
        }

        String info = valueAfter(findLabel(userDetails, "Про себе"));
        if (!Strings.isNullOrEmpty(info)) {
            model.setUserInfo(clean(info));
        }

        String city = valueAfter(findLabel(userDetails, "Рідне місто"));
        if (Strings.isNullOrEmpty(city)) {
            city = valueAfter(findLabel(userDetails, "Місто"));
        }
        if (!Strings.isNullOrEmpty(city)) {
            model.setUserCity(clean(city));
        }

        String comments = valueAfter(findLabel(userDetails, "Коментарів"));
        if (!Strings.isNullOrEmpty(comments)) {
            model.setUserCommentsCount(parseFirstInt(comments));
        }

        String rating = parseCommentsRating(userDetails);
        if (!Strings.isNullOrEmpty(rating)) {
            model.setUserCommentsRating(rating);
        }
    }

    private String parseCommentsRating(Element userDetails) {
        Element label = findLabel(userDetails, "Рейтинг коментарів");
        if (label == null) {
            return null;
        }
        Element next = label.nextElementSibling();
        if (next != null) {
            String rating = next.text().trim();
            if (rating.isEmpty()) {
                return null;
            }
            boolean positive = next.selectFirst(".ratingtypeplus") != null;
            if (positive && !rating.startsWith("+") && !rating.startsWith("-")) {
                rating = "+" + rating;
            }
            return rating;
        }
        String rating = valueAfter(label);
        return Strings.isNullOrEmpty(rating) ? null : clean(rating);
    }

    private void parseLinks(Element container, Element userDetails, UserProfileModel model) {
        Element comments = userDetails.selectFirst("a:contains(Останні коментарі)");
        if (comments == null) {
            comments = userDetails.selectFirst("a[href*=/comments/]");
        }
        if (comments != null && comments.hasAttr("href")) {
            model.setCommentsUrl(ParserUtils.normalizeUrl(comments.attr("href")));
        }

        Element pm = userDetails.selectFirst("div.user_info_l a[href*=/pm/]");
        if (pm == null) {
            pm = container.selectFirst("a[href*=/pm/]");
        }
        if (pm != null && pm.hasAttr("href")) {
            model.setPmUrl(ParserUtils.normalizeUrl(pm.attr("href")));
        }

        Element edit = container.selectFirst("h1 span.useredit a");
        if (edit == null) {
            edit = container.selectFirst("a[href*=/options/]");
        }
        if (edit != null && edit.hasAttr("href")) {
            model.setEditProfileUrl(ParserUtils.normalizeUrl(edit.attr("href")));
        }
    }

    private void parseLists(Element container, UserProfileModel model) {
        Map<String, Element> bars = new HashMap<>();
        for (Element bar : container.select(".new-profile__watch-bar > *")) {
            String key = listTypeFromClasses(bar);
            if (key != null) {
                bars.put(key, bar);
            }
        }

        Map<String, ProfileListStatus> parsed = new HashMap<>();
        for (Element link : container.select(".new-profile__watch-types a")) {
            String key = listTypeFromClasses(link);
            if (key == null) {
                continue;
            }
            Elements spans = link.select("span");
            String title = spans.isEmpty() ? link.text().trim() : spans.first().text().trim();
            if (title.isEmpty()) {
                title = link.text().trim();
            }
            int count = parseFirstInt(link.text());
            int percent = 0;
            Element bar = bars.get(key);
            if (bar != null) {
                percent = parseStyleWidthPercent(bar.attr("style"));
            }
            String url = link.hasAttr("href") ? ParserUtils.normalizeUrl(link.attr("href")) : null;
            parsed.put(key, new ProfileListStatus(key, title, count, percent, url));
        }

        List<ProfileListStatus> lists = new ArrayList<>();
        for (String key : LIST_ORDER) {
            ProfileListStatus status = parsed.get(key);
            if (status != null) {
                lists.add(status);
            }
        }
        model.setAnimeLists(lists);

    }

    private void parseWatching(Element container, UserProfileModel model) {
        Element watchBox = container.selectFirst(".up-watch");
        if (watchBox == null) {
            return;
        }
        List<BaseAnimeModel> watching = new ArrayList<>();
        for (Element item : watchBox.select(".up-watch-list li")) {
            Element titleLink = item.selectFirst(".text_content a");
            Element posterLink = item.selectFirst(".sl_poster a");
            Element img = item.selectFirst("img");

            String url = null;
            if (titleLink != null && titleLink.hasAttr("href")) {
                url = titleLink.attr("href");
            } else if (posterLink != null && posterLink.hasAttr("href")) {
                url = posterLink.attr("href");
            }
            if (Strings.isNullOrEmpty(url)) {
                continue;
            }

            String title = titleLink != null ? titleLink.text().trim() : "";
            if (title.isEmpty() && img != null) {
                title = img.attr("alt").trim();
            }

            String poster = "";
            if (img != null && img.hasAttr("src")) {
                poster = ParserUtils.normalizeUrl(img.attr("src"));
            }

            String animeUrl = ParserUtils.normalizeUrl(url);
            watching.add(new BaseAnimeModel(parseAnimeId(animeUrl), title, poster, animeUrl));
        }
        model.setWatchingAnime(watching);
    }

    private void parseAchievements(Element container, Element userDetails, UserProfileModel model) {
        String count = valueAfter(findLabel(userDetails, "Кількість досягнень"));
        int achievements = Strings.isNullOrEmpty(count) ? -1 : parseFirstInt(count);
        if (achievements < 0) {
            Element ownTab = container.selectFirst(".ach-tab[data-ach-tab=own] b");
            if (ownTab == null) {
                ownTab = container.selectFirst(".ach-tab[data-ach-tab=own]");
            }
            if (ownTab != null) {
                achievements = parseFirstInt(ownTab.text());
            }
        }
        model.setAchievementsCount(Math.max(achievements, 0));
    }

    private int parseAnimeId(String animeUrl) {
        try {
            return ParserUtils.getAnimeId(animeUrl);
        } catch (Exception e) {
            return 0;
        }
    }

    private String listTypeFromClasses(Element element) {
        Matcher matcher = LIST_CLASS_PATTERN.matcher(element.className());
        if (matcher.find()) {
            String suffix = matcher.group(1);
            if (LIST_TYPE_BY_SUFFIX.containsKey(suffix)) {
                return LIST_TYPE_BY_SUFFIX.get(suffix);
            }
        }
        return null;
    }

    private int parseStyleWidthPercent(String style) {
        if (Strings.isNullOrEmpty(style)) {
            return 0;
        }
        Matcher matcher = STYLE_WIDTH_PATTERN.matcher(style);
        if (!matcher.find()) {
            return 0;
        }
        try {
            return Math.round(Float.parseFloat(matcher.group(1).replace(',', '.')));
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private int parseFirstInt(String value) {
        if (Strings.isNullOrEmpty(value)) {
            return 0;
        }
        Matcher matcher = FIRST_NUMBER_PATTERN.matcher(value);
        if (!matcher.find()) {
            return 0;
        }
        String digits = matcher.group(1).replaceAll("\\D", "");
        if (digits.isEmpty()) {
            return 0;
        }
        try {
            return Integer.parseInt(digits);
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private Element findLabel(Element root, String label) {
        for (Element strong : root.select("strong")) {
            String text = strong.text().trim();
            if (text.endsWith(":")) {
                text = text.substring(0, text.length() - 1).trim();
            }
            if (text.equalsIgnoreCase(label)) {
                return strong;
            }
        }
        return null;
    }

    private String valueAfter(Element label) {
        if (label == null) {
            return null;
        }
        Element next = label.nextElementSibling();
        if (next != null) {
            String text = next.text().trim();
            if (!text.isEmpty()) {
                return text;
            }
        }
        Node node = label.nextSibling();
        if (node instanceof TextNode) {
            String text = ((TextNode) node).getWholeText().trim();
            if (!text.isEmpty()) {
                return text;
            }
        }
        return null;
    }

    private String clean(String value) {
        return value.trim().replaceAll("\"", "");
    }
}
