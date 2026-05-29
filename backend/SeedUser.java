import java.sql.*;
public class SeedUser {
  public static void main(String[] args) throws Exception {
    String url = "jdbc:mysql://127.0.0.1:3306/graphrag?useUnicode=true&characterEncoding=utf8&serverTimezone=Asia/Shanghai&useSSL=false";
    String user = "root";
    String password = "Nian19861013.";
    Class.forName("com.mysql.cj.jdbc.Driver");
    try (Connection conn = DriverManager.getConnection(url, user, password)) {
      String sql = "INSERT INTO sys_user (id, username, password, email, phone, status, create_time, update_time) " +
          "VALUES (?, ?, ?, ?, ?, ?, NOW(), NOW()) " +
          "ON DUPLICATE KEY UPDATE password = VALUES(password), email = VALUES(email), phone = VALUES(phone), status = VALUES(status), update_time = NOW()";
      try (PreparedStatement ps = conn.prepareStatement(sql)) {
        ps.setLong(1, 1001L);
        ps.setString(2, "rookie");
        ps.setString(3, "123456");
        ps.setString(4, "rookie@example.com");
        ps.setString(5, "13800001234");
        ps.setInt(6, 1);
        ps.executeUpdate();
      }
      try (PreparedStatement ps = conn.prepareStatement("select id, username, status from sys_user where username = ?")) {
        ps.setString(1, "rookie");
        try (ResultSet rs = ps.executeQuery()) {
          while (rs.next()) {
            System.out.println(rs.getLong("id") + "\t" + rs.getString("username") + "\t" + rs.getInt("status"));
          }
        }
      }
    }
  }
}
