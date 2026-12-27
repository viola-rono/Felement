#include "telefam_core.hpp"

#include <algorithm>
#include <array>
#include <cctype>
#include <cstring>
#include <sstream>
#include <iomanip>
#include <vector>

namespace telefam::core {
namespace {

constexpr std::array<uint32_t, 64> K256 = {
    0x428a2f98u, 0x71374491u, 0xb5c0fbcfu, 0xe9b5dba5u, 0x3956c25bu, 0x59f111f1u, 0x923f82a4u, 0xab1c5ed5u,
    0xd807aa98u, 0x12835b01u, 0x243185beu, 0x550c7dc3u, 0x72be5d74u, 0x80deb1feu, 0x9bdc06a7u, 0xc19bf174u,
    0xe49b69c1u, 0xefbe4786u, 0x0fc19dc6u, 0x240ca1ccu, 0x2de92c6fu, 0x4a7484aau, 0x5cb0a9dcu, 0x76f988dau,
    0x983e5152u, 0xa831c66du, 0xb00327c8u, 0xbf597fc7u, 0xc6e00bf3u, 0xd5a79147u, 0x06ca6351u, 0x14292967u,
    0x27b70a85u, 0x2e1b2138u, 0x4d2c6dfcu, 0x53380d13u, 0x650a7354u, 0x766a0abbu, 0x81c2c92eu, 0x92722c85u,
    0xa2bfe8a1u, 0xa81a664bu, 0xc24b8b70u, 0xc76c51a3u, 0xd192e819u, 0xd6990624u, 0xf40e3585u, 0x106aa070u,
    0x19a4c116u, 0x1e376c08u, 0x2748774cu, 0x34b0bcb5u, 0x391c0cb3u, 0x4ed8aa4au, 0x5b9cca4fu, 0x682e6ff3u,
    0x748f82eeu, 0x78a5636fu, 0x84c87814u, 0x8cc70208u, 0x90beffafu, 0xa4506cebu, 0xbef9a3f7u, 0xc67178f2u
};

inline uint32_t rotr(uint32_t x, uint32_t n) {
    return (x >> n) | (x << (32u - n));
}

bool isLeapYear(int y) {
    return (y % 4 == 0 && y % 100 != 0) || (y % 400 == 0);
}

int daysInMonth(int y, int m) {
    static constexpr int days[12] = {31,28,31,30,31,30,31,31,30,31,30,31};
    if (m < 1 || m > 12) return 0;
    if (m == 2 && isLeapYear(y)) return 29;
    return days[m - 1];
}

} // namespace

PhoneValidationResult normalizeAndValidatePhone(const std::string& dial_code,
                                                const std::string& raw_phone) {
    std::string dial_digits;
    for (char c : dial_code) {
        if (std::isdigit(static_cast<unsigned char>(c))) dial_digits.push_back(c);
    }
    std::string national_digits;
    for (char c : raw_phone) {
        if (std::isdigit(static_cast<unsigned char>(c))) national_digits.push_back(c);
    }
    // Strip leading trunk zero if present (e.g., 0712345678 -> 712345678)
    while (national_digits.size() > 6 && national_digits.front() == '0') {
        national_digits.erase(national_digits.begin());
    }

    if (dial_digits.empty() || dial_digits.size() > 4) {
        return {false, "", national_digits, "INVALID_DIAL_CODE"};
    }
    std::string e164 = "+" + dial_digits + national_digits;
    std::size_t total_digits = dial_digits.size() + national_digits.size();
    if (national_digits.size() < 6 || total_digits < 8 || total_digits > 15) {
        return {false, e164, national_digits, "INVALID_PHONE_LENGTH"};
    }
    return {true, e164, national_digits, ""};
}

std::string sanitizePlainText(const std::string& input, std::size_t max_len, bool allow_newlines) {
    std::string out;
    out.reserve(std::min(input.size(), max_len));
    bool prev_space = true;
    bool in_tag = false;
    for (char c : input) {
        unsigned char uc = static_cast<unsigned char>(c);
        if (c == '<') { in_tag = true; continue; }
        if (c == '>') { in_tag = false; continue; }
        if (in_tag || c == '\0') continue;
        if (allow_newlines && c == '\n') {
            if (!out.empty() && out.back() != '\n') out.push_back('\n');
            prev_space = true;
        } else if (std::isspace(uc)) {
            if (!prev_space && !out.empty()) {
                out.push_back(' ');
                prev_space = true;
            }
        } else if (uc >= 0x20 && uc != 0x7F) {
            out.push_back(c);
            prev_space = false;
        }
        if (out.size() >= max_len) break;
    }
    while (!out.empty() && (out.back() == ' ' || out.back() == '\n')) {
        out.pop_back();
    }
    return out;
}

std::string sanitizeUsername(const std::string& input) {
    std::string out;
    out.reserve(std::min(input.size(), std::size_t(30)));
    for (char c : input) {
        unsigned char uc = static_cast<unsigned char>(c);
        char lower = static_cast<char>(std::tolower(uc));
        if ((lower >= 'a' && lower <= 'z') || (lower >= '0' && lower <= '9') || lower == '_' || lower == '.') {
            if (lower == '.' && !out.empty() && out.back() == '.') continue;
            out.push_back(lower);
        }
        if (out.size() >= 30) break;
    }
    while (!out.empty() && out.front() == '.') out.erase(out.begin());
    while (!out.empty() && out.back() == '.') out.pop_back();
    return out;
}

bool isValidUsername(const std::string& username) {
    if (username.size() < 3 || username.size() > 30) return false;
    if (username.front() == '.' || username.back() == '.') return false;
    bool prev_dot = false;
    for (char c : username) {
        bool ok = (c >= 'a' && c <= 'z') || (c >= '0' && c <= '9') || c == '_' || c == '.';
        if (!ok) return false;
        if (c == '.' && prev_dot) return false;
        prev_dot = (c == '.');
    }
    return true;
}

std::string extractUsernameFromEmail(const std::string& email) {
    auto at_pos = email.find('@');
    std::string prefix = (at_pos == std::string::npos) ? email : email.substr(0, at_pos);
    return sanitizeUsername(prefix);
}

AgeValidationResult validateMinimumAge(int birth_year, int birth_month, int birth_day,
                                       int now_year, int now_month, int now_day,
                                       int min_age) {
    if (birth_year < 1900 || birth_year > now_year) {
        return {false, 0, "INVALID_BIRTH_DATE"};
    }
    if (birth_month < 1 || birth_month > 12 || birth_day < 1 || birth_day > daysInMonth(birth_year, birth_month)) {
        return {false, 0, "INVALID_BIRTH_DATE"};
    }
    int age = now_year - birth_year;
    if (now_month < birth_month || (now_month == birth_month && now_day < birth_day)) {
        --age;
    }
    if (age < 0) return {false, 0, "FUTURE_BIRTH_DATE"};
    if (age < min_age) return {false, age, "AGE_UNDER_MINIMUM"};
    return {true, age, ""};
}

std::string sha256HexBytes(const uint8_t* data, std::size_t length) {
    uint32_t h[8] = {
        0x6a09e667u, 0xbb67ae85u, 0x3c6ef372u, 0xa54ff53au,
        0x510e527fu, 0x9b05688cu, 0x1f83d9abu, 0x5be0cd19u
    };

    std::size_t bit_len = length * 8ULL;
    std::size_t padded_len = ((length + 9 + 63) / 64) * 64;
    std::vector<uint8_t> buf(padded_len, 0);
    if (length > 0 && data != nullptr) {
        std::memcpy(buf.data(), data, length);
    }
    buf[length] = 0x80u;
    for (int i = 0; i < 8; ++i) {
        buf[padded_len - 1 - i] = static_cast<uint8_t>((bit_len >> (i * 8)) & 0xFFu);
    }

    uint32_t w[64];
    for (std::size_t offset = 0; offset < padded_len; offset += 64) {
        for (int i = 0; i < 16; ++i) {
            w[i] = (static_cast<uint32_t>(buf[offset + i * 4]) << 24) |
                   (static_cast<uint32_t>(buf[offset + i * 4 + 1]) << 16) |
                   (static_cast<uint32_t>(buf[offset + i * 4 + 2]) << 8) |
                   static_cast<uint32_t>(buf[offset + i * 4 + 3]);
        }
        for (int i = 16; i < 64; ++i) {
            uint32_t s0 = rotr(w[i - 15], 7) ^ rotr(w[i - 15], 18) ^ (w[i - 15] >> 3);
            uint32_t s1 = rotr(w[i - 2], 17) ^ rotr(w[i - 2], 19) ^ (w[i - 2] >> 10);
            w[i] = w[i - 16] + s0 + w[i - 7] + s1;
        }
        uint32_t a = h[0], b = h[1], c = h[2], d = h[3];
        uint32_t e = h[4], f = h[5], g = h[6], hh = h[7];
        for (int i = 0; i < 64; ++i) {
            uint32_t S1 = rotr(e, 6) ^ rotr(e, 11) ^ rotr(e, 25);
            uint32_t ch = (e & f) ^ ((~e) & g);
            uint32_t temp1 = hh + S1 + ch + K256[i] + w[i];
            uint32_t S0 = rotr(a, 2) ^ rotr(a, 13) ^ rotr(a, 22);
            uint32_t maj = (a & b) ^ (a & c) ^ (b & c);
            uint32_t temp2 = S0 + maj;
            hh = g; g = f; f = e; e = d + temp1;
            d = c; c = b; b = a; a = temp1 + temp2;
        }
        h[0] += a; h[1] += b; h[2] += c; h[3] += d;
        h[4] += e; h[5] += f; h[6] += g; h[7] += hh;
    }

    std::ostringstream oss;
    oss << std::hex << std::setfill('0');
    for (uint32_t word : h) {
        oss << std::setw(8) << word;
    }
    return oss.str();
}

std::string sha256Hex(const std::string& data) {
    return sha256HexBytes(reinterpret_cast<const uint8_t*>(data.data()), data.size());
}

RateLimitDecision evaluateOtpResendLimit(int resends_used_in_window,
                                         int64_t window_started_epoch_sec,
                                         int64_t last_sent_epoch_sec,
                                         int64_t now_epoch_sec,
                                         int max_resends_per_hour,
                                         int64_t min_cooldown_sec) {
    constexpr int64_t WINDOW_SECONDS = 3600;
    if (now_epoch_sec - window_started_epoch_sec >= WINDOW_SECONDS) {
        return {true, 0, max_resends_per_hour, ""};
    }
    int64_t elapsed_since_last = now_epoch_sec - last_sent_epoch_sec;
    if (last_sent_epoch_sec > 0 && elapsed_since_last < min_cooldown_sec) {
        return {false, min_cooldown_sec - elapsed_since_last,
                std::max(0, max_resends_per_hour - resends_used_in_window),
                "COOLDOWN_ACTIVE"};
    }
    if (resends_used_in_window >= max_resends_per_hour) {
        int64_t retry = std::max<int64_t>(1, WINDOW_SECONDS - (now_epoch_sec - window_started_epoch_sec));
        return {false, retry, 0, "HOURLY_RESEND_LIMIT_EXCEEDED"};
    }
    return {true, 0, max_resends_per_hour - resends_used_in_window, ""};
}

BotRiskAssessment assessBotBehavior(int ip_requests_last_5m,
                                    int device_requests_last_5m,
                                    int distinct_devices_on_ip_1h,
                                    int distinct_ips_on_device_1h,
                                    int64_t request_elapsed_ms,
                                    bool honeypot_triggered,
                                    bool nonce_replayed) {
    int score = 0;
    std::string reason = "OK";
    if (honeypot_triggered) {
        score += 90;
        reason = "HONEYPOT_TRIGGERED";
    }
    if (nonce_replayed) {
        score += 85;
        reason = "NONCE_REPLAYED";
    }
    if (request_elapsed_ms >= 0 && request_elapsed_ms < 250) {
        score += 35;
        if (reason == "OK") reason = "SUB_HUMAN_TIMING";
    }
    if (ip_requests_last_5m >= 8) {
        score += 40;
        if (reason == "OK") reason = "IP_VELOCITY_SPIKE";
    } else if (ip_requests_last_5m >= 5) {
        score += 20;
    }
    if (device_requests_last_5m >= 5) {
        score += 40;
        if (reason == "OK") reason = "DEVICE_VELOCITY_SPIKE";
    }
    if (distinct_devices_on_ip_1h >= 6) {
        score += 30;
        if (reason == "OK") reason = "DEVICE_ROTATION_DETECTED";
    }
    if (distinct_ips_on_device_1h >= 4) {
        score += 30;
        if (reason == "OK") reason = "IP_ROTATION_DETECTED";
    }
    score = std::min(score, 100);
    return {score, score >= 80, score >= 50, reason};
}

std::string sniffAllowedImageMime(const uint8_t* bytes, std::size_t length) {
    if (bytes == nullptr || length < 12) return "";
    // JPEG: FF D8 FF
    if (bytes[0] == 0xFF && bytes[1] == 0xD8 && bytes[2] == 0xFF) {
        return "image/jpeg";
    }
    // PNG: 89 50 4E 47 0D 0A 1A 0A
    if (bytes[0] == 0x89 && bytes[1] == 0x50 && bytes[2] == 0x4E && bytes[3] == 0x47 &&
        bytes[4] == 0x0D && bytes[5] == 0x0A && bytes[6] == 0x1A && bytes[7] == 0x0A) {
        return "image/png";
    }
    // WebP: RIFF....WEBP
    if (bytes[0] == 'R' && bytes[1] == 'I' && bytes[2] == 'F' && bytes[3] == 'F' &&
        bytes[8] == 'W' && bytes[9] == 'E' && bytes[10] == 'B' && bytes[11] == 'P') {
        return "image/webp";
    }
    return "";
}

int64_t calculateBackoffMillis(int attempt, int64_t base_ms, int64_t max_ms) {
    int clamped = std::clamp(attempt, 0, 8);
    int64_t val = base_ms * (1LL << clamped);
    return std::min(val, max_ms);
}

std::string maskErrorReference(const std::string& correlation_id) {
    std::string digest = sha256Hex("telefam-err:" + correlation_id);
    std::string code = digest.substr(0, 8);
    for (char& c : code) c = static_cast<char>(std::toupper(static_cast<unsigned char>(c)));
    return "TF-" + code;
}

RateLimitDecision evaluateContactsQuota(int hits_last_minute,
                                        int hits_last_hour,
                                        int hits_last_day,
                                        int max_per_min,
                                        int max_per_hour,
                                        int max_per_day) {
    if (hits_last_minute >= max_per_min) {
        return {false, 60, 0, "CONTACTS_MIN_LIMIT_REACHED"};
    }
    if (hits_last_hour >= max_per_hour) {
        return {false, 300, 0, "CONTACTS_HOUR_LIMIT_REACHED"};
    }
    if (hits_last_day >= max_per_day) {
        return {false, 3600, 0, "CONTACTS_DAY_LIMIT_REACHED"};
    }
    int rem_min = std::max(0, max_per_min - hits_last_minute);
    int rem_hour = std::max(0, max_per_hour - hits_last_hour);
    int rem_day = std::max(0, max_per_day - hits_last_day);
    int remaining = std::min(rem_min, std::min(rem_hour, rem_day));
    return {true, 0, remaining, "OK"};
}

namespace {
bool equalsIgnoreCase(const std::string& a, const std::string& b) {
    if (a.size() != b.size()) return false;
    for (std::size_t i = 0; i < a.size(); ++i) {
        if (std::tolower(static_cast<unsigned char>(a[i])) !=
            std::tolower(static_cast<unsigned char>(b[i]))) {
            return false;
        }
    }
    return true;
}
} // namespace

int computeNearbyScore(const std::string& my_country, const std::string& target_country,
                       const std::string& my_locale, const std::string& target_locale,
                       int my_tz_offset_min, int target_tz_offset_min) {
    int score = 0;
    if (!my_country.empty() && equalsIgnoreCase(my_country, target_country)) {
        score += 60;
    }
    if (!my_locale.empty() && equalsIgnoreCase(my_locale, target_locale)) {
        score += 20;
    }
    int diff = my_tz_offset_min - target_tz_offset_min;
    if (diff < 0) diff = -diff;
    if (diff <= 60) {
        score += 20;
    }
    return score;
}

} // namespace telefam::core

extern "C" {
int tf_is_valid_username(const char* username) {
    if (!username) return 0;
    return telefam::core::isValidUsername(username) ? 1 : 0;
}

int tf_validate_age_13_plus(int by, int bm, int bd, int ny, int nm, int nd) {
    return telefam::core::validateMinimumAge(by, bm, bd, ny, nm, nd, 13).valid ? 1 : 0;
}

int64_t tf_backoff_millis(int attempt) {
    return telefam::core::calculateBackoffMillis(attempt);
}

int tf_evaluate_otp_resend(int used, int64_t window_start, int64_t last_sent, int64_t now,
                           int64_t* retry_after_out, int* remaining_out) {
    auto d = telefam::core::evaluateOtpResendLimit(used, window_start, last_sent, now);
    if (retry_after_out) *retry_after_out = d.retry_after_seconds;
    if (remaining_out) *remaining_out = d.remaining_resends;
    return d.allowed ? 1 : 0;
}

int tf_assess_bot_score(int ip_5m, int dev_5m, int dist_dev_1h, int dist_ip_1h,
                        int64_t elapsed_ms, int honeypot, int replayed) {
    return telefam::core::assessBotBehavior(
        ip_5m, dev_5m, dist_dev_1h, dist_ip_1h, elapsed_ms, honeypot != 0, replayed != 0
    ).risk_score;
}

int tf_evaluate_contacts_quota(int per_min, int per_hour, int per_day) {
    return telefam::core::evaluateContactsQuota(per_min, per_hour, per_day).allowed ? 1 : 0;
}
}
