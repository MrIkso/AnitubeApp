package com.mrikso.anitube.app.parser;

import com.google.common.base.Strings;
import com.mrikso.anitube.app.model.FranchiseModel;
import com.mrikso.anitube.app.utils.ParserUtils;

import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;

import java.util.ArrayList;
import java.util.List;

public class FranchiseParser {

    public List<FranchiseModel> parseFranchises(String currentAnimeUrl, Element root) {
        if (root == null) {
            return new ArrayList<>();
        }

        Elements afcItems = root.hasClass("afc-grid") ? root.select(".afc") : root.select(".afc-grid .afc");
        if (afcItems.isEmpty()) {
            afcItems = root.select(".afc");
        }

        List<FranchiseModel> franchises = new ArrayList<>(afcItems.size());
        for (Element item : afcItems) {
            boolean isCurrent = item.hasClass("afc--cur");

            Element linkElem = item.selectFirst("a.afc-a");
            String animeUrl = linkElem != null ? linkElem.attr("href") : "";
            if (isCurrent || Strings.isNullOrEmpty(animeUrl)) {
                if (isCurrent) {
                    animeUrl = currentAnimeUrl;
                }
            }

            Element imgElem = item.selectFirst(".afc-poster img");
            if (imgElem == null) {
                imgElem = item.selectFirst("img");
            }
            String posterUrl = imgElem != null ? ParserUtils.getImageUrl(imgElem) : "";

            Element titleElem = item.selectFirst(".afc-title");
            String animeTitle = titleElem != null ? titleElem.text().trim() : "";
            if (Strings.isNullOrEmpty(animeTitle) && imgElem != null) {
                animeTitle = imgElem.attr("alt").trim();
            }

            Element metaElem = item.selectFirst(".afc-meta");
            String metaText = metaElem != null ? metaElem.text().trim() : "";

            String type = "";
            String releaseYear = "";
            String episodes = "";
            String duration = "";

            if (!Strings.isNullOrEmpty(metaText)) {
                String[] parts = metaText.split("·");
                if (parts.length >= 1) {
                    type = parts[0].trim();
                }
                if (parts.length >= 2) {
                    releaseYear = parts[1].trim();
                }
                if (parts.length >= 3) {
                    episodes = parts[2].replace("сер.", "").trim();
                }
                if (parts.length >= 4) {
                    duration = parts[3].trim().replace("по ", "");
                }

            }

            int animeId = ParserUtils.getAnimeId(animeUrl);
            if (animeId == 0 && !Strings.isNullOrEmpty(currentAnimeUrl)) {
                animeId = ParserUtils.getAnimeId(currentAnimeUrl);
            }

            if (!isCurrent && !Strings.isNullOrEmpty(currentAnimeUrl) && !Strings.isNullOrEmpty(animeUrl)) {
                if (animeUrl.equals(currentAnimeUrl) || ParserUtils.getAnimeId(animeUrl) == ParserUtils.getAnimeId(currentAnimeUrl)) {
                    isCurrent = true;
                }
            }

            FranchiseModel franchise = new FranchiseModel(animeId, animeTitle, posterUrl, animeUrl, isCurrent);
            franchise.setType(type);
            franchise.setReleaseYear(releaseYear);
            franchise.setEpisodes(episodes);
            franchise.setDuration(duration);
            franchises.add(franchise);
        }
        return franchises;
    }
}
