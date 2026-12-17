package com.hrpayroll.dao;

import com.hrpayroll.model.DatabaseEnvironment;
import com.hrpayroll.util.DBConnection;
import com.hrpayroll.util.Session;
import java.sql.*;
import java.util.*;

/**
 * Thông báo nội bộ được lưu trong database của môi trường đang hoạt động.
 * Người dùng nghiệp vụ cùng làm việc trên PRIMARY; SANDBOX chỉ dành cho IT kiểm thử.
 */
public final class NotificationDAO {
    private NotificationDAO() {}

    public static final class Recipient {
        public final int id;
        public final String code, name, phone, email;
        public Recipient(int id, String code, String name, String phone, String email) {
            this.id=id; this.code=code; this.name=name; this.phone=phone; this.email=email;
        }
        @Override public String toString() { return name+" | "+phone+" | "+code; }
    }

    private static String currentEmployeeCode() throws SQLException {
        String sql="SELECT e.employee_code FROM accounts a JOIN employees e ON e.employee_id=a.employee_id "
                +"WHERE a.username=? AND a.account_status='ACTIVE'";
        try(Connection c=DBConnection.getConnection(); PreparedStatement ps=c.prepareStatement(sql)) {
            ps.setString(1, Session.getUsername());
            try(ResultSet rs=ps.executeQuery()) {
                if(!rs.next()) throw new SQLException("Tài khoản hiện tại chưa liên kết với nhân viên.");
                return rs.getString(1);
            }
        }
    }

    public static String currentSenderEmail() throws SQLException {
        String sql="SELECT e.email FROM accounts a JOIN employees e ON e.employee_id=a.employee_id "
                +"WHERE a.username=? AND a.account_status='ACTIVE' AND e.email IS NOT NULL AND TRIM(e.email)<>''";
        try(Connection c=DBConnection.getConnection(); PreparedStatement ps=c.prepareStatement(sql)) {
            ps.setString(1,Session.getUsername());
            try(ResultSet rs=ps.executeQuery()) {
                if(!rs.next()) throw new SQLException("Tài khoản chưa được liên kết với nhân viên có email.");
                return rs.getString(1);
            }
        }
    }

    public static List<Recipient> searchRecipients(String keyword) throws SQLException {
        String sql="SELECT employee_id,employee_code,full_name,phone,email FROM employees "
                +"WHERE employment_status='ACTIVE' AND (full_name LIKE ? OR phone LIKE ? OR employee_code LIKE ?) "
                +"ORDER BY full_name LIMIT 30";
        List<Recipient> out=new ArrayList<>();
        String q="%"+(keyword==null?"":keyword.trim())+"%";
        try(Connection c=DBConnection.getConnection(); PreparedStatement ps=c.prepareStatement(sql)) {
            ps.setString(1,q); ps.setString(2,q); ps.setString(3,q);
            try(ResultSet rs=ps.executeQuery()) {
                while(rs.next()) out.add(new Recipient(rs.getInt(1),rs.getString(2),rs.getString(3),rs.getString(4),rs.getString(5)));
            }
        }
        return out;
    }

    /** Gửi một bản ghi duy nhất vào database của môi trường đang hoạt động. */
    public static void send(int recipientId, String subject, String body) throws SQLException {
        String sql = "INSERT INTO notifications(sender_employee_id,recipient_employee_id,subject,message_body) "
                + "SELECT sender.employee_id, recipient.employee_id, ?, ? "
                + "FROM accounts a "
                + "JOIN employees sender ON sender.employee_id=a.employee_id "
                + "JOIN employees recipient ON recipient.employee_id=? "
                + "WHERE a.username=? AND a.account_status='ACTIVE' "
                + "AND sender.email IS NOT NULL AND TRIM(sender.email)<>'' "
                + "AND recipient.employment_status='ACTIVE'";
        try (Connection c = DBConnection.getConnection()) {
            c.setAutoCommit(false);
            try (PreparedStatement ps = c.prepareStatement(sql)) {
                ps.setString(1, subject.trim());
                ps.setString(2, body.trim());
                ps.setInt(3, recipientId);
                ps.setString(4, Session.getUsername());
                if (ps.executeUpdate() != 1) {
                    throw new SQLException("Không lưu được thông báo. Hãy kiểm tra liên kết nhân viên, email người gửi và trạng thái người nhận.");
                }
                c.commit();
            } catch (SQLException ex) {
                try { c.rollback(); } catch (SQLException rollback) { ex.addSuppressed(rollback); }
                throw ex;
            } finally {
                try { c.setAutoCommit(true); } catch (SQLException ignored) { }
            }
        }
    }

    /** Mỗi dòng: id, sender name/email, subject, sent_at, status, body, recipient name/email, environment. */
    public static List<Object[]> inbox() throws SQLException { return loadMessages(false); }
    public static List<Object[]> sent() throws SQLException { return loadMessages(true); }

    private static List<Object[]> loadMessages(boolean sent) throws SQLException {
        List<Object[]> out=new ArrayList<>();
        String code=currentEmployeeCode();
        String sql=sent
            ? "SELECT n.notification_id,s.full_name,s.email,n.subject,n.sent_at,n.read_at,n.message_body,r.full_name,r.email "
                +"FROM notifications n JOIN employees s ON s.employee_id=n.sender_employee_id "
                +"JOIN employees r ON r.employee_id=n.recipient_employee_id WHERE s.employee_code=? ORDER BY n.sent_at DESC"
            : "SELECT n.notification_id,s.full_name,s.email,n.subject,n.sent_at,n.read_at,n.message_body,r.full_name,r.email "
                +"FROM notifications n JOIN employees r ON r.employee_id=n.recipient_employee_id "
                +"JOIN employees s ON s.employee_id=n.sender_employee_id WHERE r.employee_code=? ORDER BY n.sent_at DESC";
        DatabaseEnvironment env=Session.getDatabaseEnvironment();
        if(env==null) throw new SQLException("Phiên đăng nhập chưa chọn môi trường dữ liệu.");
        try(Connection c=DBConnection.getConnection(env); PreparedStatement ps=c.prepareStatement(sql)) {
            ps.setString(1,code);
            try(ResultSet rs=ps.executeQuery()) {
                while(rs.next()) out.add(new Object[]{rs.getLong(1),rs.getString(2),rs.getString(3),rs.getString(4),
                    rs.getTimestamp(5),rs.getTimestamp(6)==null?"Chưa đọc":"Đã đọc",rs.getString(7),
                    rs.getString(8),rs.getString(9),env});
            }
        }
        return out;
    }

    public static void markRead(long id, DatabaseEnvironment env) throws SQLException {
        String sql="UPDATE notifications n JOIN employees e ON e.employee_id=n.recipient_employee_id "
                +"JOIN accounts a ON a.employee_id=e.employee_id SET n.read_at=COALESCE(n.read_at,NOW()) "
                +"WHERE n.notification_id=? AND a.username=?";
        try(Connection c=DBConnection.getConnection(env); PreparedStatement ps=c.prepareStatement(sql)) {
            ps.setLong(1,id); ps.setString(2,Session.getUsername()); ps.executeUpdate();
        }
    }
}
