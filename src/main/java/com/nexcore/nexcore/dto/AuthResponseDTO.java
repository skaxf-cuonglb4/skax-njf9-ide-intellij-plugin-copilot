package com.nexcore.nexcore.dto;

public class AuthResponseDTO {

    private Boolean isValid;     // optional message from server
    private Integer result;     // optional message from server
    private String cipherKeyData;     // optional message from server
    private UserInfo user;  // optional

    public static class UserInfo {
        private String userId;
        private String userPwd;
        private String userName;
        private String loginPassword;

        public String getUserId() {
            return userId;
        }

        public void setUserId(String userId) {
            this.userId = userId;
        }

        public String getUserPwd() {
            return userPwd;
        }

        public void setUserPwd(String userPwd) {
            this.userPwd = userPwd;
        }

        public String getUserName() {
            return userName;
        }

        public void setUserName(String userName) {
            this.userName = userName;
        }

        public String getLoginPassword() {
            return loginPassword;
        }

        public void setLoginPassword(String loginPassword) {
            this.loginPassword = loginPassword;
        }
    }

    public AuthResponseDTO() {
    }

    public AuthResponseDTO(Boolean isValid, Integer result, String cipherKeyData, UserInfo user) {
        this.isValid = isValid;
        this.result = result;
        this.cipherKeyData = cipherKeyData;
        this.user = user;
    }

    public Boolean getValid() {
        return isValid;
    }

    public void setValid(Boolean valid) {
        isValid = valid;
    }

    public Integer getResult() {
        return result;
    }

    public void setResult(Integer result) {
        this.result = result;
    }

    public String getCipherKeyData() {
        return cipherKeyData;
    }

    public void setCipherKeyData(String cipherKeyData) {
        this.cipherKeyData = cipherKeyData;
    }

    public UserInfo getUser() {
        return user;
    }

    public void setUser(UserInfo user) {
        this.user = user;
    }
}
