package com.mrikso.anitube.app.extractors.model;

public final class MoonPlayerPageData {

    public final String blobBase64;
    public final int sliceOffsetA;
    public final int sliceOffsetB;
    public final String xorConstantBase64;
    public final String aesKeyHex;
    public final String decryptedHtml;
    public final String encryptedScriptBase64;
    public final String decryptedScript;
    public final String funcName;
    public final String dynamicKey;
    public final String cleanedScript;
    public final String rawVideoUrl;

    public MoonPlayerPageData(String blobBase64, int sliceOffsetA, int sliceOffsetB, String xorConstantBase64,
                              String aesKeyHex, String decryptedHtml, String encryptedScriptBase64,
                              String decryptedScript, String funcName, String dynamicKey,
                              String cleanedScript, String rawVideoUrl) {
        this.blobBase64 = blobBase64;
        this.sliceOffsetA = sliceOffsetA;
        this.sliceOffsetB = sliceOffsetB;
        this.xorConstantBase64 = xorConstantBase64;
        this.aesKeyHex = aesKeyHex;
        this.decryptedHtml = decryptedHtml;
        this.encryptedScriptBase64 = encryptedScriptBase64;
        this.decryptedScript = decryptedScript;
        this.funcName = funcName;
        this.dynamicKey = dynamicKey;
        this.cleanedScript = cleanedScript;
        this.rawVideoUrl = rawVideoUrl;
    }
}
