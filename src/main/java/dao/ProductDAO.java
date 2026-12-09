package dao;

import java.sql.*;
import java.util.*;

public class ProductDAO {

    private static final String URL =
            "jdbc:sqlserver://localhost:1433;databaseName=du_an;encrypt=true;trustServerCertificate=true";
    private static final String USER = "sa";
    private static final String PASS = "123456"; // ← đổi mật khẩu

    private Connection getConn() throws Exception {
        Class.forName("com.microsoft.sqlserver.jdbc.SQLServerDriver");
        return DriverManager.getConnection(URL, USER, PASS);
    }

    public List<Map<String, Object>> getAll() {
        List<Map<String, Object>> list = new ArrayList<>();
        String sql = """
            SELECT sp.id, sp.ten, th.ten AS thuong_hieu, cl.ten AS chat_lieu,
                   COUNT(ct.id) AS so_bien_the,
                   COALESCE(SUM(ct.so_luong), 0) AS tong_ton,
                   COALESCE(MIN(ct.gia), 0) AS gia_min
            FROM san_pham sp
            LEFT JOIN thuong_hieu th ON sp.id_thuong_hieu = th.id
            LEFT JOIN chat_lieu cl ON sp.id_chat_lieu = cl.id
            LEFT JOIN chi_tiet_san_pham_jean ct ON ct.id_san_pham = sp.id
            GROUP BY sp.id, sp.ten, th.ten, cl.ten
            ORDER BY sp.id
            """;
        try (Connection c = getConn();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Map<String, Object> m = new HashMap<>();
                m.put("id", rs.getInt("id"));
                m.put("ten", rs.getString("ten"));
                m.put("thuongHieu", rs.getString("thuong_hieu"));
                m.put("chatLieu", rs.getString("chat_lieu"));
                m.put("soBienThe", rs.getInt("so_bien_the"));
                m.put("tongTon", rs.getInt("tong_ton"));
                m.put("giaMin", rs.getDouble("gia_min"));
                list.add(m);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return list;
    }

    public Map<String, Object> findById(int id) {
        String sql = """
            SELECT sp.id, sp.ten, sp.id_thuong_hieu, sp.id_chat_lieu,
                   th.ten AS thuong_hieu, cl.ten AS chat_lieu
            FROM san_pham sp
            LEFT JOIN thuong_hieu th ON sp.id_thuong_hieu = th.id
            LEFT JOIN chat_lieu cl ON sp.id_chat_lieu = cl.id
            WHERE sp.id = ?
            """;
        try (Connection c = getConn();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, id);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                Map<String, Object> m = new HashMap<>();
                m.put("id", rs.getInt("id"));
                m.put("ten", rs.getString("ten"));
                m.put("idThuongHieu", rs.getInt("id_thuong_hieu"));
                m.put("idChatLieu", rs.getInt("id_chat_lieu"));
                m.put("thuongHieu", rs.getString("thuong_hieu"));
                m.put("chatLieu", rs.getString("chat_lieu"));
                return m;
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return null;
    }

    public boolean insert(String ten, int idThuongHieu, int idChatLieu) {
        String sql = "INSERT INTO san_pham (id_thuong_hieu, id_chat_lieu, ten, tao_boi, tao_luc) VALUES (?,?,?,1,GETDATE())";
        try (Connection c = getConn();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, idThuongHieu);
            ps.setInt(2, idChatLieu);
            ps.setString(3, ten);
            return ps.executeUpdate() > 0;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    public boolean update(int id, String ten, int idThuongHieu, int idChatLieu) {
        String sql = "UPDATE san_pham SET ten=?, id_thuong_hieu=?, id_chat_lieu=?, cap_nhat_boi=1, cap_nhat_luc=GETDATE() WHERE id=?";
        try (Connection c = getConn();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, ten);
            ps.setInt(2, idThuongHieu);
            ps.setInt(3, idChatLieu);
            ps.setInt(4, id);
            return ps.executeUpdate() > 0;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    public boolean delete(int id) {
        String sql1 = "DELETE FROM chi_tiet_san_pham_jean WHERE id_san_pham=?";
        String sql2 = "DELETE FROM san_pham WHERE id=?";
        try (Connection c = getConn()) {
            c.setAutoCommit(false);
            try (PreparedStatement ps1 = c.prepareStatement(sql1);
                 PreparedStatement ps2 = c.prepareStatement(sql2)) {
                ps1.setInt(1, id);
                ps1.executeUpdate();
                ps2.setInt(1, id);
                boolean ok = ps2.executeUpdate() > 0;
                c.commit();
                return ok;
            } catch (Exception e) {
                c.rollback();
                e.printStackTrace();
                return false;
            }
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    public List<Map<String, Object>> getThuongHieu() {
        return getDanhMuc("SELECT id, ten FROM thuong_hieu ORDER BY ten");
    }

    public List<Map<String, Object>> getChatLieu() {
        return getDanhMuc("SELECT id, ten FROM chat_lieu ORDER BY ten");
    }

    private List<Map<String, Object>> getDanhMuc(String sql) {
        List<Map<String, Object>> list = new ArrayList<>();
        try (Connection c = getConn();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Map<String, Object> m = new HashMap<>();
                m.put("id", rs.getInt("id"));
                m.put("ten", rs.getString("ten"));
                list.add(m);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return list;
    }

    public List<Map<String, Object>> search(String keyword, String idThuongHieu, String idChatLieu,
                                            String trangThai, int page, int pageSize) {
        List<Map<String, Object>> list = new ArrayList<>();
        int offset = (page - 1) * pageSize;

        StringBuilder sql = new StringBuilder("""
        SELECT sp.id, sp.ten, th.ten AS thuong_hieu, cl.ten AS chat_lieu,
               COUNT(ct.id) AS so_bien_the,
               COALESCE(SUM(ct.so_luong), 0) AS tong_ton,
               COALESCE(MIN(ct.gia), 0) AS gia_min
        FROM san_pham sp
        LEFT JOIN thuong_hieu th ON sp.id_thuong_hieu = th.id
        LEFT JOIN chat_lieu cl ON sp.id_chat_lieu = cl.id
        LEFT JOIN chi_tiet_san_pham_jean ct ON ct.id_san_pham = sp.id
        WHERE 1=1
        """);

        List<Object> params = new ArrayList<>();

        if (keyword != null && !keyword.trim().isEmpty()) {
            sql.append(" AND (sp.ten LIKE ? OR CAST(sp.id AS VARCHAR) LIKE ?)");
            String kw = "%" + keyword.trim() + "%";
            params.add(kw);
            params.add(kw);
        }
        if (idThuongHieu != null && !idThuongHieu.isEmpty()) {
            sql.append(" AND sp.id_thuong_hieu = ?");
            params.add(Integer.parseInt(idThuongHieu));
        }
        if (idChatLieu != null && !idChatLieu.isEmpty()) {
            sql.append(" AND sp.id_chat_lieu = ?");
            params.add(Integer.parseInt(idChatLieu));
        }

        sql.append(" GROUP BY sp.id, sp.ten, th.ten, cl.ten");

        if ("1".equals(trangThai)) {
            sql.append(" HAVING COALESCE(SUM(ct.so_luong), 0) > 0");
        } else if ("0".equals(trangThai)) {
            sql.append(" HAVING COALESCE(SUM(ct.so_luong), 0) = 0");
        }

        sql.append(" ORDER BY sp.id OFFSET ? ROWS FETCH NEXT ? ROWS ONLY");

        try (Connection c = getConn();
             PreparedStatement ps = c.prepareStatement(sql.toString())) {

            int idx = 1;
            for (Object p : params) {
                ps.setObject(idx++, p);
            }
            ps.setInt(idx++, offset);
            ps.setInt(idx, pageSize);

            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                Map<String, Object> m = new HashMap<>();
                m.put("id", rs.getInt("id"));
                m.put("ten", rs.getString("ten"));
                m.put("thuongHieu", rs.getString("thuong_hieu"));
                m.put("chatLieu", rs.getString("chat_lieu"));
                m.put("soBienThe", rs.getInt("so_bien_the"));
                m.put("tongTon", rs.getInt("tong_ton"));
                m.put("giaMin", rs.getDouble("gia_min"));
                list.add(m);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return list;
    }

    public int countSearch(String keyword, String idThuongHieu, String idChatLieu, String trangThai) {
        StringBuilder sql = new StringBuilder("""
        SELECT COUNT(*) FROM (
            SELECT sp.id
            FROM san_pham sp
            LEFT JOIN thuong_hieu th ON sp.id_thuong_hieu = th.id
            LEFT JOIN chat_lieu cl ON sp.id_chat_lieu = cl.id
            LEFT JOIN chi_tiet_san_pham_jean ct ON ct.id_san_pham = sp.id
            WHERE 1=1
        """);

        List<Object> params = new ArrayList<>();

        if (keyword != null && !keyword.trim().isEmpty()) {
            sql.append(" AND (sp.ten LIKE ? OR CAST(sp.id AS VARCHAR) LIKE ?)");
            String kw = "%" + keyword.trim() + "%";
            params.add(kw);
            params.add(kw);
        }
        if (idThuongHieu != null && !idThuongHieu.isEmpty()) {
            sql.append(" AND sp.id_thuong_hieu = ?");
            params.add(Integer.parseInt(idThuongHieu));
        }
        if (idChatLieu != null && !idChatLieu.isEmpty()) {
            sql.append(" AND sp.id_chat_lieu = ?");
            params.add(Integer.parseInt(idChatLieu));
        }

        sql.append(" GROUP BY sp.id, sp.ten, th.ten, cl.ten");

        if ("1".equals(trangThai)) {
            sql.append(" HAVING COALESCE(SUM(ct.so_luong), 0) > 0");
        } else if ("0".equals(trangThai)) {
            sql.append(" HAVING COALESCE(SUM(ct.so_luong), 0) = 0");
        }

        sql.append(") t");

        try (Connection c = getConn();
             PreparedStatement ps = c.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            ResultSet rs = ps.executeQuery();
            if (rs.next()) return rs.getInt(1);
        } catch (Exception e) {
            e.printStackTrace();
        }
        return 0;
    }


    public int getNextId() {
        String sql = "SELECT ISNULL(MAX(id), 0) + 1 FROM san_pham";
        try (Connection c = getConn();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) return rs.getInt(1);
        } catch (Exception e) {
            e.printStackTrace();
        }
        return 1;
    }
}