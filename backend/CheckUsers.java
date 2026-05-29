import java.sql.*;
public class CheckUsers {
  public static void main(String[] args) throws Exception {
    String url = "jdbc:mysql://127.0.0.1:3306/graphrag?useUnicode=true&characterEncoding=utf8&serverTimezone=Asia/Shanghai&useSSL=false";
    String user = "root";
    String password = "Nian19861013.";
    Class.forName("com.mysql.cj.jdbc.Driver");
    try (Connection conn = DriverManager.getConnection(url, user, password)) {
      try (PreparedStatement countPs = conn.prepareStatement("select count(*) from sys_user"); ResultSet countRs = countPs.executeQuery()) {
        if (countRs.next()) {
          System.out.println("COUNT=" + countRs.getInt(1));
        }
      }
      try (PreparedStatement ps = conn.prepareStatement("select id, username, status from sys_user order by create_time desc"); ResultSet rs = ps.executeQuery()) {
        while (rs.next()) {
          System.out.println(rs.getLong("id") + "\t" + rs.getString("username") + "\t" + rs.getInt("status"));
        }
      }
    }
  }
}
