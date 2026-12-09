package com.example.helloworld_java;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

import com.example.helloworld_java.data.local.security.PasswordHasher;

import org.junit.Test;

/**
 * 密码摘要的单元测试：不需要手机，直接在 JVM 上跑。
 */
public class PasswordHasherTest {

    @Test
    public void 摘要可校验且不存明文() {
        String stored = PasswordHasher.hash("abc12345");

        assertTrue(PasswordHasher.isHashed(stored));
        assertFalse(stored.contains("abc12345"));
        assertTrue(PasswordHasher.verify("abc12345", stored));
    }

    @Test
    public void 密码错误时校验失败() {
        String stored = PasswordHasher.hash("abc12345");

        assertFalse(PasswordHasher.verify("abc123456", stored));
        assertFalse(PasswordHasher.verify("", stored));
        assertFalse(PasswordHasher.verify(null, stored));
    }

    @Test
    public void 同一个密码每次生成的摘要都不同() {
        // 因为每次都用新的随机盐；这正是盐的作用
        assertNotEquals(PasswordHasher.hash("abc12345"), PasswordHasher.hash("abc12345"));
    }

    @Test
    public void 兼容历史明文记录() {
        assertFalse(PasswordHasher.isHashed("old_pass"));
        assertTrue(PasswordHasher.verify("old_pass", "old_pass"));
        assertFalse(PasswordHasher.verify("wrong", "old_pass"));
    }
}
