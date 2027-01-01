ALTER TABLE auth_login_rate_limits
    MODIFY COLUMN identifier_type
        ENUM('EMAIL', 'IP', 'REGISTER_IP') NOT NULL;