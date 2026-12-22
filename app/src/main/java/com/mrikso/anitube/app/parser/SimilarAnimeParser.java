package com.mrikso.anitube.app.parser;

import com.mrikso.anitube.app.model.AnimeReleaseModel;
import com.mrikso.anitube.app.model.SimpleModel;
import com.mrikso.anitube.app.utils.ParserUtils;

import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;

import java.util.ArrayList;
import java.util.List;

public class SimilarAnimeParser {

    public List<AnimeReleaseModel> parse(Document document) {
        Elements afcElements = document.select("#asim-grid .afc");
        List<AnimeReleaseModel> list = new ArrayList<>(afcElements.size());

        for (Element afc : afcElements) {
            Element linkEl = afc.selectFirst("a.afc-a");
            if (linkEl == null)
                continue;

            String animeUrl = linkEl.attr("href");
            int animeId = ParserUtils.getAnimeId(animeUrl);

            Element titleEl = afc.selectFirst("span.afc-title");
            String title = titleEl != null ? titleEl.text().trim() : "";

            String posterUrl = ParserUtils.getImageUrl(afc.selectFirst("div.afc-poster"));

            AnimeReleaseModel model = new AnimeReleaseModel(animeId, title, posterUrl, animeUrl);

            Element statusEl = afc.selectFirst("span[class*=\"afc-st\"]");
            if (statusEl != null) {
                model.setWatchStatusModdel(ParserUtils.getWatchModel(statusEl.text().trim()));
            }

            Element metaEl = afc.selectFirst("div.afc-meta");
            if (metaEl != null) {
                String metaText = metaEl.text().trim();
                String[] parts = metaText.split("·");
                for (String part : parts) {
                    String trimmedPart = part.trim();
                    if (trimmedPart.matches("\\d{4}")) {
                        model.setReleaseYear(new SimpleModel(trimmedPart, null));
                    } else if (trimmedPart.contains("сер") || trimmedPart.contains("серій") || trimmedPart.contains("серія")) {
                        model.setEpisodes(trimmedPart);
                    }
                }
            }

            Element storyEl = afc.selectFirst("div.afc-story");
            if (storyEl != null) {
                model.setDescription(storyEl.text().trim());
            }

            list.add(model);
        }

        return list;
    }
}
