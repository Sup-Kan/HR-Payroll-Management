# Hệ thống quản lý nhân sự và tiền lương

Ứng dụng desktop viết bằng Java Swing, hỗ trợ quản lý hồ sơ nhân viên, chấm công, khen thưởng/kỷ luật, tính lương và báo cáo. Dữ liệu được lưu trong MariaDB qua JDBC.

## Chức năng

- **Nhân sự:** quản lý hồ sơ, phòng ban và chức vụ.
- **Chấm công:** ghi nhận, cập nhật và duyệt công; xem tổng hợp theo kỳ.
- **Khen thưởng / kỷ luật:** lập và theo dõi quyết định.
- **Tiền lương:** kiểm tra dữ liệu đầu vào, tính và lưu bảng lương; chốt hoặc mở lại kỳ lương.
- **Báo cáo:** tổng hợp thông tin nhân viên, chấm công và tiền lương.
- **Tài khoản và phân quyền:** quyền truy cập module được xác định theo vai trò.
- **Thông tin cá nhân và hộp thư:** xem thông tin của mình, gửi và nhận thư nội bộ.
- **Hai môi trường dữ liệu:** tất cả vai trò đăng nhập vào `PRIMARY`; chỉ tài khoản vai trò `IT` có thể chuyển sang `SANDBOX` để kiểm thử. Hai database hoạt động độc lập.

| Vai trò | Module chính |
|---|---|
| `ADMIN`, `IT` | Toàn bộ module |
| `HR` | Nhân viên, chấm công, khen thưởng/kỷ luật, báo cáo, danh mục, thông tin cá nhân, hộp thư |
| `ACCOUNTANT` | Tiền lương, báo cáo, thông tin cá nhân, hộp thư |
| `EMPLOYEE`, `SECURITY`, `CLEANER`, `OPERATOR` | Thông tin cá nhân, hộp thư |

## Công nghệ

- Java 11 trở lên, Java Swing
- Maven
- MariaDB và MariaDB JDBC Client 3.4.1
- BCrypt để xác minh và băm mật khẩu
- JUnit Jupiter 5.10.2 cho kiểm thử đơn vị

## Yêu cầu

- JDK 11 trở lên
- Maven 3.6 trở lên
- MariaDB/MySQL tương thích; có thể dùng MariaDB đi kèm XAMPP

## Cài đặt và chạy

### 1. Tạo database và dữ liệu mẫu

Để đăng nhập và sử dụng ứng dụng, cần khởi tạo database `hr_payroll_primary` và nạp dữ liệu mẫu tương ứng. Đây là môi trường mà ứng dụng kết nối ngay sau khi đăng nhập, bất kể vai trò.

`SANDBOX` là tùy chọn khi triển khai: chỉ cần khởi tạo `hr_payroll_sandbox` nếu muốn tài khoản vai trò `IT` chuyển sang đó để kiểm thử. Không có SANDBOX thì ứng dụng vẫn chạy với PRIMARY, nhưng thao tác chuyển sang SANDBOX sẽ không dùng được cho đến khi database này được tạo và cấu hình quyền truy cập.

Xem [hướng dẫn database](database/README.md) để chọn cách import bằng phpMyAdmin hoặc dòng lệnh, và lưu ý các script nào có thể xóa bảng cũ. Các tệp `hr_payroll_primary.sql` và `hr_payroll_sandbox.sql` tạo database cùng cấu trúc; cần nạp thêm `seed.sql` tương ứng nếu cần dữ liệu demo.

### 2. Cấu hình kết nối

Sao chép `src/main/resources/db.properties.example` thành `src/main/resources/db.properties`, sau đó điền thông tin máy MariaDB:

```properties
db.host=localhost
db.port=3306
db.user=ten_nguoi_dung
db.password=mat_khau
```

Tài khoản MariaDB trong `db.properties` phải truy cập được `hr_payroll_primary`. Chỉ cần cấp thêm quyền với `hr_payroll_sandbox` khi triển khai và sử dụng môi trường thử nghiệm. Không đưa `db.properties` hoặc mật khẩu thật lên Git.

### 3. Khởi chạy

Từ thư mục dự án, chạy:

```bash
mvn clean package
java -jar target/hr-payroll-management-1.0-SNAPSHOT.jar
```

Hoặc chạy lớp `com.hrpayroll.Main` từ IDE có hỗ trợ Maven. Đảm bảo MariaDB đang chạy và cấu hình kết nối chính xác.

## Tài khoản demo

Database mẫu có 50 tài khoản. Tên đăng nhập gồm `admin_demo` và các tên nhân viên không dấu nối bằng dấu gạch dưới; xem danh sách trong `database/data/accounts.sql`.

Mật khẩu ban đầu của tài khoản demo là `HrDemo@2026`. Đây là thông tin chỉ dùng cho dữ liệu demo; hãy đổi trước khi sử dụng dữ liệu thật.

Ứng dụng xác minh mật khẩu với hash BCrypt trong bảng `accounts`. Khi đăng nhập, mọi vai trò đều kết nối vào `PRIMARY`; vì vậy database này phải được tạo, nạp dữ liệu và truy cập được. `SANDBOX` không bắt buộc để chạy ứng dụng; chỉ cần nó nếu IT cần chuyển sang môi trường thử nghiệm. Chức năng chuyển môi trường trên Dashboard chỉ dành cho vai trò `IT`.

## Cấu trúc thư mục

```text
src/main/java/com/hrpayroll/
├── dao/        # Truy vấn và thao tác dữ liệu
├── model/      # Mô hình, vai trò và môi trường
├── service/    # Tính lương, chấm công và báo cáo
├── util/       # Kết nối database, phiên đăng nhập và tiện ích
└── view/       # Giao diện Swing

database/
├── schema/     # Định nghĩa bảng
├── data/       # Dữ liệu nguồn cho bộ dữ liệu mẫu
├── primary/    # Script khởi tạo môi trường chính
├── sandbox/    # Script khởi tạo môi trường thử nghiệm
├── migrations/ # Cập nhật database đã tồn tại
└── tools/      # Công cụ tạo dữ liệu seed
```

## Kiểm thử

Chạy các bài kiểm thử đơn vị bằng Maven:

```bash
mvn test
```

## Tài liệu liên quan

- [Chi tiết khởi tạo database và dữ liệu mẫu](database/README.md)
- [Danh sách cột dữ liệu mẫu](database/data/README.md)
- [Ghi chú thay đổi v15](CHANGELOG_v15.md)
- [Ghi chú thiết kế lại giao diện](UI_REDESIGN_NOTES.md)

## Lưu ý bảo mật

Phân quyền môi trường trong giao diện không thay thế quyền hạn ở MariaDB. Với môi trường có dữ liệu thật, nên tạo tài khoản MariaDB riêng, giới hạn quyền theo nhu cầu và không dùng `root`. Mật khẩu Primary trong cấu hình hoặc trong ứng dụng cũng không phải ranh giới bảo mật cho database.