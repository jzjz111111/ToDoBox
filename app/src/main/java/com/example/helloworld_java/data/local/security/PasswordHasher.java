package com.example.helloworld_java.data.local.security;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;

/**
 * 密码摘要工具。
 *
 * <p>为什么不能存明文：SharedPreferences 是应用私有目录里的普通 XML 文件，
 * root 设备、备份、抓包都可能把它读走。存明文等于把用户密码写在纸上贴在手机上。</p>
 *
 * <p>做法：每个密码先生成一个随机盐（salt），把“盐 + 密码”一起算 SHA-256，
 * 存成 {@code 盐$摘要}。同一个密码每次注册得到的摘要都不同，
 * 攻击者也不能用“彩虹表”批量反推。</p>
 *
 * <p><b>局限</b>：这是教学用的最低标准。生产应用应使用 PBKDF2 / Argon2
 * （AndroidX Security 的 {@code EncryptedSharedPreferences} 也可以），
 * 因为单纯 SHA-256 计算太快，可被暴力枚举。</p>
 */
public final class PasswordHasher {

    private static final String SEPARATOR = "$";
    private static final int SALT_LENGTH = 16;

    private PasswordHasher() {
    }

    /** 生成 {@code 盐$摘要} 形式的可存储字符串 */
    public static String hash(String password) {
        byte[] salt = new byte[SALT_LENGTH];
        new SecureRandom().nextBytes(salt);
        return toHex(salt) + SEPARATOR + toHex(sha256(salt, password));
    }

    /** 校验密码；兼容历史遗留的明文记录 */
    public static boolean verify(String password, String stored) {
        if (password == null || stored == null || stored.isEmpty()) {
            return false;
        }
        int index = stored.indexOf(SEPARATOR);
        if (index < 0) {
            // 旧版本存的是明文：按明文比对，登录成功后再升级成摘要
            return stored.equals(password);
        }
        byte[] salt = fromHex(stored.substring(0, index));
        String expected = toHex(sha256(salt, password));
        return expected.equalsIgnoreCase(stored.substring(index + 1));
    }

    /** 这条记录是否已经是摘要格式（用于判断要不要在登录时升级旧数据） */
    public static boolean isHashed(String stored) {
        return stored != null && stored.indexOf(SEPARATOR) > 0;
    }

    private static byte[] sha256(byte[] salt, String password) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            digest.update(salt);
            digest.update(password.getBytes(StandardCharsets.UTF_8));
            return digest.digest();
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("设备不支持 SHA-256", e);
        }
    }

    private static String toHex(byte[] bytes) {
        StringBuilder sb = new StringBuilder(bytes.length * 2);
        for (byte b : bytes) {
            sb.append(Character.forDigit((b >> 4) & 0xF, 16));
            sb.append(Character.forDigit(b & 0xF, 16));
        }
        return sb.toString();
    }

    private static byte[] fromHex(String hex) {
        int length = hex.length() / 2;
        byte[] bytes = new byte[length];
        for (int i = 0; i < length; i++) {
            bytes[i] = (byte) Integer.parseInt(hex.substring(i * 2, i * 2 + 2), 16);
        }
        return bytes;
    }
}
