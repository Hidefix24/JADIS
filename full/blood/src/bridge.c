#include <jni.h>
#include <stdint.h>

static jmethodID method(JNIEnv *env, jobject host, const char *name, const char *signature) {
    if ((*env)->ExceptionCheck(env)) return NULL;
    jclass cls = (*env)->GetObjectClass(env, host);
    if (!cls) return NULL;
    jmethodID id = (*env)->GetMethodID(env, cls, name, signature);
    (*env)->DeleteLocalRef(env, cls);
    return id;
}

int32_t jadis_get(uint64_t e, uint64_t obj, int32_t key, int32_t index) {
    JNIEnv *env = (JNIEnv *)e;
    jobject host = (jobject)obj;
    jmethodID get = method(env, host, "get", "(II)I");
    if (!get) return 0;
    jint result = (*env)->CallIntMethod(env, host, get, key, index);
    return (*env)->ExceptionCheck(env) ? 0 : result;
}

void jadis_emit(uint64_t e, uint64_t obj, int32_t type, int32_t arg,
                int32_t action, int32_t style, const uint8_t *text, uint64_t len) {
    JNIEnv *env = (JNIEnv *)e;
    jobject host = (jobject)obj;
    jmethodID emit = method(env, host, "emit", "(IIIILjava/lang/String;)V");
    if (!emit || len > INT32_MAX || (len && !text)) return;
    if ((*env)->PushLocalFrame(env, 4) < 0) return;

    // Blood supplies UTF-8. NewStringUTF expects JNI modified UTF-8.
    jclass cls = (*env)->FindClass(env, "java/lang/String");
    if (!cls) goto done;
    jmethodID init = (*env)->GetMethodID(env, cls, "<init>", "([BLjava/lang/String;)V");
    if (!init) goto done;
    jstring charset = (*env)->NewStringUTF(env, "UTF-8");
    if (!charset) goto done;
    jbyteArray bytes = (*env)->NewByteArray(env, (jsize)len);
    if (!bytes) goto done;
    if (len) (*env)->SetByteArrayRegion(env, bytes, 0, (jsize)len, (const jbyte *)text);
    if ((*env)->ExceptionCheck(env)) goto done;
    jstring value = (*env)->NewObject(env, cls, init, bytes, charset);
    if (value) (*env)->CallVoidMethod(env, host, emit, type, arg, action, style, value);
done:
    (*env)->PopLocalFrame(env, NULL);
}
