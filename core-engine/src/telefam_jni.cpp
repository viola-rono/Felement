#include "telefam_core.hpp"

#ifdef __ANDROID__
#include <jni.h>
#include <string>

namespace {
std::string jstringToStd(JNIEnv* env, jstring value) {
    if (!value) return "";
    const char* chars = env->GetStringUTFChars(value, nullptr);
    std::string out = chars ? chars : "";
    if (chars) env->ReleaseStringUTFChars(value, chars);
    return out;
}
} // namespace

extern "C" {

JNIEXPORT jstring JNICALL
Java_com_telefam_company_core_TelefamNativeBridge_nativeNormalizePhone(
    JNIEnv* env, jobject /*thiz*/, jstring dialCode, jstring rawPhone) {
    auto res = telefam::core::normalizeAndValidatePhone(
        jstringToStd(env, dialCode), jstringToStd(env, rawPhone));
    return env->NewStringUTF((res.valid ? "OK|" : "ERR|") + (res.valid ? res.e164 : res.error_code));
}

JNIEXPORT jstring JNICALL
Java_com_telefam_company_core_TelefamNativeBridge_nativeSanitizePlainText(
    JNIEnv* env, jobject /*thiz*/, jstring input, jint maxLen, jboolean allowNewlines) {
    auto out = telefam::core::sanitizePlainText(
        jstringToStd(env, input), static_cast<std::size_t>(maxLen), allowNewlines == JNI_TRUE);
    return env->NewStringUTF(out.c_str());
}

JNIEXPORT jstring JNICALL
Java_com_telefam_company_core_TelefamNativeBridge_nativeSanitizeUsername(
    JNIEnv* env, jobject /*thiz*/, jstring input) {
    auto out = telefam::core::sanitizeUsername(jstringToStd(env, input));
    return env->NewStringUTF(out.c_str());
}

JNIEXPORT jboolean JNICALL
Java_com_telefam_company_core_TelefamNativeBridge_nativeIsValidUsername(
    JNIEnv* env, jobject /*thiz*/, jstring input) {
    return telefam::core::isValidUsername(jstringToStd(env, input)) ? JNI_TRUE : JNI_FALSE;
}

JNIEXPORT jboolean JNICALL
Java_com_telefam_company_core_TelefamNativeBridge_nativeValidateAge13Plus(
    JNIEnv* /*env*/, jobject /*thiz*/, jint by, jint bm, jint bd, jint ny, jint nm, jint nd) {
    return telefam::core::validateMinimumAge(by, bm, bd, ny, nm, nd, 13).valid ? JNI_TRUE : JNI_FALSE;
}

JNIEXPORT jstring JNICALL
Java_com_telefam_company_core_TelefamNativeBridge_nativeSha256Hex(
    JNIEnv* env, jobject /*thiz*/, jstring data) {
    auto out = telefam::core::sha256Hex(jstringToStd(env, data));
    return env->NewStringUTF(out.c_str());
}

JNIEXPORT jlong JNICALL
Java_com_telefam_company_core_TelefamNativeBridge_nativeBackoffMillis(
    JNIEnv* /*env*/, jobject /*thiz*/, jint attempt) {
    return static_cast<jlong>(telefam::core::calculateBackoffMillis(attempt));
}

JNIEXPORT jint JNICALL
Java_com_telefam_company_core_TelefamNativeBridge_nativeEvaluateContactsQuota(
    JNIEnv* /*env*/, jobject /*thiz*/, jint perMin, jint perHour, jint perDay) {
    auto decision = telefam::core::evaluateContactsQuota(perMin, perHour, perDay);
    if (decision.allowed) return 0;
    return static_cast<jint>(decision.retry_after_seconds);
}

} // extern "C"
#endif // __ANDROID__
