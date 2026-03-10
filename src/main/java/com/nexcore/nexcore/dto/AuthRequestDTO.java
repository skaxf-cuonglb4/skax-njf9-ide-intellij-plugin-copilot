package com.nexcore.nexcore.dto;

public class AuthRequestDTO {

    private String loginId;
    private String loginPassword;
    private String clientVersion = "1.0.0"; // optional
    private String isPasswordModeYN = "true"; // optional

    public AuthRequestDTO(String loginId, String loginPassword) {
        this.loginId = loginId;
        this.loginPassword = loginPassword;
    }

    public String getLoginId() {
        return loginId;
    }

    public void setLoginId(String loginId) {
        this.loginId = loginId;
    }

    public String getLoginPassword() {
        return loginPassword;
    }

    public void setLoginPassword(String loginPassword) {
        this.loginPassword = loginPassword;
    }

    public String getClientVersion() {
        return clientVersion;
    }

    public void setClientVersion(String clientVersion) {
        this.clientVersion = clientVersion;
    }

    public String getIsPasswordModeYN() {
        return isPasswordModeYN;
    }

    public void setIsPasswordModeYN(String isPasswordModeYN) {
        this.isPasswordModeYN = isPasswordModeYN;
    }
}
