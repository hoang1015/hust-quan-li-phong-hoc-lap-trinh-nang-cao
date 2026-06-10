package hust;

import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Lớp lưu trữ MySQL cho hệ thống quản lý phòng học HUST.
 *
 * Cách dùng:
 *   1. Cài MySQL và tạo user (hoặc dùng root). KHÔNG cần tự tạo database/bảng:
 *      lớp này tự tạo "hust_rooms" + các bảng + dữ liệu mẫu trong lần chạy đầu.
 *   2. Sửa 3 thông số bên dưới (HOST/USER/PASS) cho khớp máy bạn.
 *   3. Thêm mysql-connector-j-x.x.x.jar vào classpath khi chạy:
 *        java  -cp ".;mysql-connector-j-9.4.0.jar"  hust.Main      (Windows)
 *        java  -cp ".:mysql-connector-j-9.4.0.jar"  hust.Main      (macOS/Linux)
 *
 * Nếu không kết nối được MySQL, app vẫn chạy bình thường bằng dữ liệu tạm
 * trong bộ nhớ (ENABLED tự chuyển thành false).
 */
public class Db {

    // ======== CẤU HÌNH – sửa cho khớp MySQL của bạn ========
    static final String HOST   = "jdbc:mysql://localhost:3306";
    static final String DBNAME = "hust_rooms";
    static final String USER   = "root";
    static final String PASS   = "hgggg1015";            // mật khẩu MySQL của bạn
    // ========================================================

    static final String PARAMS =
        "?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=Asia/Ho_Chi_Minh&characterEncoding=UTF-8";

    static boolean ENABLED = true;   // đặt = false để buộc chạy bằng bộ nhớ, bỏ qua MySQL
    static Connection conn;

    static boolean available() { return ENABLED && conn != null; }

    /** Mở kết nối; tự tạo database nếu chưa có. Trả về false (và tắt DB) nếu thất bại. */
    static boolean connect() {
        if (!ENABLED) return false;
        try {
            try { Class.forName("com.mysql.cj.jdbc.Driver"); } catch (Throwable ignored) {}
            // 1) Tạo database nếu chưa tồn tại
            try (Connection c0 = DriverManager.getConnection(HOST + "/" + PARAMS, USER, PASS);
                 Statement st = c0.createStatement()) {
                st.executeUpdate("CREATE DATABASE IF NOT EXISTS " + DBNAME
                        + " CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci");
            }
            // 2) Kết nối vào database
            conn = DriverManager.getConnection(HOST + "/" + DBNAME + PARAMS, USER, PASS);
            System.out.println("[DB] Đã kết nối MySQL: " + DBNAME);
            return true;
        } catch (Throwable t) {
            System.err.println("[DB] Không kết nối được MySQL → dùng dữ liệu tạm trong bộ nhớ. Lý do: " + t.getMessage());
            ENABLED = false;
            conn = null;
            return false;
        }
    }

    /** Tạo các bảng nếu chưa có. */
    static void ensureSchema() {
        if (!available()) return;
        try (Statement st = conn.createStatement()) {
            st.executeUpdate(
                "CREATE TABLE IF NOT EXISTS rooms (" +
                "  id VARCHAR(20) PRIMARY KEY," +
                "  name VARCHAR(50) NOT NULL," +
                "  campus VARCHAR(100) NOT NULL," +
                "  type VARCHAR(50) NOT NULL," +
                "  capacity INT NOT NULL," +
                "  facilities VARCHAR(255)" +
                ") CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci");
            st.executeUpdate(
                "CREATE TABLE IF NOT EXISTS bookings (" +
                "  id VARCHAR(20) PRIMARY KEY," +
                "  ho_ten VARCHAR(100)," +
                "  email VARCHAR(120)," +
                "  dien_thoai VARCHAR(20)," +
                "  don_vi VARCHAR(120)," +
                "  noi_dung VARCHAR(255)," +
                "  loai_phong VARCHAR(50)," +
                "  room_id VARCHAR(20)," +
                "  ngay_su_dung DATE," +
                "  ca_su_dung VARCHAR(50)," +
                "  ly_do TEXT," +
                "  status VARCHAR(20)," +
                "  reject_reason TEXT NULL," +
                "  submitted_at DATE," +
                "  processed_at DATE NULL," +
                "  CONSTRAINT fk_room FOREIGN KEY (room_id) REFERENCES rooms(id)" +
                ") CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci");
        } catch (SQLException e) {
            System.err.println("[DB] Lỗi tạo bảng: " + e.getMessage());
        }
    }

    /** Nếu bảng còn rỗng thì nạp dữ liệu mẫu (rooms trước, bookings sau vì có khóa ngoại). */
    static void seedIfEmpty(List<Main.Room> rooms, List<Main.Booking> bookings) {
        if (!available()) return;
        try {
            if (count("rooms") == 0)    for (Main.Room r : rooms)       insertRoom(r);
            if (count("bookings") == 0) for (Main.Booking b : bookings) insertBooking(b);
        } catch (SQLException e) {
            System.err.println("[DB] Lỗi nạp dữ liệu mẫu: " + e.getMessage());
        }
    }

    static int count(String table) throws SQLException {
        try (Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM " + table)) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }

    static void insertRoom(Main.Room r) {
        if (!available()) return;
        try (PreparedStatement ps = conn.prepareStatement(
                "INSERT INTO rooms(id,name,campus,type,capacity,facilities) VALUES(?,?,?,?,?,?)")) {
            ps.setString(1, r.id);
            ps.setString(2, r.name);
            ps.setString(3, r.campus);
            ps.setString(4, r.type);
            ps.setInt(5, r.capacity);
            ps.setString(6, r.facilities);
            ps.executeUpdate();
        } catch (SQLException e) {
            System.err.println("[DB] Lỗi thêm phòng " + r.id + ": " + e.getMessage());
        }
    }

    static List<Main.Room> loadRooms() {
        List<Main.Room> out = new ArrayList<>();
        if (!available()) return out;
        try (Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery("SELECT id,name,campus,type,capacity,facilities FROM rooms ORDER BY id")) {
            while (rs.next()) {
                out.add(new Main.Room(
                    rs.getString("id"), rs.getString("name"), rs.getString("campus"),
                    rs.getString("type"), rs.getInt("capacity"), rs.getString("facilities")));
            }
        } catch (SQLException e) {
            System.err.println("[DB] Lỗi đọc phòng: " + e.getMessage());
        }
        return out;
    }

    static List<Main.Booking> loadBookings() {
        List<Main.Booking> out = new ArrayList<>();
        if (!available()) return out;
        String sql = "SELECT id,ho_ten,email,dien_thoai,don_vi,noi_dung,loai_phong,room_id," +
                     "ngay_su_dung,ca_su_dung,ly_do,status,reject_reason,submitted_at,processed_at " +
                     "FROM bookings ORDER BY id";
        try (Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                Date ngay = rs.getDate("ngay_su_dung");
                Main.Booking b = new Main.Booking(
                    rs.getString("id"), rs.getString("ho_ten"), rs.getString("email"),
                    rs.getString("dien_thoai"), rs.getString("don_vi"), rs.getString("noi_dung"),
                    rs.getString("loai_phong"), rs.getString("room_id"),
                    ngay != null ? ngay.toLocalDate().toString() : "",
                    rs.getString("ca_su_dung"), rs.getString("ly_do"),
                    Main.Status.valueOf(rs.getString("status")));
                b.rejectReason = rs.getString("reject_reason");
                Date sub = rs.getDate("submitted_at");
                if (sub != null) b.submittedAt = sub.toLocalDate();
                Date proc = rs.getDate("processed_at");
                b.processedAt = proc != null ? proc.toLocalDate() : null;
                out.add(b);
            }
        } catch (SQLException e) {
            System.err.println("[DB] Lỗi đọc đơn: " + e.getMessage());
        }
        return out;
    }

    /** Thêm 1 đơn mới (gọi khi người dùng gửi đăng ký). */
    static void insertBooking(Main.Booking b) {
        if (!available()) return;
        String sql = "INSERT INTO bookings(id,ho_ten,email,dien_thoai,don_vi,noi_dung,loai_phong,room_id," +
                     "ngay_su_dung,ca_su_dung,ly_do,status,reject_reason,submitted_at,processed_at) " +
                     "VALUES(?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, b.id);
            ps.setString(2, b.hoTen);
            ps.setString(3, b.email);
            ps.setString(4, b.dienThoai);
            ps.setString(5, b.donVi);
            ps.setString(6, b.noiDung);
            ps.setString(7, b.loaiPhong);
            ps.setString(8, b.roomId);
            ps.setDate(9, toSqlDate(b.ngaySuDung));
            ps.setString(10, b.caSuDung);
            ps.setString(11, b.lyDo);
            ps.setString(12, b.status.name());
            if (b.rejectReason != null) ps.setString(13, b.rejectReason); else ps.setNull(13, Types.VARCHAR);
            ps.setDate(14, b.submittedAt != null ? Date.valueOf(b.submittedAt) : null);
            ps.setDate(15, b.processedAt != null ? Date.valueOf(b.processedAt) : null);
            ps.executeUpdate();
        } catch (SQLException e) {
            System.err.println("[DB] Lỗi thêm đơn " + b.id + ": " + e.getMessage());
        }
    }

    /** Cập nhật trạng thái 1 đơn (gọi khi duyệt / từ chối / thu hồi). */
    static void updateBookingStatus(Main.Booking b) {
        if (!available()) return;
        try (PreparedStatement ps = conn.prepareStatement(
                "UPDATE bookings SET status=?, reject_reason=?, processed_at=? WHERE id=?")) {
            ps.setString(1, b.status.name());
            if (b.rejectReason != null) ps.setString(2, b.rejectReason); else ps.setNull(2, Types.VARCHAR);
            ps.setDate(3, b.processedAt != null ? Date.valueOf(b.processedAt) : null);
            ps.setString(4, b.id);
            ps.executeUpdate();
        } catch (SQLException e) {
            System.err.println("[DB] Lỗi cập nhật đơn " + b.id + ": " + e.getMessage());
        }
    }

    static Date toSqlDate(String iso) {
        try { return Date.valueOf(LocalDate.parse(iso)); }
        catch (Exception e) { return null; }
    }
}
