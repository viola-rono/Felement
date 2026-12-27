-- ============================================================================
-- Telefam PostgreSQL Schema & Strict Row-Level Security (RLS) Policies
-- ============================================================================
CREATE EXTENSION IF NOT EXISTS pgcrypto;

-- Dedicated least-privilege roles (provision passwords via secret manager)
DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'telefam_app_user') THEN
        CREATE ROLE telefam_app_user NOLOGIN;
    END IF;
    IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'telefam_backend_service') THEN
        CREATE ROLE telefam_backend_service NOLOGIN;
    END IF;
END $$;

-- Helper to read authenticated user UUID set inside each parameterized transaction
CREATE OR REPLACE FUNCTION app_current_user_id() RETURNS uuid AS $$
    SELECT NULLIF(current_setting('app.current_user_id', true), '')::uuid;
$$ LANGUAGE sql STABLE;

CREATE OR REPLACE FUNCTION set_updated_at() RETURNS trigger AS $$
BEGIN
    NEW.updated_at = now();
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

-- 1. USERS
CREATE TABLE IF NOT EXISTS users (
    id                uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    phone_e164        text UNIQUE CHECK (phone_e164 IS NULL OR phone_e164 ~ '^\+[1-9][0-9]{7,14}$'),
    email             text UNIQUE CHECK (email IS NULL OR length(email) <= 254),
    auth_provider     text NOT NULL CHECK (auth_provider IN ('phone', 'google', 'apple')),
    provider_subject  text UNIQUE,
    profile_completed boolean NOT NULL DEFAULT false,
    full_name         text CHECK (full_name IS NULL OR (length(trim(full_name)) BETWEEN 2 AND 60)),
    username          text UNIQUE CHECK (username IS NULL OR username ~ '^[a-z0-9](?:[a-z0-9._]{1,28}[a-z0-9])$'),
    gender            text CHECK (gender IS NULL OR gender IN ('male', 'female', 'non_binary', 'prefer_not_to_say')),
    date_of_birth     date CHECK (date_of_birth IS NULL OR (date_of_birth <= (CURRENT_DATE - INTERVAL '13 years') AND date_of_birth >= DATE '1900-01-01')),
    location          text CHECK (location IS NULL OR length(location) <= 80),
    bio               text CHECK (bio IS NULL OR length(bio) <= 160),
    avatar_asset_id   uuid,
    avatar_preset_id  text CHECK (avatar_preset_id IS NULL OR length(avatar_preset_id) <= 40),
    is_suspended      boolean NOT NULL DEFAULT false,
    created_at        timestamptz NOT NULL DEFAULT now(),
    updated_at        timestamptz NOT NULL DEFAULT now(),
    CONSTRAINT users_identity_present CHECK (phone_e164 IS NOT NULL OR email IS NOT NULL OR provider_subject IS NOT NULL)
);

CREATE INDEX IF NOT EXISTS idx_users_username_lower ON users (lower(username));
CREATE INDEX IF NOT EXISTS idx_users_created_at ON users (created_at DESC);

CREATE TRIGGER trg_users_updated_at
    BEFORE UPDATE ON users
    FOR EACH ROW EXECUTE FUNCTION set_updated_at();

-- 2. MEDIA ASSETS (re-encoded, EXIF-stripped, UUID-renamed)
CREATE TABLE IF NOT EXISTS media_assets (
    id                uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    owner_user_id     uuid NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    storage_filename  text NOT NULL UNIQUE CHECK (storage_filename ~ '^[0-9a-f-]{36}\.(jpg|webp|png)$'),
    mime_type         text NOT NULL CHECK (mime_type IN ('image/jpeg', 'image/png', 'image/webp')),
    original_sha256   text NOT NULL CHECK (original_sha256 ~ '^[0-9a-f]{64}$'),
    encoded_sha256    text NOT NULL CHECK (encoded_sha256 ~ '^[0-9a-f]{64}$'),
    byte_size         integer NOT NULL CHECK (byte_size > 0 AND byte_size <= 2097152),
    width_px          integer NOT NULL CHECK (width_px BETWEEN 32 AND 1024),
    height_px         integer NOT NULL CHECK (height_px BETWEEN 32 AND 1024),
    created_at        timestamptz NOT NULL DEFAULT now()
);

CREATE INDEX IF NOT EXISTS idx_media_assets_owner ON media_assets (owner_user_id, created_at DESC);

ALTER TABLE users
    ADD CONSTRAINT fk_users_avatar_asset
    FOREIGN KEY (avatar_asset_id) REFERENCES media_assets(id) ON DELETE SET NULL;

-- 3. AUTH SESSIONS
CREATE TABLE IF NOT EXISTS auth_sessions (
    id                uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id           uuid NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    device_fp_hash    text NOT NULL CHECK (device_fp_hash ~ '^[0-9a-f]{64}$'),
    ip_fp_hash        text NOT NULL CHECK (ip_fp_hash ~ '^[0-9a-f]{64}$'),
    platform          text NOT NULL CHECK (platform IN ('android', 'ios', 'web')),
    revoked_at        timestamptz,
    last_refreshed_at timestamptz NOT NULL DEFAULT now(),
    expires_at        timestamptz NOT NULL,
    created_at        timestamptz NOT NULL DEFAULT now()
);

CREATE INDEX IF NOT EXISTS idx_auth_sessions_user_active
    ON auth_sessions (user_id) WHERE revoked_at IS NULL;

-- 4. REFRESH TOKENS (single-use rotation with family reuse detection)
CREATE TABLE IF NOT EXISTS refresh_tokens (
    id                uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    session_id        uuid NOT NULL REFERENCES auth_sessions(id) ON DELETE CASCADE,
    user_id           uuid NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    family_id         uuid NOT NULL,
    token_hash        text NOT NULL UNIQUE CHECK (token_hash ~ '^[0-9a-f]{64}$'),
    replaced_by_id    uuid REFERENCES refresh_tokens(id) ON DELETE SET NULL,
    used_at           timestamptz,
    revoked_at        timestamptz,
    expires_at        timestamptz NOT NULL,
    created_at        timestamptz NOT NULL DEFAULT now()
);

CREATE INDEX IF NOT EXISTS idx_refresh_tokens_family ON refresh_tokens (family_id);
CREATE INDEX IF NOT EXISTS idx_refresh_tokens_user ON refresh_tokens (user_id, expires_at DESC);

-- 5. OTP CHALLENGES (backend-only; salted HMAC-SHA256 hashed codes)
CREATE TABLE IF NOT EXISTS otp_challenges (
    id                uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    phone_e164        text NOT NULL CHECK (phone_e164 ~ '^\+[1-9][0-9]{7,14}$'),
    code_hmac_hex     text NOT NULL CHECK (code_hmac_hex ~ '^[0-9a-f]{64}$'),
    salt_hex          text NOT NULL CHECK (salt_hex ~ '^[0-9a-f]{32}$'),
    device_fp_hash    text NOT NULL CHECK (device_fp_hash ~ '^[0-9a-f]{64}$'),
    ip_fp_hash        text NOT NULL CHECK (ip_fp_hash ~ '^[0-9a-f]{64}$'),
    attempts          smallint NOT NULL DEFAULT 0 CHECK (attempts BETWEEN 0 AND 10),
    max_attempts      smallint NOT NULL DEFAULT 5,
    resends_used      smallint NOT NULL DEFAULT 0 CHECK (resends_used BETWEEN 0 AND 2),
    window_started_at timestamptz NOT NULL DEFAULT now(),
    last_sent_at      timestamptz NOT NULL DEFAULT now(),
    expires_at        timestamptz NOT NULL,
    consumed_at       timestamptz,
    created_at        timestamptz NOT NULL DEFAULT now()
);

CREATE INDEX IF NOT EXISTS idx_otp_phone_active
    ON otp_challenges (phone_e164, window_started_at DESC) WHERE consumed_at IS NULL;

-- 6. RATE LIMIT BUCKETS (per phone, device hash, IP hash)
CREATE TABLE IF NOT EXISTS rate_limit_buckets (
    bucket_key        text PRIMARY KEY CHECK (length(bucket_key) <= 128),
    scope             text NOT NULL CHECK (scope IN ('phone', 'device', 'ip', 'username_check')),
    window_started_at timestamptz NOT NULL,
    hit_count         integer NOT NULL DEFAULT 0 CHECK (hit_count >= 0),
    blocked_until     timestamptz,
    updated_at        timestamptz NOT NULL DEFAULT now()
);

CREATE INDEX IF NOT EXISTS idx_rate_limit_blocked ON rate_limit_buckets (blocked_until) WHERE blocked_until IS NOT NULL;

-- 7. BOT SIGNALS (untrusted client hints correlated server-side)
CREATE TABLE IF NOT EXISTS bot_signals (
    id                uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    event_type        text NOT NULL,
    device_fp_hash    text NOT NULL,
    ip_fp_hash        text NOT NULL,
    risk_score        smallint NOT NULL CHECK (risk_score BETWEEN 0 AND 100),
    primary_reason    text NOT NULL,
    nonce_hash        text,
    blocked           boolean NOT NULL DEFAULT false,
    created_at        timestamptz NOT NULL DEFAULT now()
);

CREATE INDEX IF NOT EXISTS idx_bot_signals_ip_time ON bot_signals (ip_fp_hash, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_bot_signals_dev_time ON bot_signals (device_fp_hash, created_at DESC);

-- 8. AUDIT LOGS (append-only diagnostic & security ledger)
CREATE TABLE IF NOT EXISTS audit_logs (
    id                bigserial PRIMARY KEY,
    correlation_id    text NOT NULL,
    masked_ref        text NOT NULL,
    severity          text NOT NULL CHECK (severity IN ('INFO', 'WARN', 'SECURITY', 'ERROR')),
    event_name        text NOT NULL,
    actor_user_id     uuid,
    device_fp_hash    text,
    ip_fp_hash        text,
    route_path        text,
    reason_code       text,
    detail_json       jsonb NOT NULL DEFAULT '{}'::jsonb,
    created_at        timestamptz NOT NULL DEFAULT now()
);

CREATE INDEX IF NOT EXISTS idx_audit_logs_ref ON audit_logs (masked_ref);
CREATE INDEX IF NOT EXISTS idx_audit_logs_time ON audit_logs (created_at DESC);

-- ============================================================================
-- ROW-LEVEL SECURITY (RLS) — ZERO TRUST DEFAULTS
-- ============================================================================
ALTER TABLE users ENABLE ROW LEVEL SECURITY;
ALTER TABLE users FORCE ROW LEVEL SECURITY;
ALTER TABLE media_assets ENABLE ROW LEVEL SECURITY;
ALTER TABLE media_assets FORCE ROW LEVEL SECURITY;
ALTER TABLE auth_sessions ENABLE ROW LEVEL SECURITY;
ALTER TABLE auth_sessions FORCE ROW LEVEL SECURITY;
ALTER TABLE refresh_tokens ENABLE ROW LEVEL SECURITY;
ALTER TABLE refresh_tokens FORCE ROW LEVEL SECURITY;
ALTER TABLE otp_challenges ENABLE ROW LEVEL SECURITY;
ALTER TABLE otp_challenges FORCE ROW LEVEL SECURITY;
ALTER TABLE rate_limit_buckets ENABLE ROW LEVEL SECURITY;
ALTER TABLE rate_limit_buckets FORCE ROW LEVEL SECURITY;
ALTER TABLE bot_signals ENABLE ROW LEVEL SECURITY;
ALTER TABLE bot_signals FORCE ROW LEVEL SECURITY;
ALTER TABLE audit_logs ENABLE ROW LEVEL SECURITY;
ALTER TABLE audit_logs FORCE ROW LEVEL SECURITY;

-- Users: self read/update only; backend service manages creation
CREATE POLICY users_self_select ON users
    FOR SELECT TO telefam_app_user
    USING (id = app_current_user_id() AND is_suspended = false);

CREATE POLICY users_self_update ON users
    FOR UPDATE TO telefam_app_user
    USING (id = app_current_user_id() AND is_suspended = false)
    WITH CHECK (id = app_current_user_id() AND is_suspended = false);

CREATE POLICY users_service_all ON users
    FOR ALL TO telefam_backend_service
    USING (true) WITH CHECK (true);

-- Media assets: owner-only access
CREATE POLICY media_owner_all ON media_assets
    FOR ALL TO telefam_app_user
    USING (owner_user_id = app_current_user_id())
    WITH CHECK (owner_user_id = app_current_user_id());

CREATE POLICY media_service_all ON media_assets
    FOR ALL TO telefam_backend_service
    USING (true) WITH CHECK (true);

-- Auth sessions: owner can read/revoke own sessions only
CREATE POLICY sessions_owner_select ON auth_sessions
    FOR SELECT TO telefam_app_user
    USING (user_id = app_current_user_id());

CREATE POLICY sessions_owner_revoke ON auth_sessions
    FOR UPDATE TO telefam_app_user
    USING (user_id = app_current_user_id())
    WITH CHECK (user_id = app_current_user_id() AND revoked_at IS NOT NULL);

CREATE POLICY sessions_service_all ON auth_sessions
    FOR ALL TO telefam_backend_service
    USING (true) WITH CHECK (true);

-- Refresh tokens: strictly backend service role (zero direct client exposure)
CREATE POLICY refresh_service_only ON refresh_tokens
    FOR ALL TO telefam_backend_service
    USING (true) WITH CHECK (true);

-- OTP challenges, rate limits, bot signals: strictly backend service role
CREATE POLICY otp_service_only ON otp_challenges
    FOR ALL TO telefam_backend_service
    USING (true) WITH CHECK (true);

CREATE POLICY rate_limits_service_only ON rate_limit_buckets
    FOR ALL TO telefam_backend_service
    USING (true) WITH CHECK (true);

CREATE POLICY bot_signals_service_only ON bot_signals
    FOR ALL TO telefam_backend_service
    USING (true) WITH CHECK (true);

-- Audit logs: append-only for backend service (no UPDATE/DELETE)
CREATE POLICY audit_service_insert ON audit_logs
    FOR INSERT TO telefam_backend_service
    WITH CHECK (true);

CREATE POLICY audit_service_select ON audit_logs
    FOR SELECT TO telefam_backend_service
    USING (true);

-- ============================================================================
-- 9. CONTACTS, DISCOVERY SIGNALS & MUTUAL FOLLOW RELATIONSHIPS
-- ============================================================================
ALTER TABLE users
    ADD COLUMN IF NOT EXISTS country_iso   char(2) CHECK (country_iso IS NULL OR country_iso ~ '^[A-Z]{2}$'),
    ADD COLUMN IF NOT EXISTS locale_tag    text CHECK (locale_tag IS NULL OR length(locale_tag) <= 24),
    ADD COLUMN IF NOT EXISTS tz_offset_min smallint CHECK (tz_offset_min IS NULL OR tz_offset_min BETWEEN -720 AND 840);

CREATE INDEX IF NOT EXISTS idx_users_discovery_region
    ON users (country_iso, tz_offset_min, created_at DESC)
    WHERE profile_completed = true AND is_suspended = false;

CREATE TABLE IF NOT EXISTS user_follows (
    follower_id   uuid NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    followee_id   uuid NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    created_at    timestamptz NOT NULL DEFAULT now(),
    PRIMARY KEY (follower_id, followee_id),
    CONSTRAINT chk_no_self_follow CHECK (follower_id <> followee_id)
);

CREATE INDEX IF NOT EXISTS idx_user_follows_followee ON user_follows (followee_id, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_user_follows_follower ON user_follows (follower_id, created_at DESC);

ALTER TABLE user_follows ENABLE ROW LEVEL SECURITY;
ALTER TABLE user_follows FORCE ROW LEVEL SECURITY;

-- Users can see their own incoming/outgoing follow edges only
CREATE POLICY user_follows_self_select ON user_follows
    FOR SELECT TO telefam_app_user
    USING (follower_id = app_current_user_id() OR followee_id = app_current_user_id());

-- Users can only create follow edges where they are the follower
CREATE POLICY user_follows_self_insert ON user_follows
    FOR INSERT TO telefam_app_user
    WITH CHECK (follower_id = app_current_user_id() AND followee_id <> app_current_user_id());

-- Users can only delete their own outgoing follow edges
CREATE POLICY user_follows_self_delete ON user_follows
    FOR DELETE TO telefam_app_user
    USING (follower_id = app_current_user_id());

CREATE POLICY user_follows_service_all ON user_follows
    FOR ALL TO telefam_backend_service
    USING (true) WITH CHECK (true);

-- Directory visibility: authenticated users may read public profile fields of active completed users
CREATE POLICY users_directory_select ON users
    FOR SELECT TO telefam_app_user
    USING (profile_completed = true AND is_suspended = false);

-- ============================================================================
-- 10. PROFILE BACKGROUND PHOTOS (UP TO 5 SLOTS PER USER, HARDENED MEDIA)
-- ============================================================================
CREATE TABLE IF NOT EXISTS profile_backgrounds (
    id                uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    owner_user_id     uuid NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    media_asset_id    uuid NOT NULL REFERENCES media_assets(id) ON DELETE CASCADE,
    slot_index        smallint NOT NULL CHECK (slot_index BETWEEN 0 AND 4),
    sha256_hex        text NOT NULL CHECK (sha256_hex ~ '^[0-9a-f]{64}$'),
    created_at        timestamptz NOT NULL DEFAULT now(),
    UNIQUE (owner_user_id, slot_index),
    UNIQUE (owner_user_id, media_asset_id)
);

CREATE INDEX IF NOT EXISTS idx_profile_backgrounds_owner
    ON profile_backgrounds (owner_user_id, slot_index ASC);

ALTER TABLE profile_backgrounds ENABLE ROW LEVEL SECURITY;
ALTER TABLE profile_backgrounds FORCE ROW LEVEL SECURITY;

-- Public read for active completed user profiles (used by owner & HTTPS deep-link views)
CREATE POLICY profile_backgrounds_public_select ON profile_backgrounds
    FOR SELECT TO telefam_app_user
    USING (
        owner_user_id = app_current_user_id()
        OR EXISTS (
            SELECT 1 FROM users u
            WHERE u.id = profile_backgrounds.owner_user_id
              AND u.profile_completed = true
              AND u.is_suspended = false
        )
    );

-- Owner-only insert & delete (max 5 slots enforced by UNIQUE + CHECK 0..4)
CREATE POLICY profile_backgrounds_owner_insert ON profile_backgrounds
    FOR INSERT TO telefam_app_user
    WITH CHECK (owner_user_id = app_current_user_id());

CREATE POLICY profile_backgrounds_owner_delete ON profile_backgrounds
    FOR DELETE TO telefam_app_user
    USING (owner_user_id = app_current_user_id());

CREATE POLICY profile_backgrounds_service_all ON profile_backgrounds
    FOR ALL TO telefam_backend_service
    USING (true) WITH CHECK (true);

-- ============================================================================
-- 11. USER SUBSCRIBERS DEFAULT, BLOCKS & MULTI-STEP REPORTS (FORCED RLS)
-- ============================================================================
ALTER TABLE users
    ADD COLUMN IF NOT EXISTS subscribers_count integer NOT NULL DEFAULT 0 CHECK (subscribers_count >= 0);

CREATE TABLE IF NOT EXISTS user_blocks (
    blocker_id    uuid NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    blocked_id    uuid NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    created_at    timestamptz NOT NULL DEFAULT now(),
    PRIMARY KEY (blocker_id, blocked_id),
    CONSTRAINT chk_no_self_block CHECK (blocker_id <> blocked_id)
);

CREATE INDEX IF NOT EXISTS idx_user_blocks_blocked ON user_blocks (blocked_id);

ALTER TABLE user_blocks ENABLE ROW LEVEL SECURITY;
ALTER TABLE user_blocks FORCE ROW LEVEL SECURITY;

CREATE POLICY user_blocks_owner_select ON user_blocks
    FOR SELECT TO telefam_app_user
    USING (blocker_id = app_current_user_id());

CREATE POLICY user_blocks_owner_insert ON user_blocks
    FOR INSERT TO telefam_app_user
    WITH CHECK (blocker_id = app_current_user_id() AND blocked_id <> app_current_user_id());

CREATE POLICY user_blocks_owner_delete ON user_blocks
    FOR DELETE TO telefam_app_user
    USING (blocker_id = app_current_user_id());

CREATE POLICY user_blocks_service_all ON user_blocks
    FOR ALL TO telefam_backend_service
    USING (true) WITH CHECK (true);

CREATE TABLE IF NOT EXISTS user_reports (
    id                      uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    reporter_id             uuid NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    target_user_id          uuid NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    reason                  text NOT NULL CHECK (reason IN ('IMPERSONATION','SPAM','HARASSMENT','INAPPROPRIATE','SCAM','OTHER')),
    impersonated_user_id    uuid REFERENCES users(id) ON DELETE SET NULL,
    impersonated_username   text CHECK (impersonated_username IS NULL OR length(impersonated_username) <= 24),
    note                    text CHECK (note IS NULL OR length(note) <= 400),
    reference_code          text NOT NULL UNIQUE CHECK (reference_code ~ '^TF-[A-F0-9]{8}$'),
    status                  text NOT NULL DEFAULT 'OPEN' CHECK (status IN ('OPEN','REVIEWING','RESOLVED','DISMISSED')),
    created_at              timestamptz NOT NULL DEFAULT now(),
    CONSTRAINT chk_no_self_report CHECK (reporter_id <> target_user_id),
    CONSTRAINT chk_impersonation_target CHECK (
        reason <> 'IMPERSONATION' OR (impersonated_user_id IS NOT NULL OR impersonated_username IS NOT NULL)
    )
);

CREATE INDEX IF NOT EXISTS idx_user_reports_target ON user_reports (target_user_id, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_user_reports_reporter ON user_reports (reporter_id, created_at DESC);

ALTER TABLE user_reports ENABLE ROW LEVEL SECURITY;
ALTER TABLE user_reports FORCE ROW LEVEL SECURITY;

-- Reporters can insert reports for themselves (append-only) and read only their own submitted references
CREATE POLICY user_reports_owner_insert ON user_reports
    FOR INSERT TO telefam_app_user
    WITH CHECK (reporter_id = app_current_user_id() AND target_user_id <> app_current_user_id());

CREATE POLICY user_reports_owner_select ON user_reports
    FOR SELECT TO telefam_app_user
    USING (reporter_id = app_current_user_id());

CREATE POLICY user_reports_service_all ON user_reports
    FOR ALL TO telefam_backend_service
    USING (true) WITH CHECK (true);

-- ============================================================================
-- 13. CHAT PRIVACY SETTINGS & THEME BACKGROUND PREFERENCE (FORCED RLS)
-- ============================================================================
CREATE TABLE IF NOT EXISTS chat_privacy_settings (
    user_id             uuid PRIMARY KEY REFERENCES users(id) ON DELETE CASCADE,
    online_indicator    text NOT NULL DEFAULT 'ANYONE' CHECK (online_indicator IN ('ANYONE','NOBODY')),
    typing_indicator    text NOT NULL DEFAULT 'ANYONE' CHECK (typing_indicator IN ('ANYONE','NOBODY')),
    read_receipts       text NOT NULL DEFAULT 'ANYONE' CHECK (read_receipts IN ('ANYONE','NOBODY')),
    last_seen           text NOT NULL DEFAULT 'ANYONE' CHECK (last_seen IN ('ANYONE','NOBODY')),
    who_can_message     text NOT NULL DEFAULT 'ANYONE' CHECK (who_can_message IN ('ANYONE','FRIENDS')),
    chat_theme_id       text NOT NULL DEFAULT 'crimson' CHECK (chat_theme_id IN ('crimson','magenta','amber','indigo')),
    updated_at          timestamptz NOT NULL DEFAULT now()
);

ALTER TABLE chat_privacy_settings ENABLE ROW LEVEL SECURITY;
ALTER TABLE chat_privacy_settings FORCE ROW LEVEL SECURITY;

CREATE POLICY chat_privacy_owner_select ON chat_privacy_settings
    FOR SELECT TO telefam_app_user
    USING (user_id = app_current_user_id());

CREATE POLICY chat_privacy_owner_insert ON chat_privacy_settings
    FOR INSERT TO telefam_app_user
    WITH CHECK (user_id = app_current_user_id());

CREATE POLICY chat_privacy_owner_update ON chat_privacy_settings
    FOR UPDATE TO telefam_app_user
    USING (user_id = app_current_user_id())
    WITH CHECK (user_id = app_current_user_id());

CREATE POLICY chat_privacy_service_all ON chat_privacy_settings
    FOR ALL TO telefam_backend_service
    USING (true) WITH CHECK (true);

