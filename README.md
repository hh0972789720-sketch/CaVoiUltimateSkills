# CaVoiUltimateSkills

Plugin kỹ năng tối thượng cho máy chủ **Minecraft Paper 1.21.11** (Java 21).

## Cơ Chế Gắn & Kích Hoạt (Bắt Buộc)

- **Chỉ có thể gắn skill bằng lệnh `/skill <tên skill>`** (hoặc bấm trong GUI `/skill`).
- **Bắt buộc phải cầm vũ khí trên tay chính** (`*_SWORD`, `*_AXE`, `TRIDENT`, `MACE`, `BOW`, `CROSSBOW`). Nếu tay trống hoặc cầm vật phẩm thường, plugin sẽ từ chối gắn.
- **Chỉ chuột phải mới kích hoạt skill** trên vũ khí đã được gắn. Kiếm thường chưa gắn skill sẽ **không** tự kích hoạt kỹ năng.

### Danh Sách Lệnh Gắn Skill

| Lệnh | Tác dụng |
| --- | --- |
| `/skill vankiem` | Gắn **Vạn Kiếm Quy Tông** vào vũ khí đang cầm |
| `/skill thiendao` | Gắn **Thiên Đạo Giáng Lâm** vào vũ khí đang cầm |
| `/skill thuctu` | Gắn **Thức Tử** vào vũ khí đang cầm |
| `/skill voluong` | Gắn **Vô Lượng Không Sứ** vào vũ khí đang cầm |
| `/skill remove` | Gỡ kỹ năng khỏi vũ khí đang cầm trên tay |
| `/skill` hoặc `/skill gui` | Mở GUI 27 ô xem thông số & gắn nhanh vào vũ khí đang cầm |
| `/skill reload` | Tải lại `config.yml` và `skills.yml` (Admin) |
| `/skill toggle <skill>` | Bật/tắt nhanh từng kỹ năng (Admin) |
| `/skill resetcd [player]` | Xóa cooldown cho người chơi (Admin) |

## Cách Xuất Ra File `.jar` (Cực Nhanh)

### Cách 1: Double-click `build.bat` (Windows) hoặc chạy `./build.sh` (Linux/Mac)
1. Cài **JDK 21** và **Apache Maven**.
2. Giải nén thư mục dự án này.
3. Nhấp đúp `build.bat` (Windows) hoặc chạy `mvn clean package`.
4. Lấy file `target/CaVoiUltimateSkills-1.0.0.jar` thả vào thư mục `plugins/` của server Paper 1.21.11.

### Cách 2: Không cần cài Java/Maven (GitHub Actions)
1. Tạo 1 repository mới trên GitHub và upload toàn bộ thư mục dự án đã giải nén.
2. Vào tab **Actions** → chạy workflow **Build CaVoiUltimateSkills JAR**.
3. Sau ~20 giây, tải file **`CaVoiUltimateSkills-1.0.0.jar`** ở mục Artifacts!

> **Lưu ý về phiên bản Paper API:** `pom.xml` mặc định dùng `1.21.11-R0.1-SNAPSHOT`. Nếu kho PaperMC Maven báo không tìm thấy bản đó, chỉ cần sửa dòng `<paper.api.version>` trong `pom.xml` sang bản tương ứng (ví dụ `1.21.4-R0.1-SNAPSHOT` hoặc `1.21.8-R0.1-SNAPSHOT`).
