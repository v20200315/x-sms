package com.lsxuan.sms.infrastructure.persistence.verification;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.lsxuan.sms.domain.verification.VerificationPurpose;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;
import java.util.UUID;

@Data
@EqualsAndHashCode(callSuper = false)
@TableName(value = "x_sms_verification_code", autoResultMap = true)
public class VerificationCodeDO {

    @TableId(type = IdType.INPUT)
    private UUID id;

    /**
     * Chinese mobile phone number.
     */
    private String phone;

    /**
     * Hashed verification code.
     */
    private String codeHash;

    /**
     * Verification purpose.
     */
    private VerificationPurpose purpose;

    /**
     * Expiration time.
     */
    private LocalDateTime expiresAt;

    /**
     * Creation time.
     */
    private LocalDateTime createdAt;

    /**
     * Successful verification time.
     */
    private LocalDateTime verifiedAt;

    /**
     * Number of failed verification attempts.
     */
    private Integer failedAttempts;
}