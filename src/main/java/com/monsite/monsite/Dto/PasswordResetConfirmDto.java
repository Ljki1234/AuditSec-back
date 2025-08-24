package com.monsite.monsite.Dto;

import lombok.Data;

@Data
public class PasswordResetConfirmDto {
    private String token;
    private String newPassword;
}
