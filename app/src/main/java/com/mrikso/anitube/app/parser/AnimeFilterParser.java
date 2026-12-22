package com.mrikso.anitube.app.parser;

import com.mrikso.anitube.app.model.SimpleModel;

import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;

import java.util.ArrayList;
import java.util.List;

public class AnimeFilterParser {

    public List<SimpleModel> parseGenres(Document document) {
        List<SimpleModel> genres = new ArrayList<>();
        Elements options = document.select("select[name='genre[]'] option");
        if (options != null && !options.isEmpty()) {
            for (Element opt : options) {
                String val = opt.attr("value");
                String name = opt.text().trim();
                if (!val.isEmpty() && !name.isEmpty()) {
                    genres.add(new SimpleModel(name, val));
                }
            }
        }
        if (genres.isEmpty()) {
            Elements checkboxes = document.select("input[name='genre[]']");
            for (Element cb : checkboxes) {
                String val = cb.attr("value");
                Element label = cb.parent().selectFirst("span");
                String name = label != null ? label.text().trim() : cb.attr("data-name");
                if (!val.isEmpty()) {
                    genres.add(new SimpleModel(name != null ? name : val, val));
                }
            }
        }
        return genres;
    }

    public List<String> parseYears(Document document) {
        List<String> years = new ArrayList<>();
        Elements options = document.select("select[name='yf'] option");
        if (options != null && !options.isEmpty()) {
            for (Element opt : options) {
                String val = opt.attr("value").trim();
                if (!val.isEmpty()) {
                    years.add(val);
                }
            }
        }
        if (years.isEmpty()) {
            for (int y = 2026; y >= 1968; y--) {
                years.add(String.valueOf(y));
            }
        }
        return years;
    }
}
