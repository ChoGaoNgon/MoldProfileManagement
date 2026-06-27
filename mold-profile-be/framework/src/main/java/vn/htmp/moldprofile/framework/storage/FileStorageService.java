package vn.htmp.moldprofile.framework.storage;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Path;

/**
 * Lưu trữ file theo đường dẫn tương đối dưới thư mục gốc cấu hình.
 * Side effects: ghi/xóa file trên đĩa. resolve() chống path-traversal.
 */
public interface FileStorageService {

    /** Ghi streaming vào {root}/{relativePath}, tạo thư mục cha. Trả số byte đã ghi. */
    long store(String relativePath, InputStream in) throws IOException;

    /** Trả Path tuyệt đối đã canonicalize; ném IllegalArgumentException nếu thoát root. */
    Path resolve(String relativePath);

    boolean delete(String relativePath);

    boolean exists(String relativePath);
}
