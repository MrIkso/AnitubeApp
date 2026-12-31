package com.mrikso.anitube.app.network;

import android.os.Build;

public class ApiClient {
    public static final String DESKTOP_USER_AGENT =
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/156.0.0.0 Safari/537.36";
    public static final String MOBILE_USER_AGENT = String.format(
            "Mozilla/5.0 (Linux; Android %d; %s) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/156.0.0.0 Mobile Safari/537.36", Build.VERSION.SDK_INT, Build.MODEL);

    public static final String BASE_URL = "https://anitube.in.ua";
    public static final String ANIME_PAGE_URL = BASE_URL + "/anime/";
    public static final String ANIME_FILTERED_PAGE_URL = BASE_URL + "/pidbirka/";
    public static final String RANDOM_ANIME_URl = BASE_URL + "/?do=random_anime";
    public static final String ALL_NOTIFICATIONS_URl = BASE_URL + "/notifications/?do=notifications";
    public static final String MY_SUBSCRIPTIONS_URl = BASE_URL + "/subscriptions";
    public static final String PROFILE_BG_URL = BASE_URL + "/templates/smartphone/images/profile_bg.jpg";
    public static final String ANIME_CAROUSEL_BG_URL = BASE_URL + "/templates/AniTubenew/images/images/slider/slayd2.png";
    public static final String SIGN_UP_URL = BASE_URL + "/index.php?do=register";
    public static final String LOSTPASSWORD_URL = BASE_URL + "/index.php?do=lostpassword";
    public static final String HIKKA_URL = "https://hikka.io";
    public static final String HIKKA_API_URL = "https://api.hikka.io";
    public static final String GITHUB_API_URL = "https://api.github.com";
}
