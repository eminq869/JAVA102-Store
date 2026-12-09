package dao;   // hoặc package đúng của project JAV102JEANS

import java.sql.*;
import java.util.*;

public class VariantDAO {

    private static final String URL =
            "jdbc:sqlserver://localhost:1433;databaseName=du_an;encrypt=true;trustServerCertificate=true";
    private static final String USER = "sa";
    private static final String PASS = "123456"; // ← đổi mật khẩu của bạn

    private Connection getConn() throws Exception {
        Class.forName("com.microsoft.sqlserver.jdbc.SQLServerDriver");
        return DriverManager.getConnection(URL, USER, PASS);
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

    private Map<String, Object> mapVariant(ResultSet rs) throws SQLException {
        Map<String, Object> m = new HashMap<>();
        m.put("id", rs.getInt("id"));
        m.put("idSanPham", rs.getInt("id_san_pham"));
        m.put("tenSanPham", rs.getString("ten_san_pham"));
        m.put("idMauSac", rs.getInt("id_mau_sac"));
        m.put("tenMau", rs.getString("ten_mau"));
        m.put("idKichThuoc", rs.getInt("id_kich_thuoc"));
        m.put("tenSize", rs.getString("ten_size"));
        m.put("gia", rs.getDouble("gia"));
        m.put("soLuong", rs.getInt("so_luong"));
        m.put("moTa", rs.getString("mo_ta"));
        return m;
    }

    public List<Map<String, Object>> getAllVariants() {
        List<Map<String, Object>> list = new ArrayList<>();
        String sql = """
            SELECT ct.id, ct.id_san_pham, sp.ten AS ten_san_pham,
                   ct.id_mau_sac, ms.ten AS ten_mau,
                   ct.id_kich_thuoc, kt.ten AS ten_size,
                   ct.gia, ct.so_luong, ct.mo_ta
            FROM chi_tiet_san_pham_jean ct
            JOIN san_pham sp ON ct.id_san_pham = sp.id
            JOIN mau_sac ms ON ct.id_mau_sac = ms.id
            JOIN kich_thuoc kt ON ct.id_kich_thuoc = kt.id
            ORDER BY ct.id
            """;
        try (Connection c = getConn();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) list.add(mapVariant(rs));
        } catch (Exception e) {
            e.printStackTrace();
        }
        return list;
    }

    public List<Map<String, Object>> getVariantsByProduct(int idSanPham) {
        List<Map<String, Object>> list = new ArrayList<>();
        String sql = """
            SELECT ct.id, ct.id_san_pham, sp.ten AS ten_san_pham,
                   ct.id_mau_sac, ms.ten AS ten_mau,
                   ct.id_kich_thuoc, kt.ten AS ten_size,
                   ct.gia, ct.so_luong, ct.mo_ta
            FROM chi_tiet_san_pham_jean ct
            JOIN san_pham sp ON ct.id_san_pham = sp.id
            JOIN mau_sac ms ON ct.id_mau_sac = ms.id
            JOIN kich_thuoc kt ON ct.id_kich_thuoc = kt.id
            WHERE ct.id_san_pham = ?
            ORDER BY ct.id
            """;
        try (Connection c = getConn();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, idSanPham);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) list.add(mapVariant(rs));
        } catch (Exception e) {
            e.printStackTrace();
        }
        return list;
    }

    public Map<String, Object> findVariantById(int id) {
        String sql = """
            SELECT ct.id, ct.id_san_pham, sp.ten AS ten_san_pham,
                   ct.id_mau_sac, ms.ten AS ten_mau,
                   ct.id_kich_thuoc, kt.ten AS ten_size,
                   ct.gia, ct.so_luong, ct.mo_ta
            FROM chi_tiet_san_pham_jean ct
            JOIN san_pham sp ON ct.id_san_pham = sp.id
            JOIN mau_sac ms ON ct.id_mau_sac = ms.id
            JOIN kich_thuoc kt ON ct.id_kich_thuoc = kt.id
            WHERE ct.id = ?
            """;
        try (Connection c = getConn();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, id);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) return mapVariant(rs);
        } catch (Exception e) {
            e.printStackTrace();
        }
        return null;
    }

    public boolean insertVariant(int idSanPham, int idMau, int idSize,
                                 double gia, int soLuong, String moTa) {
        String sql = """
            INSERT INTO chi_tiet_san_pham_jean
            (id_san_pham, id_mau_sac, id_kich_thuoc, gia, so_luong, mo_ta, tao_boi, tao_luc)
            VALUES (?,?,?,?,?,?,1,GETDATE())
            """;
        try (Connection c = getConn();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, idSanPham);
            ps.setInt(2, idMau);
            ps.setInt(3, idSize);
            ps.setDouble(4, gia);
            ps.setInt(5, soLuong);
            ps.setString(6, moTa);
            return ps.executeUpdate() > 0;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    public boolean updateVariant(int id, int idSanPham, int idMau, int idSize,
                                 double gia, int soLuong, String moTa) {
        String sql = """
            UPDATE chi_tiet_san_pham_jean
            SET id_san_pham=?, id_mau_sac=?, id_kich_thuoc=?, gia=?, so_luong=?, mo_ta=?,
                cap_nhat_boi=1, cap_nhat_luc=GETDATE()
            WHERE id=?
            """;
        try (Connection c = getConn();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, idSanPham);
            ps.setInt(2, idMau);
            ps.setInt(3, idSize);
            ps.setDouble(4, gia);
            ps.setInt(5, soLuong);
            ps.setString(6, moTa);
            ps.setInt(7, id);
            return ps.executeUpdate() > 0;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    public boolean deleteVariant(int id) {
        String sql = "DELETE FROM chi_tiet_san_pham_jean WHERE id=?";
        try (Connection c = getConn();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    public List<Map<String, Object>> getMauSac() {
        return getDanhMuc("SELECT id, ten FROM mau_sac ORDER BY ten");
    }

    public List<Map<String, Object>> getKichThuoc() {
        return getDanhMuc("SELECT id, ten FROM kich_thuoc ORDER BY ten");
    }

    public List<Map<String, Object>> getSanPhamList() {
        return getDanhMuc("SELECT id, ten FROM san_pham ORDER BY ten");
    }

    public List<Map<String, Object>> searchVariants(Integer idSanPham, String keyword,
                                                    String idMau, String idSize,
                                                    int page, int pageSize) {
        List<Map<String, Object>> list = new ArrayList<>();
        int offset = (page - 1) * pageSize;

        StringBuilder sql = new StringBuilder("""
        SELECT ct.id, ct.id_san_pham, sp.ten AS ten_sp,
               ms.ten AS ten_mau, kt.ten AS ten_size,
               ct.gia, ct.so_luong, ct.mo_ta,
               ct.id_mau_sac, ct.id_kich_thuoc
        FROM chi_tiet_san_pham_jean ct
        JOIN san_pham sp ON ct.id_san_pham = sp.id
        LEFT JOIN mau_sac ms ON ct.id_mau_sac = ms.id
        LEFT JOIN kich_thuoc kt ON ct.id_kich_thuoc = kt.id
        WHERE 1=1
        """);

        List<Object> params = new ArrayList<>();

        if (idSanPham != null) {
            sql.append(" AND ct.id_san_pham = ?");
            params.add(idSanPham);
        }
        if (keyword != null && !keyword.trim().isEmpty()) {
            sql.append(" AND (sp.ten LIKE ? OR ms.ten LIKE ? OR kt.ten LIKE ? OR ct.mo_ta LIKE ?)");
            String kw = "%" + keyword.trim() + "%";
            params.add(kw); params.add(kw); params.add(kw); params.add(kw);
        }
        if (idMau != null && !idMau.isEmpty()) {
            sql.append(" AND ct.id_mau_sac = ?");
            params.add(Integer.parseInt(idMau));
        }
        if (idSize != null && !idSize.isEmpty()) {
            sql.append(" AND ct.id_kich_thuoc = ?");
            params.add(Integer.parseInt(idSize));
        }

        sql.append(" ORDER BY ct.id OFFSET ? ROWS FETCH NEXT ? ROWS ONLY");

        try (Connection c = getConn();
             PreparedStatement ps = c.prepareStatement(sql.toString())) {

            int idx = 1;
            for (Object p : params) ps.setObject(idx++, p);
            ps.setInt(idx++, offset);
            ps.setInt(idx, pageSize);

            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                Map<String, Object> m = new HashMap<>();
                m.put("id", rs.getInt("id"));
                m.put("idSanPham", rs.getInt("id_san_pham"));
                m.put("tenSanPham", rs.getString("ten_sp"));
                m.put("tenMau", rs.getString("ten_mau"));
                m.put("tenSize", rs.getString("ten_size"));
                m.put("gia", rs.getDouble("gia"));
                m.put("soLuong", rs.getInt("so_luong"));
                m.put("moTa", rs.getString("mo_ta"));
                list.add(m);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return list;
    }

    /** Đếm tổng biến thể theo bộ lọc */
    public int countVariants(Integer idSanPham, String keyword, String idMau, String idSize) {
        StringBuilder sql = new StringBuilder("""
        SELECT COUNT(*)
        FROM chi_tiet_san_pham_jean ct
        JOIN san_pham sp ON ct.id_san_pham = sp.id
        LEFT JOIN mau_sac ms ON ct.id_mau_sac = ms.id
        LEFT JOIN kich_thuoc kt ON ct.id_kich_thuoc = kt.id
        WHERE 1=1
        """);

        List<Object> params = new ArrayList<>();

        if (idSanPham != null) {
            sql.append(" AND ct.id_san_pham = ?");
            params.add(idSanPham);
        }
        if (keyword != null && !keyword.trim().isEmpty()) {
            sql.append(" AND (sp.ten LIKE ? OR ms.ten LIKE ? OR kt.ten LIKE ? OR ct.mo_ta LIKE ?)");
            String kw = "%" + keyword.trim() + "%";
            params.add(kw); params.add(kw); params.add(kw); params.add(kw);
        }
        if (idMau != null && !idMau.isEmpty()) {
            sql.append(" AND ct.id_mau_sac = ?");
            params.add(Integer.parseInt(idMau));
        }
        if (idSize != null && !idSize.isEmpty()) {
            sql.append(" AND ct.id_kich_thuoc = ?");
            params.add(Integer.parseInt(idSize));
        }

        try (Connection c = getConn();
             PreparedStatement ps = c.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) ps.setObject(i + 1, params.get(i));
            ResultSet rs = ps.executeQuery();
            if (rs.next()) return rs.getInt(1);
        } catch (Exception e) {
            e.printStackTrace();
        }
        return 0;
    }
}