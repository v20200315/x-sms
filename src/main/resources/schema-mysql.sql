CREATE TABLE IF NOT EXISTS x_sms_verification_code
(
    id              CHAR(36)     NOT NULL,
    phone           VARCHAR(20)  NOT NULL,
    code_hash       VARCHAR(255) NOT NULL,
    purpose         VARCHAR(30)  NOT NULL,
    expires_at      DATETIME     NOT NULL,
    created_at      DATETIME     NOT NULL,
    verified_at     DATETIME     NULL,
    failed_attempts INT          NOT NULL DEFAULT 0,

    PRIMARY KEY (id),

    INDEX idx_phone_purpose_created (
                                     phone,
                                     purpose,
                                     created_at
        )
);