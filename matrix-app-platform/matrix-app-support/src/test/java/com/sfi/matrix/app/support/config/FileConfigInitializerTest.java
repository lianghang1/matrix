package com.sfi.matrix.app.support.config;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * FileConfigInitializer 存储路径规范化的回归测试。
 *
 * <p>conflux local-plus 直接拼 basePath + objectKey，basePath 缺尾斜杠会拼出
 * {@code /opt/matrix/file-storagedefault/xxx} 这种被粘连的错误目录，文件落盘后
 * nginx internal location 按正确对象键找不到文件而 404。</p>
 *
 * @author lianghang
 */
class FileConfigInitializerTest {

    @Test
    void appendTrailingSlashWhenMissing() {
        assertEquals("/opt/matrix/file-storage/", FileConfigInitializer.normalizeBasePath("/opt/matrix/file-storage"));
    }

    @Test
    void keepTrailingSlashWhenPresent() {
        String path = "/opt/1panel/www/matrix-files/";
        assertEquals(path, FileConfigInitializer.normalizeBasePath(path));
    }

    @Test
    void blankPathUnchanged() {
        assertEquals("", FileConfigInitializer.normalizeBasePath(""));
        assertTrue(FileConfigInitializer.normalizeBasePath(null) == null);
    }
}
