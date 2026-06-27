package vn.htmp.moldprofile.framework.storage;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class LocalFileStorageServiceTest {

    @Test
    void store_then_read_roundtrip(@TempDir Path root) throws Exception {
        FileStorageService svc = new LocalFileStorageService(root.toString());
        byte[] payload = "hello-cad".getBytes(StandardCharsets.UTF_8);

        long written = svc.store("mold_cad/7/abc.stp", new ByteArrayInputStream(payload));

        assertEquals(payload.length, written);
        assertTrue(svc.exists("mold_cad/7/abc.stp"));
        assertArrayEquals(payload, Files.readAllBytes(svc.resolve("mold_cad/7/abc.stp")));
    }

    @Test
    void resolve_rejects_path_traversal(@TempDir Path root) {
        FileStorageService svc = new LocalFileStorageService(root.toString());
        assertThrows(IllegalArgumentException.class, () -> svc.resolve("../../etc/passwd"));
        assertThrows(IllegalArgumentException.class, () -> svc.resolve("mold_cad/../../secret"));
    }

    @Test
    void delete_removes_file(@TempDir Path root) throws Exception {
        FileStorageService svc = new LocalFileStorageService(root.toString());
        svc.store("a/b.stp", new ByteArrayInputStream(new byte[]{1, 2, 3}));
        assertTrue(svc.delete("a/b.stp"));
        assertFalse(svc.exists("a/b.stp"));
    }
}
