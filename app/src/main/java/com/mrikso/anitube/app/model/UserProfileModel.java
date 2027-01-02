package com.mrikso.anitube.app.model;

import java.util.ArrayList;
import java.util.List;

public class UserProfileModel {
    private String username;
    private String name;
    private String userAvatarUrl;
    private String userUrl;
    private String userGroup;
    private String userInfo;
    private String userRegisterData;
    private String userLastActivityData;
    private String userStatus;
    private String userCity;
    private String userOnline;
    private int userCommentsCount;
    private String userCommentsRating;
    private String profileBackground;
    private String commentsUrl;
    private String pmUrl;
    private String editProfileUrl;
    private int achievementsCount;
    private List<ProfileListStatus> animeLists = new ArrayList<>();
    private List<BaseAnimeModel> watchingAnime = new ArrayList<>();

    public String getUsername() {
        return this.username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getName() {
        return this.name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getUserAvatarUrl() {
        return this.userAvatarUrl;
    }

    public void setUserAvatarUrl(String userAvatarUrl) {
        this.userAvatarUrl = userAvatarUrl;
    }

    public String getUserUrl() {
        return this.userUrl;
    }

    public void setUserUrl(String userUrl) {
        this.userUrl = userUrl;
    }

    public String getUserGroup() {
        return this.userGroup;
    }

    public void setUserGroup(String userGroup) {
        this.userGroup = userGroup;
    }

    public String getUserInfo() {
        return this.userInfo;
    }

    public void setUserInfo(String userInfo) {
        this.userInfo = userInfo;
    }

    public String getUserRegisterData() {
        return this.userRegisterData;
    }

    public void setUserRegisterData(String userRegisterData) {
        this.userRegisterData = userRegisterData;
    }

    public String getUserLastActivityData() {
        return this.userLastActivityData;
    }

    public void setUserLastActivityData(String userLastActivityData) {
        this.userLastActivityData = userLastActivityData;
    }

    public String getUserStatus() {
        return this.userStatus;
    }

    public void setUserStatus(String userStatus) {
        this.userStatus = userStatus;
    }

    public String getUserCity() {
        return this.userCity;
    }

    public void setUserCity(String userCity) {
        this.userCity = userCity;
    }

    public String getUserOnline() {
        return this.userOnline;
    }

    public void setUserOnline(String userOnline) {
        this.userOnline = userOnline;
    }

    public int getUserCommentsCount() {
        return this.userCommentsCount;
    }

    public void setUserCommentsCount(int userCommentsCount) {
        this.userCommentsCount = userCommentsCount;
    }

    public String getUserCommentsRating() {
        return this.userCommentsRating;
    }

    public void setUserCommentsRating(String userCommentsRating) {
        this.userCommentsRating = userCommentsRating;
    }

    public String getProfileBackground() {
        return this.profileBackground;
    }

    public void setProfileBackground(String profileBackground) {
        this.profileBackground = profileBackground;
    }

    public String getCommentsUrl() {
        return this.commentsUrl;
    }

    public void setCommentsUrl(String commentsUrl) {
        this.commentsUrl = commentsUrl;
    }

    public String getPmUrl() {
        return this.pmUrl;
    }

    public void setPmUrl(String pmUrl) {
        this.pmUrl = pmUrl;
    }

    public String getEditProfileUrl() {
        return this.editProfileUrl;
    }

    public void setEditProfileUrl(String editProfileUrl) {
        this.editProfileUrl = editProfileUrl;
    }

    public int getAchievementsCount() {
        return this.achievementsCount;
    }

    public void setAchievementsCount(int achievementsCount) {
        this.achievementsCount = achievementsCount;
    }

    public List<ProfileListStatus> getAnimeLists() {
        return this.animeLists;
    }

    public void setAnimeLists(List<ProfileListStatus> animeLists) {
        this.animeLists = animeLists != null ? animeLists : new ArrayList<>();
    }

    public List<BaseAnimeModel> getWatchingAnime() {
        return this.watchingAnime;
    }

    public void setWatchingAnime(List<BaseAnimeModel> watchingAnime) {
        this.watchingAnime = watchingAnime != null ? watchingAnime : new ArrayList<>();
    }
}
