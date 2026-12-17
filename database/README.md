# Cơ sở dữ liệu

Thư mục này chứa schema, dữ liệu mẫu và script khởi tạo MariaDB cho ứng dụng HR-Payroll-Management.

## PRIMARY và SANDBOX

- **`hr_payroll_primary` là bắt buộc.** Ứng dụng xác thực tài khoản và kết nối vào PRIMARY khi đăng nhập, với mọi vai trò. Hãy tạo database này và nạp dữ liệu mẫu để dùng các tài khoản demo.
- **`hr_payroll_sandbox` là tùy chọn.** Chỉ cần tạo khi muốn tài khoản có vai trò `IT` chuyển sang môi trường thử nghiệm từ Dashboard. Nếu chưa có SANDBOX, ứng dụng vẫn đăng nhập và hoạt động trên PRIMARY; chức năng chuyển sang SANDBOX sẽ không dùng được.
- Hai database độc lập. Thay đổi dữ liệu ở môi trường này không tự sao chép sang môi trường kia.

## Cấu trúc thư mục

- `schema/`: định nghĩa các bảng MariaDB.
- `data/`: nguồn dữ liệu mẫu, gồm CSV và `accounts.sql`. Xem [data/README.md](data/README.md) để biết thứ tự cột và quy ước dữ liệu.
- `primary/`, `sandbox/`: script khởi tạo riêng cho từng database.
- `migrations/`: cập nhật cấu trúc database đã có.
- `tools/build_seed.py`: tạo các tệp `seed.sql` từ dữ liệu trong `data/`.

### Các script chính

- `primary/install.sql`, `sandbox/install.sql`: tạo database, bảng và nạp dữ liệu mẫu qua dòng lệnh. Không tự xóa bảng trước; nếu bảng đã tồn tại, script có thể dừng do trùng bảng hoặc dữ liệu.
- `primary/reset.sql`, `sandbox/reset.sql`: xóa toàn bộ bảng trong đúng database được chỉ định, không xóa database kia.
- `primary/hr_payroll_primary.sql`, `sandbox/hr_payroll_sandbox.sql`: tạo database và cấu trúc bảng rỗng, **có lệnh xóa các bảng cũ**. Cần nạp thêm `seed.sql` tương ứng nếu cần dữ liệu mẫu. Không chạy trên dữ liệu cần giữ.
- `primary/seed.sql`, `sandbox/seed.sql`: dữ liệu mẫu dạng INSERT, được sinh tự động. Không sửa trực tiếp; hãy sửa dữ liệu nguồn trong `data/` rồi chạy lại công cụ tạo seed.

## Khởi tạo bằng dòng lệnh

Các lệnh phải chạy từ thư mục `database/`. Dùng MariaDB/MySQL client và bảo đảm tài khoản có quyền tạo database, bảng và nạp dữ liệu.

### Khởi tạo PRIMARY (cần thiết)

```bash
mysql --local-infile=1 -u root -p < primary/install.sql
```

### Khởi tạo SANDBOX (chỉ khi cần môi trường thử nghiệm)

```bash
mysql --local-infile=1 -u root -p < sandbox/install.sql
```

`install.sql` dùng `SOURCE` và `LOAD DATA LOCAL INFILE`. Client phải nhận tùy chọn `--local-infile=1`; phía MariaDB cũng cần bật `local_infile` (có thể kiểm tra bằng `SHOW VARIABLES LIKE 'local_infile';`). Nếu server chưa bật, quản trị viên database có thể bật cấu hình này. Hai lệnh trên là hai lần khởi tạo độc lập; không cần chạy lệnh SANDBOX để ứng dụng dùng PRIMARY.

### Khởi tạo bằng phpMyAdmin

Lặp lại các bước dưới đây cho môi trường cần tạo. Để chạy ứng dụng, chỉ làm cho PRIMARY; làm thêm cho SANDBOX nếu cần dùng thử:

1. Mở phpMyAdmin, chọn **Import** tại trang chủ server, chưa chọn database.
2. Import `primary/hr_payroll_primary.sql` (hoặc script tương ứng trong `sandbox/`) để tạo database và bảng.
3. Import `primary/seed.sql` (hoặc `sandbox/seed.sql`) để nạp dữ liệu mẫu.

**Cảnh báo:** script `hr_payroll_*.sql` xóa các bảng cũ trong database đích trước khi tạo lại. Hãy sao lưu trước và chỉ dùng khi chấp nhận thay thế dữ liệu hiện có.

## Cập nhật dữ liệu mẫu

Các tệp seed được sinh từ `data/` bằng Python 3, không cần cài thư viện bổ sung. Từ thư mục gốc dự án, sau khi sửa CSV hoặc `data/accounts.sql`, chạy:

```bash
python database/tools/build_seed.py
```

Sau đó nhập lại seed của môi trường muốn cập nhật. Lưu ý seed chứa các lệnh INSERT: nếu bảng đã có dữ liệu tương ứng, có thể phát sinh lỗi trùng khóa. Muốn dựng lại toàn bộ dữ liệu mẫu, sao lưu dữ liệu cần giữ rồi tạo lại schema và nạp seed.

CSV không có dòng tiêu đề; giữ đúng thứ tự cột được ghi trong [data/README.md](data/README.md), lưu UTF-8 và dùng `\N` cho NULL. Các khóa ngoại trong một số CSV dựa vào số thứ tự dòng của dữ liệu liên quan; không chèn dòng vào giữa hoặc sắp xếp lại các dòng đó.

## Migration v10

Database cũ được tạo trước thay đổi email và hộp thư cần áp dụng `migrations/v10_email_notifications.sql` một lần trên **mỗi database hiện có** mà bạn định sử dụng. Script chứa lệnh `USE` riêng cho PRIMARY và SANDBOX; đọc và chạy đúng phần tương ứng. Sao lưu trước khi cập nhật. Database mới khởi tạo bằng các script hiện tại đã có schema mới, không cần chạy migration này.

## Tài khoản demo

Dữ liệu mẫu có 50 tài khoản: 1 Admin, 5 HR, 5 Kế toán, 20 IT, 9 Bảo vệ, 6 Lao công và 4 Vận hành. Tên đăng nhập nằm trong `data/accounts.sql`; ví dụ `admin_demo`. Mật khẩu ban đầu là `HrDemo@2026` (được lưu dạng hash BCrypt trong database). Chỉ dùng tài khoản này cho demo; hãy thay thông tin xác thực trước khi dùng dữ liệu thật.

## Kết nối ứng dụng và bảo mật

Ứng dụng đọc thông tin kết nối từ `src/main/resources/db.properties`. Tài khoản MariaDB trong cấu hình phải có quyền truy cập `hr_payroll_primary`; chỉ cấp quyền với `hr_payroll_sandbox` nếu cần dùng môi trường đó. Không cần một tệp cấu hình riêng cho SANDBOX vì ứng dụng chọn database theo môi trường trong phiên.

Phân quyền chuyển môi trường trong ứng dụng không thay thế quyền bảo vệ dữ liệu của MariaDB. Khi vận hành với dữ liệu thật, hãy dùng tài khoản MariaDB riêng với quyền tối thiểu cần thiết, tránh dùng `root`, và bảo vệ thông tin trong `db.properties`.