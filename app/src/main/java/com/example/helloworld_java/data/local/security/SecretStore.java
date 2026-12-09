package com.example.helloworld_java.data.local.security;

import android.content.Context;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.Base64;
import android.util.Log;

import java.nio.charset.StandardCharsets;
import java.security.KeyStore;

import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

/**
 * 用 Android Keystore 里的密钥做对称加密，专门用来存“必须能还原成明文”的少量数据
 * （目前只有登录页的“记住密码”）。
 *
 * <p>为什么不能用 {@link PasswordHasher}：哈希是单向的，只能校验“密码对不对”，
 * 没法把密码还原出来填回输入框；“记住密码”需要的是可逆加密，两者用途不同。</p>
 *
 * <p>为什么密钥放在 Android Keystore 而不是存进 SharedPreferences：</p>
 * <ul>
 *   <li>Keystore 里的密钥由系统（TEE/StrongBox 或软件实现）保管，
 *       <b>应用进程只能“使用”它，无法读出密钥本身</b>；</li>
 *   <li>就算有人拿到了 SharedPreferences 文件，没有密钥也解不开密文；</li>
 *   <li>卸载应用 / 清除数据时密钥一起销毁，密文自然失效。</li>
 * </ul>
 *
 * <p>算法：AES/GCM/NoPadding。GCM 是“带认证的加密”（AEAD），
 * 除了保密，还能发现密文是否被篡改；每次加密由系统生成随机 IV，
 * 所以同一个密码每次加密结果都不同。存储格式为 Base64(IV + 密文)。</p>
 */
public final class SecretStore {

    private static final String TAG = "SecretStore";
    private static final String KEYSTORE_PROVIDER = "AndroidKeyStore";
    private static final String KEY_ALIAS = "todo_secret_store_key";
    private static final String TRANSFORMATION = "AES/GCM/NoPadding";
    /** GCM 推荐的 IV 长度：12 字节（96 位） */
    private static final int IV_LENGTH_BYTES = 12;
    /** GCM 认证标签长度：128 位 */
    private static final int TAG_LENGTH_BITS = 128;

    /** 密文前缀：用于区分“新格式（加密）”和“历史遗留的明文” */
    public static final String CIPHER_PREFIX = "enc:";

    private SecretStore() {
    }

    /**
     * 加密。
     *
     * @return {@code enc:} 开头的 Base64 字符串；失败返回 null（调用方需自行降级）
     */
    public static String encrypt(Context context, String plainText) {
        if (plainText == null) {
            return null;
        }
        try {
            SecretKey key = getOrCreateKey();
            Cipher cipher = Cipher.getInstance(TRANSFORMATION);
            cipher.init(Cipher.ENCRYPT_MODE, key);
            byte[] iv = cipher.getIV();
            byte[] cipherText = cipher.doFinal(plainText.getBytes(StandardCharsets.UTF_8));

            byte[] combined = new byte[iv.length + cipherText.length];
            System.arraycopy(iv, 0, combined, 0, iv.length);
            System.arraycopy(cipherText, 0, combined, iv.length, cipherText.length);
            return CIPHER_PREFIX + Base64.encodeToString(combined, Base64.NO_WRAP);
        } catch (Exception e) {
            Log.e(TAG, "加密失败", e);
            return null;
        }
    }

    /**
     * 解密。
     *
     * @return 明文；密文损坏、密钥失效（如换机、清数据）或格式不对时返回 null
     */
    public static String decrypt(Context context, String stored) {
        if (stored == null || !stored.startsWith(CIPHER_PREFIX)) {
            return null;
        }
        try {
            byte[] combined = Base64.decode(stored.substring(CIPHER_PREFIX.length()), Base64.NO_WRAP);
            if (combined.length <= IV_LENGTH_BYTES) {
                return null;
            }
            byte[] iv = new byte[IV_LENGTH_BYTES];
            byte[] cipherText = new byte[combined.length - IV_LENGTH_BYTES];
            System.arraycopy(combined, 0, iv, 0, IV_LENGTH_BYTES);
            System.arraycopy(combined, IV_LENGTH_BYTES, cipherText, 0, cipherText.length);

            Cipher cipher = Cipher.getInstance(TRANSFORMATION);
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), new GCMParameterSpec(TAG_LENGTH_BITS, iv));
            byte[] plain = cipher.doFinal(cipherText);
            return new String(plain, StandardCharsets.UTF_8);
        } catch (Exception e) {
            Log.e(TAG, "解密失败", e);
            return null;
        }
    }

    /**
     * 取出 Keystore 里的密钥；第一次使用时生成。
     *
     * <p>不加用户认证要求（{@code setUserAuthenticationRequired}），
     * 否则每次读取都要指纹/密码，会破坏“自动填充密码”的体验。</p>
     */
    private static SecretKey getOrCreateKey() throws Exception {
        KeyStore keyStore = KeyStore.getInstance(KEYSTORE_PROVIDER);
        keyStore.load(null);
        KeyStore.Entry entry = keyStore.getEntry(KEY_ALIAS, null);
        if (entry instanceof KeyStore.SecretKeyEntry) {
            return ((KeyStore.SecretKeyEntry) entry).getSecretKey();
        }

        KeyGenerator keyGenerator = KeyGenerator.getInstance(
                KeyProperties.KEY_ALGORITHM_AES, KEYSTORE_PROVIDER);
        keyGenerator.init(new KeyGenParameterSpec.Builder(
                KEY_ALIAS, KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                // 强制每次加密使用系统生成的随机 IV（GCM 复用 IV 会直接泄露明文）
                .setRandomizedEncryptionRequired(true)
                .build());
        return keyGenerator.generateKey();
    }
}
