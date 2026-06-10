-- ============================================================
--  HUST – Hệ thống Quản lý Phòng học
--  Lược đồ + dữ liệu phòng ban đầu cho MySQL
--
--  Ứng dụng tự tạo database "hust_rooms" và các bảng RỖNG, nhưng KHÔNG
--  tự chèn dữ liệu. Hãy chạy file này MỘT LẦN để có sẵn danh sách phòng
--  (hoặc tự thêm phòng trong MySQL Workbench). Các đơn đăng ký do người
--  dùng tạo trong app — không cần nhập tay ở đây.
--
--  Chạy trong Workbench: File ▸ Open SQL Script ▸ chọn file này ▸ bấm ⚡
--  Hoặc dòng lệnh:        mysql -u root -p < schema.sql
-- ============================================================

CREATE DATABASE IF NOT EXISTS hust_rooms
  CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE hust_rooms;

-- -------------------- Bảng phòng --------------------
CREATE TABLE IF NOT EXISTS rooms (
  id         VARCHAR(20)  PRIMARY KEY,
  name       VARCHAR(50)  NOT NULL,
  campus     VARCHAR(100) NOT NULL,
  type       VARCHAR(50)  NOT NULL,
  capacity   INT          NOT NULL,
  facilities VARCHAR(255)
) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

-- -------------------- Bảng đơn đăng ký --------------------
CREATE TABLE IF NOT EXISTS bookings (
  id            VARCHAR(20) PRIMARY KEY,
  ho_ten        VARCHAR(100),
  email         VARCHAR(120),
  dien_thoai    VARCHAR(20),
  don_vi        VARCHAR(120),
  noi_dung      VARCHAR(255),
  loai_phong    VARCHAR(50),
  room_id       VARCHAR(20),
  ngay_su_dung  DATE,
  ca_su_dung    VARCHAR(50),
  ly_do         TEXT,
  status        VARCHAR(20),          -- PENDING | APPROVED | REJECTED | CANCELLED
  reject_reason TEXT NULL,
  submitted_at  DATE,
  processed_at  DATE NULL,
  CONSTRAINT fk_room FOREIGN KEY (room_id) REFERENCES rooms(id)
) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

-- -------------------- Dữ liệu mẫu phòng --------------------
INSERT IGNORE INTO rooms (id, name, campus, type, capacity, facilities) VALUES
  ('A101', 'A.101', 'Tòa C1 – Đại Cồ Việt', 'Giảng đường',   60,  'Máy chiếu, bảng trắng, micro'),
  ('A201', 'A.201', 'Tòa C1 – Đại Cồ Việt', 'Giảng đường',   80,  'Máy chiếu, âm thanh, điều hòa'),
  ('B101', 'B.101', 'Tòa C1 – Đại Cồ Việt', 'Giảng đường',   40,  'Máy chiếu, bảng phấn'),
  ('C201', 'C.201', 'Tòa D3 – Đại Cồ Việt', 'Phòng máy tính', 30, '30 máy tính, máy chiếu, internet tốc độ cao'),
  ('C202', 'C.202', 'Tòa D3 – Đại Cồ Việt', 'Phòng máy tính', 30, '30 máy tính, máy chiếu, internet tốc độ cao'),
  ('D301', 'D.301', 'Tòa D3 – Đại Cồ Việt', 'Giảng đường',  100, 'Máy chiếu HD, âm thanh, điều hòa, camera');
