#ifndef TELEFAM_CORE_HPP
#define TELEFAM_CORE_HPP

#include <cstdint>
#include <string>

#ifdef __cplusplus
namespace telefam::core {

struct PhoneValidationResult {
    bool valid;
    std::string e164;
    std::string national_digits;
    std::string error_code;
};

struct AgeValidationResult {
    bool valid;
    int age_years;
    std::string error_code;
};

struct RateLimitDecision {
    bool allowed;
    int64_t retry_after_seconds;
    int remaining_resends;
    std::string reason_code;
};

struct BotRiskAssessment {
    int risk_score;         // 0..100
    bool block;             // true if score >= 80
    bool require_challenge; // true if score >= 50
    std::string primary_reason;
};

// Phone & E.164 normalization
PhoneValidationResult normalizeAndValidatePhone(const std::string& dial_code,
                                                const std::string& raw_phone);

// Strict field sanitization (strips control chars, collapses whitespace, neutralizes angle brackets)
std::string sanitizePlainText(const std::string& input, std::size_t max_len, bool allow_newlines);
std::string sanitizeUsername(const std::string& input);
bool isValidUsername(const std::string& username);
std::string extractUsernameFromEmail(const std::string& email);

// Strict age >= 13 validation
AgeValidationResult validateMinimumAge(int birth_year, int birth_month, int birth_day,
                                       int now_year, int now_month, int now_day,
                                       int min_age = 13);

// Pure C++ SHA-256 hex digest for untrusted device/IP/file fingerprint hashing
std::string sha256Hex(const std::string& data);
std::string sha256HexBytes(const uint8_t* data, std::size_t length);

// Server-authoritative OTP resend limit calculator (max 2 resends per 3600s window)
RateLimitDecision evaluateOtpResendLimit(int resends_used_in_window,
                                         int64_t window_started_epoch_sec,
                                         int64_t last_sent_epoch_sec,
                                         int64_t now_epoch_sec,
                                         int max_resends_per_hour = 2,
                                         int64_t min_cooldown_sec = 30);

// Bot heuristic scoring using untrusted device/IP/timing/velocity signals
BotRiskAssessment assessBotBehavior(int ip_requests_last_5m,
                                    int device_requests_last_5m,
                                    int distinct_devices_on_ip_1h,
                                    int distinct_ips_on_device_1h,
                                    int64_t request_elapsed_ms,
                                    bool honeypot_triggered,
                                    bool nonce_replayed);

// Image magic-byte sniffing (strictly JPEG, PNG, WebP only)
std::string sniffAllowedImageMime(const uint8_t* bytes, std::size_t length);

// Exponential backoff with jitter hint for weak networks
int64_t calculateBackoffMillis(int attempt, int64_t base_ms = 600, int64_t max_ms = 12000);

// Masked reference code generator from correlation seed
std::string maskErrorReference(const std::string& correlation_id);

// Contacts multi-tier quota check (10/min, 200/hr, 500/day)
RateLimitDecision evaluateContactsQuota(int hits_last_minute,
                                        int hits_last_hour,
                                        int hits_last_day,
                                        int max_per_min = 10,
                                        int max_per_hour = 200,
                                        int max_per_day = 500);

// Coarse zero-GPS nearby ranking score (0..100)
int computeNearbyScore(const std::string& my_country, const std::string& target_country,
                       const std::string& my_locale, const std::string& target_locale,
                       int my_tz_offset_min, int target_tz_offset_min);

} // namespace telefam::core

extern "C" {
#endif

// C ABI bridge for Swift/iOS and cross-platform FFI
int tf_is_valid_username(const char* username);
int tf_validate_age_13_plus(int by, int bm, int bd, int ny, int nm, int nd);
int64_t tf_backoff_millis(int attempt);
int tf_evaluate_otp_resend(int used, int64_t window_start, int64_t last_sent, int64_t now,
                           int64_t* retry_after_out, int* remaining_out);
int tf_assess_bot_score(int ip_5m, int dev_5m, int dist_dev_1h, int dist_ip_1h,
                        int64_t elapsed_ms, int honeypot, int replayed);
int tf_evaluate_contacts_quota(int per_min, int per_hour, int per_day);

#ifdef __cplusplus
}
#endif

#endif // TELEFAM_CORE_HPP
