package controller;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.io.PrintWriter;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Quan ly hoa don trong mot file, dung chung database va schema du_an.
 * Su dung URL /invoices. Can bo /invoices khoi annotation cua PageServlet de tranh trung mapping.
 *
 * Trang thai: 0=Da huy, 1=Cho xac nhan, 2=Da xac nhan, 3=Hoan thanh.
 */
@WebServlet(name = "InvoiceServlet", urlPatterns = "/invoices")
public class InvoiceServlet extends HttpServlet {

    private static final String URL =
            "jdbc:sqlserver://localhost:1433;databaseName=du_an;encrypt=true;trustServerCertificate=true";
    private static final String USER = "sa";
    private static final String PASS = "123"; // Doi neu SQL Server cua ban dung mat khau khac.

    private Connection getConn() throws SQLException {
        try {
            Class.forName("com.microsoft.sqlserver.jdbc.SQLServerDriver");
        } catch (ClassNotFoundException e) {
            throw new SQLException("Chua them Microsoft SQL Server JDBC Driver vao project.", e);
        }
        return DriverManager.getConnection(URL, USER, PASS);
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        req.setCharacterEncoding("UTF-8");
        resp.setCharacterEncoding("UTF-8");
        resp.setContentType("text/html;charset=UTF-8");

        String action = value(req.getParameter("action"), "list");
        String message = takeFlash(req.getSession());
        String messageType = (String) req.getSession().getAttribute("invoiceMessageType");
        req.getSession().removeAttribute("invoiceMessageType");

        PrintWriter out = resp.getWriter();
        try {
            if ("create".equals(action)) {
                renderCreate(req, out, message, messageType);
            } else if ("detail".equals(action)) {
                int id = positiveInt(req.getParameter("id"), "Mã hóa đơn không hợp lệ.");
                renderDetail(req, out, id, message, messageType);
            } else {
                renderList(req, out, message, messageType);
            }
        } catch (IllegalArgumentException e) {
            resp.sendError(HttpServletResponse.SC_BAD_REQUEST, e.getMessage());
        } catch (SQLException e) {
            log("Loi truy van hoa don", e);
            resp.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            renderError(req, out, "Không thể tải dữ liệu hóa đơn. Kiểm tra database, tài khoản SQL Server và JDBC Driver. " + safeSqlMessage(e));
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        req.setCharacterEncoding("UTF-8");
        String action = req.getParameter("action");
        try {
            if ("create".equals(action)) {
                int id = createInvoice(req);
                flash(req.getSession(), "Tạo hóa đơn #" + id + " thành công.", "success");
                resp.sendRedirect(req.getContextPath() + "/invoices?action=detail&id=" + id);
                return;
            }
            if ("confirm".equals(action) || "complete".equals(action) || "cancel".equals(action)) {
                int id = positiveInt(req.getParameter("id"), "Mã hóa đơn không hợp lệ.");
                int employeeId = positiveInt(req.getParameter("employeeId"), "Vui lòng chọn nhân viên thao tác.");
                changeStatus(id, employeeId, action);
                flash(req.getSession(), "Cập nhật hóa đơn #" + id + " thành công.", "success");
                resp.sendRedirect(req.getContextPath() + "/invoices?action=detail&id=" + id);
                return;
            }
            throw new IllegalArgumentException("Thao tác hóa đơn không hợp lệ.");
        } catch (IllegalArgumentException e) {
            flash(req.getSession(), e.getMessage(), "error");
        } catch (SQLException e) {
            log("Loi xu ly hoa don", e);
            flash(req.getSession(), safeSqlMessage(e), "error");
        }
        resp.sendRedirect(req.getContextPath() + "/invoices");
    }

    /* ---------------------------- TAO HOA DON ---------------------------- */
    private int createInvoice(HttpServletRequest req) throws SQLException {
        String customerName = required(req.getParameter("customerName"), "Vui lòng nhập tên khách hàng.");
        String phone = required(req.getParameter("phone"), "Vui lòng nhập số điện thoại.");
        String email = emptyToNull(req.getParameter("email"));
        String address = emptyToNull(req.getParameter("address"));
        String type = value(req.getParameter("type"), "Offline");
        String delivery = value(req.getParameter("delivery"), "Tại quầy");
        String note = emptyToNull(req.getParameter("note"));
        int employeeId = positiveInt(req.getParameter("employeeId"), "Vui lòng chọn nhân viên.");
        BigDecimal cashPaid = decimalOrZero(req.getParameter("cashPaid"), "Số tiền khách đưa không hợp lệ.");
        Integer voucherId = optionalPositiveInt(req.getParameter("voucherId"));

        if (!("Online".equals(type) || "Offline".equals(type))) {
            throw new IllegalArgumentException("Loại hóa đơn không hợp lệ.");
        }
        if (!("Giao".equals(delivery) || "Tại quầy".equals(delivery))) {
            throw new IllegalArgumentException("Hình thức nhận hàng không hợp lệ.");
        }

        String[] variantValues = req.getParameterValues("variantIds");
        String[] quantityValues = req.getParameterValues("quantities");
        if (variantValues == null || quantityValues == null || variantValues.length != quantityValues.length) {
            throw new IllegalArgumentException("Vui lòng thêm ít nhất một sản phẩm vào hóa đơn.");
        }

        // Gop cac dong trung bien the de tranh kiem tra ton kho sai.
        Map<Integer, Integer> items = new LinkedHashMap<>();
        for (int i = 0; i < variantValues.length; i++) {
            int variantId = positiveInt(variantValues[i], "Biến thể sản phẩm không hợp lệ.");
            int qty = positiveInt(quantityValues[i], "Số lượng phải lớn hơn 0.");
            items.merge(variantId, qty, Integer::sum);
        }
        if (items.isEmpty()) throw new IllegalArgumentException("Hóa đơn phải có sản phẩm.");

        try (Connection c = getConn()) {
            c.setAutoCommit(false);
            try {
                ensureActiveEmployee(c, employeeId);

                BigDecimal subtotal = BigDecimal.ZERO;
                Map<Integer, BigDecimal> prices = new LinkedHashMap<>();
                for (Map.Entry<Integer, Integer> item : items.entrySet()) {
                    String sql = "SELECT gia, so_luong FROM chi_tiet_san_pham_jean WITH (UPDLOCK, HOLDLOCK) WHERE id = ?";
                    try (PreparedStatement ps = c.prepareStatement(sql)) {
                        ps.setInt(1, item.getKey());
                        try (ResultSet rs = ps.executeQuery()) {
                            if (!rs.next()) throw new IllegalArgumentException("Không tìm thấy biến thể sản phẩm ID " + item.getKey() + ".");
                            int stock = rs.getInt("so_luong");
                            if (stock < item.getValue()) {
                                throw new IllegalArgumentException("Biến thể ID " + item.getKey() + " chỉ còn " + stock + " sản phẩm trong kho.");
                            }
                            BigDecimal price = rs.getBigDecimal("gia");
                            prices.put(item.getKey(), price);
                            subtotal = subtotal.add(price.multiply(BigDecimal.valueOf(item.getValue())));
                        }
                    }
                }

                BigDecimal discount = BigDecimal.ZERO;
                if (voucherId != null) {
                    discount = reserveVoucher(c, voucherId, subtotal);
                }
                BigDecimal payable = subtotal.subtract(discount).max(BigDecimal.ZERO);

                String insertInvoice = """
                    INSERT INTO hoa_don
                    (id_nhan_vien,id_voucher,ho_ten,so_dien_thoai,email,dia_chi,
                     tong_tien,so_tien_giam,so_tien_phai_tra,ngay_nhan,ngay_xac_nhan,
                     loai,ghi_chu,so_tien_khach_dua,ngay_hoan_thanh,hinh_thuc_nhan_hang,
                     tao_luc,tao_boi,trang_thai)
                    OUTPUT INSERTED.id
                    VALUES (?,?,?,?,?,?,?,?,?,GETDATE(),NULL,?,?,?,NULL,?,GETDATE(),?,1)
                    """;

                int invoiceId;
                try (PreparedStatement ps = c.prepareStatement(insertInvoice)) {
                    ps.setInt(1, employeeId);
                    if (voucherId == null) ps.setNull(2, java.sql.Types.INTEGER); else ps.setInt(2, voucherId);
                    ps.setNString(3, customerName);
                    ps.setString(4, phone);
                    ps.setString(5, email);
                    ps.setNString(6, address);
                    ps.setBigDecimal(7, subtotal);
                    ps.setBigDecimal(8, discount);
                    ps.setBigDecimal(9, payable);
                    ps.setString(10, type);
                    ps.setNString(11, note);
                    ps.setBigDecimal(12, cashPaid);
                    ps.setNString(13, delivery);
                    ps.setInt(14, employeeId);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) throw new SQLException("Không nhận được mã hóa đơn mới.");
                        invoiceId = rs.getInt(1);
                    }
                }

                String insertDetail = "INSERT INTO chi_tiet_hoa_don (id_chi_tiet_san_pham,id_hoa_don,so_luong,don_gia,tao_luc,tao_boi,trang_thai) VALUES (?,?,?,?,GETDATE(),?,1)";
                try (PreparedStatement ps = c.prepareStatement(insertDetail)) {
                    for (Map.Entry<Integer, Integer> item : items.entrySet()) {
                        ps.setInt(1, item.getKey());
                        ps.setInt(2, invoiceId);
                        ps.setInt(3, item.getValue());
                        ps.setBigDecimal(4, prices.get(item.getKey()));
                        ps.setInt(5, employeeId);
                        ps.addBatch();
                    }
                    ps.executeBatch();
                }

                addHistory(c, invoiceId, employeeId, 1, "Tạo hóa đơn");
                c.commit();
                return invoiceId;
            } catch (Exception e) {
                c.rollback();
                if (e instanceof SQLException) throw (SQLException) e;
                if (e instanceof IllegalArgumentException) throw (IllegalArgumentException) e;
                throw new SQLException("Không thể tạo hóa đơn.", e);
            } finally {
                c.setAutoCommit(true);
            }
        }
    }

    private BigDecimal reserveVoucher(Connection c, int voucherId, BigDecimal subtotal) throws SQLException {
        BigDecimal discount;
        String sql = "SELECT gia_tri,so_luong,so_tien_toi_thieu,loai,trang_thai,ngay_bat_dau,ngay_ket_thuc FROM voucher WITH (UPDLOCK,HOLDLOCK) WHERE id=?";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, voucherId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) throw new IllegalArgumentException("Voucher không tồn tại.");
                if (rs.getInt("trang_thai") != 1 || rs.getInt("so_luong") <= 0) {
                    throw new IllegalArgumentException("Voucher đã hết lượt hoặc đã bị khóa.");
                }
                Timestamp start = rs.getTimestamp("ngay_bat_dau");
                Timestamp end = rs.getTimestamp("ngay_ket_thuc");
                Timestamp now = new Timestamp(System.currentTimeMillis());
                if (start.after(now) || end.before(now)) throw new IllegalArgumentException("Voucher chưa bắt đầu hoặc đã hết hạn.");
                BigDecimal minimum = rs.getBigDecimal("so_tien_toi_thieu");
                if (subtotal.compareTo(minimum) < 0) throw new IllegalArgumentException("Đơn hàng chưa đạt giá trị tối thiểu của voucher.");

                BigDecimal value = rs.getBigDecimal("gia_tri");
                String type = rs.getString("loai");
                if ("PERCENT".equalsIgnoreCase(type)) {
                    discount = subtotal.multiply(value).divide(new BigDecimal("100"), 2, RoundingMode.HALF_UP);
                } else if ("FIXED".equalsIgnoreCase(type)) {
                    discount = value;
                } else {
                    throw new IllegalArgumentException("Loại voucher không được hỗ trợ.");
                }
                discount = discount.min(subtotal).max(BigDecimal.ZERO);
            }
        }

        try (PreparedStatement ps = c.prepareStatement("UPDATE voucher SET so_luong=so_luong-1,cap_nhat_luc=GETDATE() WHERE id=? AND so_luong>0 AND trang_thai=1")) {
            ps.setInt(1, voucherId);
            if (ps.executeUpdate() != 1) throw new IllegalArgumentException("Không thể giữ voucher này vì số lượng đã thay đổi.");
        }
        return discount;
    }

    /* ---------------------------- CAP NHAT TRANG THAI ---------------------------- */
    private void changeStatus(int invoiceId, int employeeId, String action) throws SQLException {
        try (Connection c = getConn()) {
            c.setAutoCommit(false);
            try {
                ensureActiveEmployee(c, employeeId);
                int currentStatus;
                Integer voucherId;
                try (PreparedStatement ps = c.prepareStatement("SELECT trang_thai,id_voucher FROM hoa_don WITH (UPDLOCK,HOLDLOCK) WHERE id=?")) {
                    ps.setInt(1, invoiceId);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) throw new IllegalArgumentException("Không tìm thấy hóa đơn.");
                        currentStatus = rs.getInt("trang_thai");
                        int v = rs.getInt("id_voucher");
                        voucherId = rs.wasNull() ? null : v;
                    }
                }

                int newStatus;
                String note;
                if ("confirm".equals(action)) {
                    if (currentStatus != 1) throw new IllegalArgumentException("Chỉ hóa đơn chờ xác nhận mới được xác nhận.");
                    newStatus = 2;
                    note = "Xác nhận hóa đơn";
                    try (PreparedStatement ps = c.prepareStatement("UPDATE hoa_don SET trang_thai=2,ngay_xac_nhan=GETDATE(),cap_nhat_luc=GETDATE(),cap_nhat_boi=? WHERE id=? AND trang_thai=1")) {
                        ps.setInt(1, employeeId);
                        ps.setInt(2, invoiceId);
                        if (ps.executeUpdate() != 1) throw new SQLException("Hóa đơn vừa được thay đổi bởi thao tác khác.");
                    }
                } else if ("complete".equals(action)) {
                    if (currentStatus != 2) throw new IllegalArgumentException("Chỉ hóa đơn đã xác nhận mới được hoàn thành.");
                    // Kiem tra va tru kho trong transaction; neu thieu hang thi rollback toan bo.
                    String lines = "SELECT id_chi_tiet_san_pham,SUM(so_luong) AS tong_sl FROM chi_tiet_hoa_don WHERE id_hoa_don=? GROUP BY id_chi_tiet_san_pham";
                    try (PreparedStatement ps = c.prepareStatement(lines)) {
                        ps.setInt(1, invoiceId);
                        try (ResultSet rs = ps.executeQuery()) {
                            boolean hasLine = false;
                            while (rs.next()) {
                                hasLine = true;
                                int variantId = rs.getInt("id_chi_tiet_san_pham");
                                int qty = rs.getInt("tong_sl");
                                try (PreparedStatement update = c.prepareStatement("UPDATE chi_tiet_san_pham_jean WITH (ROWLOCK) SET so_luong=so_luong-?,cap_nhat_luc=GETDATE(),cap_nhat_boi=? WHERE id=? AND so_luong>=?")) {
                                    update.setInt(1, qty);
                                    update.setInt(2, employeeId);
                                    update.setInt(3, variantId);
                                    update.setInt(4, qty);
                                    if (update.executeUpdate() != 1) throw new IllegalArgumentException("Không đủ tồn kho cho biến thể ID " + variantId + ". Hóa đơn chưa được hoàn thành.");
                                }
                            }
                            if (!hasLine) throw new IllegalArgumentException("Hóa đơn không có sản phẩm.");
                        }
                    }
                    newStatus = 3;
                    note = "Hoàn thành hóa đơn và trừ tồn kho";
                    try (PreparedStatement ps = c.prepareStatement("UPDATE hoa_don SET trang_thai=3,ngay_hoan_thanh=GETDATE(),cap_nhat_luc=GETDATE(),cap_nhat_boi=? WHERE id=? AND trang_thai=2")) {
                        ps.setInt(1, employeeId);
                        ps.setInt(2, invoiceId);
                        if (ps.executeUpdate() != 1) throw new SQLException("Hóa đơn vừa được thay đổi bởi thao tác khác.");
                    }
                } else { // cancel
                    if (currentStatus != 1 && currentStatus != 2) throw new IllegalArgumentException("Chỉ hóa đơn chưa hoàn thành mới được hủy.");
                    newStatus = 0;
                    note = "Hủy hóa đơn";
                    try (PreparedStatement ps = c.prepareStatement("UPDATE hoa_don SET trang_thai=0,cap_nhat_luc=GETDATE(),cap_nhat_boi=? WHERE id=? AND trang_thai IN (1,2)")) {
                        ps.setInt(1, employeeId);
                        ps.setInt(2, invoiceId);
                        if (ps.executeUpdate() != 1) throw new SQLException("Hóa đơn vừa được thay đổi bởi thao tác khác.");
                    }
                    // Voucher da duoc giu khi tao hoa don; tra lai neu huy.
                    if (voucherId != null) {
                        try (PreparedStatement ps = c.prepareStatement("UPDATE voucher SET so_luong=so_luong+1,cap_nhat_luc=GETDATE() WHERE id=?")) {
                            ps.setInt(1, voucherId);
                            ps.executeUpdate();
                        }
                    }
                }

                addHistory(c, invoiceId, employeeId, newStatus, note);
                c.commit();
            } catch (Exception e) {
                c.rollback();
                if (e instanceof SQLException) throw (SQLException) e;
                if (e instanceof IllegalArgumentException) throw (IllegalArgumentException) e;
                throw new SQLException("Không thể cập nhật trạng thái hóa đơn.", e);
            } finally {
                c.setAutoCommit(true);
            }
        }
    }

    private void ensureActiveEmployee(Connection c, int employeeId) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("SELECT 1 FROM nhan_vien WHERE id=? AND trang_thai=1")) {
            ps.setInt(1, employeeId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) throw new IllegalArgumentException("Nhân viên không tồn tại hoặc đang bị khóa.");
            }
        }
    }

    private void addHistory(Connection c, int invoiceId, int employeeId, int status, String note)
            throws SQLException {
        String sql = "INSERT INTO lich_su_hoa_don(id_hoa_don,id_nhan_vien,trang_thai_hoa_don,ghi_chu,tao_luc,tao_boi) VALUES(?,?,?,?,GETDATE(),?)";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, invoiceId);
            ps.setInt(2, employeeId);
            ps.setInt(3, status);
            ps.setNString(4, note);
            ps.setInt(5, employeeId);
            ps.executeUpdate();
        }
    }

    /* ---------------------------- RENDER DANH SACH ---------------------------- */
    private void renderList(HttpServletRequest req, PrintWriter out, String message, String messageType)
            throws SQLException {
        String keyword = value(req.getParameter("keyword"), "").trim();
        String status = value(req.getParameter("status"), "");
        List<Map<String, Object>> invoices = new ArrayList<>();

        StringBuilder sql = new StringBuilder("""
            SELECT hd.id,hd.ho_ten,hd.so_dien_thoai,hd.loai,hd.tong_tien,
                   hd.so_tien_giam,hd.so_tien_phai_tra,hd.tao_luc,hd.trang_thai,
                   nv.ho_ten AS ten_nhan_vien,COUNT(ct.id) AS so_dong
            FROM hoa_don hd
            LEFT JOIN nhan_vien nv ON nv.id=hd.id_nhan_vien
            LEFT JOIN chi_tiet_hoa_don ct ON ct.id_hoa_don=hd.id
            WHERE 1=1
            """);
        List<Object> params = new ArrayList<>();
        if (!keyword.isEmpty()) {
            sql.append(" AND (CAST(hd.id AS NVARCHAR(30)) LIKE ? OR hd.ho_ten LIKE ? OR hd.so_dien_thoai LIKE ?)");
            String kw = "%" + keyword + "%";
            params.add(kw); params.add(kw); params.add(kw);
        }
        if (!status.isEmpty()) {
            int st = positiveOrZero(status, -1);
            if (st >= 0 && st <= 3) {
                sql.append(" AND hd.trang_thai=?");
                params.add(st);
            }
        }
        sql.append(" GROUP BY hd.id,hd.ho_ten,hd.so_dien_thoai,hd.loai,hd.tong_tien,hd.so_tien_giam,hd.so_tien_phai_tra,hd.tao_luc,hd.trang_thai,nv.ho_ten ORDER BY hd.id DESC");

        try (Connection c = getConn(); PreparedStatement ps = c.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) ps.setObject(i + 1, params.get(i));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Map<String, Object> row = new LinkedHashMap<>();
                    row.put("id", rs.getInt("id"));
                    row.put("name", rs.getString("ho_ten"));
                    row.put("phone", rs.getString("so_dien_thoai"));
                    row.put("type", rs.getString("loai"));
                    row.put("total", rs.getBigDecimal("tong_tien"));
                    row.put("discount", rs.getBigDecimal("so_tien_giam"));
                    row.put("payable", rs.getBigDecimal("so_tien_phai_tra"));
                    row.put("created", rs.getTimestamp("tao_luc"));
                    row.put("status", rs.getInt("trang_thai"));
                    row.put("employee", rs.getString("ten_nhan_vien"));
                    row.put("lines", rs.getInt("so_dong"));
                    invoices.add(row);
                }
            }
        }

        pageStart(req, out, "Quản lý hóa đơn");
        out.println("<div class='page-heading'><div><div class='eyebrow'>QUẢN LÝ BÁN HÀNG</div><h2>Quản lý hóa đơn</h2><p class='muted'>Tra cứu, tạo mới và theo dõi tiến trình hóa đơn.</p></div><a class='btn btn-primary' href='" + req.getContextPath() + "/invoices?action=create'>＋ Tạo hóa đơn</a></div>");
        message(out, message, messageType);
        out.println("<section class='panel'><form class='toolbar' method='get' action='" + req.getContextPath() + "/invoices'>");
        out.println("<input class='search' type='text' name='keyword' value='" + esc(keyword) + "' placeholder='Tìm mã hóa đơn, khách hàng hoặc số điện thoại...'>");
        out.println("<select name='status'><option value=''>Tất cả trạng thái</option>");
        for (int i = 0; i <= 3; i++) out.println("<option value='" + i + "' " + (String.valueOf(i).equals(status) ? "selected" : "") + ">" + statusName(i) + "</option>");
        out.println("</select><button class='btn btn-primary' type='submit'>Tìm kiếm</button><a class='btn btn-light' href='" + req.getContextPath() + "/invoices'>Làm mới</a></form>");
        out.println("<div class='table-wrap'><table><thead><tr><th>Mã hóa đơn</th><th>Khách hàng</th><th>Điện thoại</th><th>Nhân viên</th><th>Loại</th><th>Số dòng SP</th><th>Tổng tiền</th><th>Phải trả</th><th>Ngày tạo</th><th>Trạng thái</th><th></th></tr></thead><tbody>");
        if (invoices.isEmpty()) {
            out.println("<tr><td colspan='11' class='table-empty'>Không tìm thấy hóa đơn.</td></tr>");
        } else {
            for (Map<String, Object> inv : invoices) {
                int id = (Integer) inv.get("id");
                out.println("<tr><td><b>#HD" + id + "</b></td><td>" + esc(inv.get("name")) + "</td><td>" + esc(inv.get("phone")) + "</td><td>" + esc(inv.get("employee")) + "</td><td>" + esc(inv.get("type")) + "</td><td>" + inv.get("lines") + "</td><td>" + money(inv.get("total")) + "</td><td><b>" + money(inv.get("payable")) + "</b></td><td>" + esc(inv.get("created")) + "</td><td>" + statusBadge((Integer) inv.get("status")) + "</td><td><a class='btn btn-small' href='" + req.getContextPath() + "/invoices?action=detail&id=" + id + "'>Chi tiết</a></td></tr>");
            }
        }
        out.println("</tbody></table></div><div class='muted table-note'>Tổng số hóa đơn hiển thị: " + invoices.size() + "</div></section>");
        pageEnd(out);
    }

    /* ---------------------------- RENDER FORM TAO ---------------------------- */
    private void renderCreate(HttpServletRequest req, PrintWriter out, String message, String messageType)
            throws SQLException {
        List<String[]> employees = new ArrayList<>();
        List<Map<String, Object>> variants = new ArrayList<>();
        List<Map<String, Object>> vouchers = new ArrayList<>();

        try (Connection c = getConn()) {
            try (PreparedStatement ps = c.prepareStatement("SELECT id,ho_ten FROM nhan_vien WHERE trang_thai=1 ORDER BY ho_ten"); ResultSet rs = ps.executeQuery()) {
                while (rs.next()) employees.add(new String[]{String.valueOf(rs.getInt("id")), rs.getString("ho_ten")});
            }
            String variantSql = """
                SELECT ct.id,sp.ten AS ten_sp,ms.ten AS mau,kt.ten AS size,ct.gia,ct.so_luong
                FROM chi_tiet_san_pham_jean ct
                JOIN san_pham sp ON sp.id=ct.id_san_pham
                LEFT JOIN mau_sac ms ON ms.id=ct.id_mau_sac
                LEFT JOIN kich_thuoc kt ON kt.id=ct.id_kich_thuoc
                WHERE ct.so_luong>0 ORDER BY sp.ten,ms.ten,kt.ten
                """;
            try (PreparedStatement ps = c.prepareStatement(variantSql); ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("id", rs.getInt("id")); m.put("name", rs.getString("ten_sp"));
                    m.put("color", rs.getString("mau")); m.put("size", rs.getString("size"));
                    m.put("price", rs.getBigDecimal("gia")); m.put("stock", rs.getInt("so_luong"));
                    variants.add(m);
                }
            }
            String voucherSql = "SELECT id,ma,ten,gia_tri,loai,so_tien_toi_thieu FROM voucher WHERE trang_thai=1 AND so_luong>0 AND GETDATE() BETWEEN ngay_bat_dau AND ngay_ket_thuc ORDER BY id DESC";
            try (PreparedStatement ps = c.prepareStatement(voucherSql); ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("id", rs.getInt("id")); m.put("code", rs.getString("ma"));
                    m.put("name", rs.getString("ten")); m.put("value", rs.getBigDecimal("gia_tri"));
                    m.put("type", rs.getString("loai")); m.put("minimum", rs.getBigDecimal("so_tien_toi_thieu"));
                    vouchers.add(m);
                }
            }
        }

        pageStart(req, out, "Tạo hóa đơn");
        out.println("<div class='page-heading'><div><div class='eyebrow'>BÁN HÀNG</div><h2>Tạo hóa đơn mới</h2><p class='muted'>Thêm thông tin khách hàng và các biến thể sản phẩm.</p></div><a class='btn btn-light' href='" + req.getContextPath() + "/invoices'>← Danh sách hóa đơn</a></div>");
        message(out, message, messageType);
        if (employees.isEmpty()) {
            out.println("<div class='alert error'>Chưa có nhân viên đang hoạt động. Hãy kiểm tra bảng nhan_vien.</div>");
            pageEnd(out); return;
        }
        if (variants.isEmpty()) {
            out.println("<div class='alert error'>Hiện không có biến thể sản phẩm còn hàng để tạo hóa đơn.</div>");
            pageEnd(out); return;
        }

        out.println("<form method='post' action='" + req.getContextPath() + "/invoices' id='invoiceForm'><input type='hidden' name='action' value='create'>");
        out.println("<div class='form-grid'><section class='panel'><h3>Thông tin hóa đơn</h3><div class='fields'>");
        out.println("<label>Nhân viên phụ trách<select name='employeeId' required>");
        for (String[] emp : employees) out.println("<option value='" + emp[0] + "'>" + esc(emp[1]) + "</option>");
        out.println("</select></label>");
        out.println("<label>Loại hóa đơn<select name='type'><option value='Offline'>Offline</option><option value='Online'>Online</option></select></label>");
        out.println("<label>Họ tên khách hàng<input name='customerName' maxlength='200' required></label>");
        out.println("<label>Số điện thoại<input name='phone' maxlength='20' required></label>");
        out.println("<label>Email<input type='email' name='email' maxlength='100'></label>");
        out.println("<label>Hình thức nhận hàng<select name='delivery'><option value='Tại quầy'>Tại quầy</option><option value='Giao'>Giao hàng</option></select></label>");
        out.println("<label class='wide'>Địa chỉ<textarea name='address' rows='2'></textarea></label>");
        out.println("<label class='wide'>Ghi chú<textarea name='note' rows='2'></textarea></label>");
        out.println("</div></section><section class='panel'><h3>Thanh toán</h3><label>Voucher<select name='voucherId'><option value=''>Không sử dụng voucher</option>");
        for (Map<String, Object> v : vouchers) {
            String label = v.get("code") + " - " + v.get("name") + " (" + ("PERCENT".equalsIgnoreCase((String) v.get("type")) ? v.get("value") + "%" : money(v.get("value"))) + ", đơn tối thiểu " + money(v.get("minimum")) + ")";
            out.println("<option value='" + v.get("id") + "'>" + esc(label) + "</option>");
        }
        out.println("</select></label><label>Số tiền khách đưa<input type='number' name='cashPaid' min='0' step='1000' value='0'></label><p class='muted'>Tiền hàng và tiền giảm được tính lại ở phía máy chủ. Voucher được giữ khi tạo đơn và trả lại nếu hủy đơn.</p><div class='summary'><span>Tạm tính</span><b id='subtotal'>0 đ</b></div></section></div>");
        out.println("<section class='panel product-panel'><div class='section-head'><h3>Sản phẩm</h3><button class='btn btn-light' type='button' onclick='addRow()'>＋ Thêm dòng</button></div><div class='table-wrap'><table class='product-table'><thead><tr><th>Biến thể</th><th>Đơn giá</th><th>Tồn kho hiện tại</th><th>Số lượng</th><th></th></tr></thead><tbody id='productRows'></tbody></table></div><div class='form-actions'><a class='btn btn-light' href='" + req.getContextPath() + "/invoices'>Hủy</a><button class='btn btn-primary' type='submit'>Tạo hóa đơn</button></div></section></form>");

        // Option data duoc escape truoc khi chen vao HTML.
        out.println("<template id='variantOptions'><option value=''>-- Chọn biến thể --</option>");
        for (Map<String, Object> v : variants) {
            String label = v.get("name") + " / " + v.get("color") + " / " + v.get("size");
            out.println("<option value='" + v.get("id") + "' data-price='" + v.get("price") + "' data-stock='" + v.get("stock") + "'>" + esc(label) + "</option>");
        }
        out.println("</template>");
        out.println("<script>");
        out.println("function addRow(){const body=document.getElementById('productRows');const tr=document.createElement('tr');const options=document.getElementById('variantOptions').innerHTML;tr.innerHTML=`<td><select name='variantIds' required onchange='updateRow(this)'>${options}</select></td><td class='price'>-</td><td class='stock'>-</td><td><input name='quantities' type='number' min='1' value='1' required style='width:90px' oninput='updateTotal()'></td><td><button type='button' class='btn btn-danger btn-small' onclick='this.parentElement.parentElement.remove();updateTotal()'>Xóa</button></td>`;body.appendChild(tr);updateTotal();}");
        out.println("function updateRow(s){const opt=s.options[s.selectedIndex];const tr=s.closest('tr');tr.querySelector('.price').textContent=opt.dataset.price?Number(opt.dataset.price).toLocaleString('vi-VN')+' đ':'-';tr.querySelector('.stock').textContent=opt.dataset.stock||'-';const q=tr.querySelector('[name=quantities]');if(opt.dataset.stock)q.max=opt.dataset.stock;updateTotal();}");
        out.println("function updateTotal(){let sum=0;document.querySelectorAll('#productRows tr').forEach(tr=>{const s=tr.querySelector('[name=variantIds]');const o=s.options[s.selectedIndex];const q=Number(tr.querySelector('[name=quantities]').value||0);sum+=Number(o.dataset.price||0)*q;});document.getElementById('subtotal').textContent=sum.toLocaleString('vi-VN')+' đ';}");
        out.println("document.getElementById('invoiceForm').addEventListener('submit',e=>{if(document.querySelectorAll('#productRows tr').length===0){e.preventDefault();alert('Hãy thêm ít nhất một sản phẩm.');}});addRow();");
        out.println("</script>");
        pageEnd(out);
    }

    /* ---------------------------- RENDER CHI TIET ---------------------------- */
    private void renderDetail(HttpServletRequest req, PrintWriter out, int id, String message, String messageType)
            throws SQLException {
        Map<String, Object> h = null;
        List<Map<String, Object>> details = new ArrayList<>();
        List<Map<String, Object>> history = new ArrayList<>();
        List<String[]> employees = new ArrayList<>();

        try (Connection c = getConn()) {
            String headerSql = "SELECT hd.*,nv.ho_ten AS ten_nhan_vien,v.ma AS ma_voucher FROM hoa_don hd LEFT JOIN nhan_vien nv ON nv.id=hd.id_nhan_vien LEFT JOIN voucher v ON v.id=hd.id_voucher WHERE hd.id=?";
            try (PreparedStatement ps = c.prepareStatement(headerSql)) {
                ps.setInt(1, id);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        h = new LinkedHashMap<>();
                        h.put("id", rs.getInt("id")); h.put("name", rs.getString("ho_ten"));
                        h.put("phone", rs.getString("so_dien_thoai")); h.put("email", rs.getString("email"));
                        h.put("address", rs.getString("dia_chi")); h.put("total", rs.getBigDecimal("tong_tien"));
                        h.put("discount", rs.getBigDecimal("so_tien_giam")); h.put("payable", rs.getBigDecimal("so_tien_phai_tra"));
                        h.put("cash", rs.getBigDecimal("so_tien_khach_dua")); h.put("type", rs.getString("loai"));
                        h.put("delivery", rs.getString("hinh_thuc_nhan_hang")); h.put("note", rs.getString("ghi_chu"));
                        h.put("created", rs.getTimestamp("tao_luc")); h.put("confirmed", rs.getTimestamp("ngay_xac_nhan"));
                        h.put("completed", rs.getTimestamp("ngay_hoan_thanh")); h.put("status", rs.getInt("trang_thai"));
                        h.put("employee", rs.getString("ten_nhan_vien")); h.put("voucher", rs.getString("ma_voucher"));
                    }
                }
            }
            if (h == null) throw new IllegalArgumentException("Không tìm thấy hóa đơn #" + id + ".");

            String detailSql = """
                SELECT cthd.so_luong,cthd.don_gia,sp.ten AS ten_sp,ms.ten AS mau,kt.ten AS size
                FROM chi_tiet_hoa_don cthd
                JOIN chi_tiet_san_pham_jean ctsp ON ctsp.id=cthd.id_chi_tiet_san_pham
                JOIN san_pham sp ON sp.id=ctsp.id_san_pham
                LEFT JOIN mau_sac ms ON ms.id=ctsp.id_mau_sac
                LEFT JOIN kich_thuoc kt ON kt.id=ctsp.id_kich_thuoc
                WHERE cthd.id_hoa_don=? ORDER BY cthd.id
                """;
            try (PreparedStatement ps = c.prepareStatement(detailSql)) {
                ps.setInt(1, id);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        Map<String, Object> row = new LinkedHashMap<>();
                        row.put("name", rs.getString("ten_sp")); row.put("color", rs.getString("mau"));
                        row.put("size", rs.getString("size")); row.put("qty", rs.getInt("so_luong"));
                        row.put("price", rs.getBigDecimal("don_gia"));
                        details.add(row);
                    }
                }
            }
            String historySql = "SELECT ls.trang_thai_hoa_don,ls.ghi_chu,ls.tao_luc,nv.ho_ten FROM lich_su_hoa_don ls LEFT JOIN nhan_vien nv ON nv.id=ls.id_nhan_vien WHERE ls.id_hoa_don=? ORDER BY ls.id";
            try (PreparedStatement ps = c.prepareStatement(historySql)) {
                ps.setInt(1, id);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        Map<String, Object> row = new LinkedHashMap<>();
                        row.put("status", rs.getInt("trang_thai_hoa_don")); row.put("note", rs.getString("ghi_chu"));
                        row.put("time", rs.getTimestamp("tao_luc")); row.put("employee", rs.getString("ho_ten"));
                        history.add(row);
                    }
                }
            }
            try (PreparedStatement ps = c.prepareStatement("SELECT id,ho_ten FROM nhan_vien WHERE trang_thai=1 ORDER BY ho_ten"); ResultSet rs = ps.executeQuery()) {
                while (rs.next()) employees.add(new String[]{String.valueOf(rs.getInt("id")), rs.getString("ho_ten")});
            }
        }

        int status = (Integer) h.get("status");
        pageStart(req, out, "Chi tiết hóa đơn");
        out.println("<div class='page-heading'><div><div class='eyebrow'>CHI TIẾT GIAO DỊCH</div><h2>Hóa đơn #HD" + id + "</h2><p class='muted'>Thông tin khách hàng, sản phẩm và lịch sử xử lý.</p></div><a class='btn btn-light' href='" + req.getContextPath() + "/invoices'>← Danh sách hóa đơn</a></div>");
        message(out, message, messageType);
        out.println("<div class='detail-grid'><section class='panel'><h3>Thông tin khách hàng</h3><div class='info-grid'>");
        info(out, "Khách hàng", h.get("name")); info(out, "Số điện thoại", h.get("phone"));
        info(out, "Email", h.get("email")); info(out, "Địa chỉ", h.get("address"));
        info(out, "Loại hóa đơn", h.get("type")); info(out, "Hình thức nhận", h.get("delivery"));
        info(out, "Nhân viên", h.get("employee")); info(out, "Voucher", h.get("voucher"));
        info(out, "Ngày tạo", h.get("created")); info(out, "Ngày xác nhận", h.get("confirmed"));
        info(out, "Ngày hoàn thành", h.get("completed")); info(out, "Trạng thái", statusName(status));
        out.println("</div><p class='note'><b>Ghi chú:</b> " + esc(h.get("note")) + "</p></section>");
        out.println("<section class='panel'><h3>Thanh toán</h3><div class='money-row'><span>Tổng tiền</span><b>" + money(h.get("total")) + "</b></div><div class='money-row'><span>Tiền giảm</span><b>− " + money(h.get("discount")) + "</b></div><div class='money-row'><span>Khách đưa</span><b>" + money(h.get("cash")) + "</b></div><div class='money-row payable'><span>Phải trả</span><b>" + money(h.get("payable")) + "</b></div>");
        if (status == 1 || status == 2) {
            out.println("<hr><form method='post' action='" + req.getContextPath() + "/invoices' class='status-form'><input type='hidden' name='id' value='" + id + "'><label>Nhân viên thao tác<select name='employeeId' required>");
            for (String[] emp : employees) out.println("<option value='" + emp[0] + "'>" + esc(emp[1]) + "</option>");
            out.println("</select></label><div class='action-row'>");
            if (status == 1) out.println("<button class='btn btn-primary' name='action' value='confirm'>Xác nhận</button>");
            if (status == 2) out.println("<button class='btn btn-primary' name='action' value='complete' onclick=\"return confirm('Hoàn thành hóa đơn và trừ tồn kho?')\">Hoàn thành</button>");
            out.println("<button class='btn btn-danger' name='action' value='cancel' onclick=\"return confirm('Bạn chắc chắn muốn hủy hóa đơn?')\">Hủy hóa đơn</button></div></form>");
        } else {
            out.println("<p class='muted'>Hóa đơn đã ở trạng thái cuối, không thể thay đổi tiếp.</p>");
        }
        out.println("</section></div>");

        out.println("<section class='panel'><h3>Sản phẩm trong hóa đơn</h3><div class='table-wrap'><table><thead><tr><th>Sản phẩm</th><th>Màu</th><th>Size</th><th>Số lượng</th><th>Đơn giá</th><th>Thành tiền</th></tr></thead><tbody>");
        if (details.isEmpty()) out.println("<tr><td colspan='6' class='table-empty'>Hóa đơn chưa có sản phẩm.</td></tr>");
        for (Map<String, Object> d : details) {
            int qty = (Integer) d.get("qty");
            BigDecimal price = (BigDecimal) d.get("price");
            BigDecimal line = price.multiply(BigDecimal.valueOf(qty));
            out.println("<tr><td>" + esc(d.get("name")) + "</td><td>" + esc(d.get("color")) + "</td><td>" + esc(d.get("size")) + "</td><td>" + qty + "</td><td>" + money(price) + "</td><td><b>" + money(line) + "</b></td></tr>");
        }
        out.println("</tbody></table></div></section>");
        out.println("<section class='panel'><h3>Lịch sử hóa đơn</h3><div class='history'>");
        if (history.isEmpty()) out.println("<p class='muted'>Chưa có lịch sử.</p>");
        for (Map<String, Object> item : history) {
            out.println("<div class='history-item'><span class='history-dot'></span><div><b>" + statusName((Integer) item.get("status")) + "</b><p>" + esc(item.get("note")) + "</p><small>" + esc(item.get("time")) + " · " + esc(item.get("employee")) + "</small></div></div>");
        }
        out.println("</div></section>");
        pageEnd(out);
    }

    /* ---------------------------- TRUY VAN / HTML HELPERS ---------------------------- */
    private void pageStart(HttpServletRequest req, PrintWriter out, String title) {
        String ctx = req.getContextPath();
        out.println("<!DOCTYPE html><html lang='vi'><head><meta charset='UTF-8'><meta name='viewport' content='width=device-width,initial-scale=1'><title>" + esc(title) + " - JAV102 JEANS</title><link rel='stylesheet' href='" + ctx + "/assets/css/style.css'>");
        out.println("<style>" + css() + "</style></head><body><div class='app'><aside class='sidebar'><div class='brand'><img src='" + ctx + "/assets/images/logo.png' class='brand-logo' alt='Logo'><span class='brand-name'>JAV102<span class='brand-jeans'>JEANS</span></span></div><div class='side-label'>QUẢN LÝ CỬA HÀNG</div>");
        out.println("<a href='" + ctx + "/dashboard'>⌂ <span>Tổng quan</span></a><a href='" + ctx + "/pos'>▣ <span>Bán hàng POS</span></a><a href='" + ctx + "/products'>▤ <span>Sản phẩm</span></a><a href='" + ctx + "/employees'>♙ <span>Nhân viên</span></a><a class='active' href='" + ctx + "/invoices'>▧ <span>Hóa đơn</span></a><a href='" + ctx + "/vouchers'>％ <span>Voucher</span></a><div class='sidebar-bottom'><a href='" + ctx + "/logout'>↪ <span>Đăng xuất</span></a></div></aside>");
        out.println("<main class='main'><header class='topbar'><div class='topbar-brand'><img src='" + ctx + "/assets/images/logo.png' class='dashboard-logo' alt='Logo'><div><span class='eyebrow'>HỆ THỐNG QUẢN LÝ</span><h1>JAV102 JEANS Store</h1></div></div><div class='user-chip'><span class='avatar'>NV</span><span>Nhân viên</span></div></header><div class='content invoice-content'>");
    }

    private void pageEnd(PrintWriter out) {
        out.println("</div><footer class='footer'>© JAV102 Store · Hệ thống quản lý bán quần Jeans</footer></main></div></body></html>");
    }

    private String css() {
        return """
            .invoice-content{max-width:1600px}.page-heading{display:flex;align-items:center;justify-content:space-between;gap:16px;margin:4px 0 22px}.page-heading h2{font-size:22px;margin:7px 0}.page-heading p{margin:0}.panel{background:#fff;border:1px solid #e7edf4;border-radius:12px;padding:20px;margin-bottom:18px}.panel h3{font-size:15px;margin:0 0 18px}.toolbar{display:flex;gap:10px;flex-wrap:wrap;margin-bottom:18px}.toolbar .search{flex:1;min-width:220px}.toolbar input,.toolbar select,.panel input,.panel select,.panel textarea{font:13px Inter,Arial;border:1px solid #dfe7ef;border-radius:8px;padding:11px 12px;background:white;color:#172b43;outline:none}.toolbar select{min-width:170px}.btn{display:inline-flex;align-items:center;justify-content:center;border:0;border-radius:8px;padding:11px 15px;font:600 12px Inter,Arial;cursor:pointer;text-decoration:none;white-space:nowrap}.btn-primary{background:#245b91;color:white}.btn-light{background:#edf3f8;color:#274761}.btn-danger{background:#b83e42;color:white}.btn-small{padding:8px 10px;font-size:11px}.table-wrap{width:100%;overflow:auto}table{width:100%;border-collapse:collapse;min-width:970px}th{text-align:left;background:#f8fafc;color:#8593a3;font-size:10px;padding:13px 10px;white-space:nowrap}td{padding:13px 10px;border-bottom:1px solid #edf1f5;font-size:12px;vertical-align:middle}.table-note{margin-top:14px}.status{display:inline-block;padding:7px 10px;border-radius:20px;font-size:10px;font-weight:700;white-space:nowrap}.s0{background:#fff0ef;color:#b33b35}.s1{background:#fff4df;color:#a66b12}.s2{background:#e9f2fc;color:#245b91}.s3{background:#e6f6ef;color:#24865f}.alert{padding:12px 14px;border-radius:8px;margin:0 0 16px;font-size:12px}.success{background:#e6f6ef;color:#247451}.error{background:#fff0ef;color:#b33b35}.form-grid{display:grid;grid-template-columns:minmax(0,1.5fr) minmax(280px,.8fr);gap:18px}.fields{display:grid;grid-template-columns:repeat(2,minmax(0,1fr));gap:14px}.fields label,.panel label{display:flex;flex-direction:column;gap:7px;font-size:12px;font-weight:600}.fields .wide{grid-column:1/-1}.fields input,.fields select,.fields textarea,.panel label select,.panel label input{width:100%}.fields textarea{resize:vertical}.summary,.money-row{display:flex;justify-content:space-between;gap:12px;padding:12px 0;border-bottom:1px solid #edf1f5;font-size:13px}.summary{margin-top:18px}.product-panel{margin-top:0}.section-head{display:flex;justify-content:space-between;align-items:center;margin-bottom:14px}.section-head h3{margin:0}.product-table{min-width:700px}.product-table select{width:100%;min-width:300px}.product-table input{max-width:110px}.form-actions{display:flex;justify-content:flex-end;gap:10px;margin-top:20px}.detail-grid{display:grid;grid-template-columns:minmax(0,1.4fr) minmax(280px,.8fr);gap:18px}.info-grid{display:grid;grid-template-columns:repeat(2,minmax(0,1fr));gap:14px}.info-cell{font-size:12px;min-width:0}.info-cell span{display:block;color:#8593a3;margin-bottom:5px}.info-cell b{overflow-wrap:anywhere}.note{font-size:12px;margin-top:18px}.money-row{font-size:13px}.payable{border:0;margin-top:8px;padding-top:16px;font-weight:700;font-size:15px}.payable b{font-size:19px;color:#245b91}.status-form{margin-top:12px}.status-form label{margin-bottom:12px}.action-row{display:flex;flex-wrap:wrap;gap:8px}.history-item{display:flex;gap:12px;padding:0 0 18px}.history-dot{width:10px;height:10px;border-radius:50%;background:#397bb8;flex:none;margin-top:4px}.history-item p{margin:5px 0;font-size:12px}.history-item small{color:#8593a3}.muted{color:#7b899a}.sidebar>a.active{background:#294768;color:white}.content{min-width:0}@media(max-width:1050px){.form-grid,.detail-grid{grid-template-columns:1fr}}@media(max-width:700px){.page-heading{align-items:flex-start;flex-direction:column}.fields,.info-grid{grid-template-columns:1fr}.fields .wide{grid-column:auto}.invoice-content{padding:18px}.panel{padding:14px}}
            """;
    }

    private void renderError(HttpServletRequest req, PrintWriter out, String text) {
        pageStart(req, out, "Lỗi hóa đơn");
        out.println("<section class='panel'><div class='alert error'>" + esc(text) + "</div><a class='btn btn-primary' href='" + req.getContextPath() + "/invoices'>Thử lại</a></section>");
        pageEnd(out);
    }

    private void message(PrintWriter out, String msg, String type) {
        if (msg != null && !msg.isBlank()) out.println("<div class='alert " + ("error".equals(type) ? "error" : "success") + "'>" + esc(msg) + "</div>");
    }

    private void info(PrintWriter out, String label, Object value) {
        out.println("<div class='info-cell'><span>" + esc(label) + "</span><b>" + esc(value) + "</b></div>");
    }

    private String statusBadge(int status) {
        return "<span class='status s" + status + "'>" + esc(statusName(status)) + "</span>";
    }

    private String statusName(int status) {
        switch (status) {
            case 0: return "Đã hủy";
            case 1: return "Chờ xác nhận";
            case 2: return "Đã xác nhận";
            case 3: return "Hoàn thành";
            default: return "Không xác định";
        }
    }

    private String money(Object value) {
        if (value == null) return "0 đ";
        BigDecimal n = value instanceof BigDecimal ? (BigDecimal) value : new BigDecimal(value.toString());
        return String.format(Locale.forLanguageTag("vi-VN"), "%,.0f đ", n);
    }

    private String esc(Object value) {
        if (value == null) return "—";
        String s = String.valueOf(value);
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
                .replace("\"", "&quot;").replace("'", "&#39;");
    }

    private String value(String value, String fallback) {
        return value == null ? fallback : value.trim();
    }

    private String required(String value, String error) {
        if (value == null || value.trim().isEmpty()) throw new IllegalArgumentException(error);
        return value.trim();
    }

    private String emptyToNull(String value) {
        return value == null || value.trim().isEmpty() ? null : value.trim();
    }

    private int positiveInt(String value, String error) {
        try {
            int number = Integer.parseInt(value);
            if (number <= 0) throw new NumberFormatException();
            return number;
        } catch (Exception e) {
            throw new IllegalArgumentException(error);
        }
    }

    private Integer optionalPositiveInt(String value) {
        if (value == null || value.trim().isEmpty()) return null;
        return positiveInt(value, "Voucher không hợp lệ.");
    }

    private int positiveOrZero(String value, int fallback) {
        try {
            int n = Integer.parseInt(value);
            return n >= 0 ? n : fallback;
        } catch (Exception e) {
            return fallback;
        }
    }

    private BigDecimal decimalOrZero(String value, String error) {
        try {
            if (value == null || value.trim().isEmpty()) return BigDecimal.ZERO;
            BigDecimal n = new BigDecimal(value.trim());
            if (n.signum() < 0) throw new NumberFormatException();
            return n;
        } catch (Exception e) {
            throw new IllegalArgumentException(error);
        }
    }

    private void flash(HttpSession session, String message, String type) {
        session.setAttribute("invoiceMessage", message);
        session.setAttribute("invoiceMessageType", type);
    }

    private String takeFlash(HttpSession session) {
        String message = (String) session.getAttribute("invoiceMessage");
        session.removeAttribute("invoiceMessage");
        return message;
    }

    private String safeSqlMessage(SQLException e) {
        String message = e.getMessage();
        if (message == null || message.isBlank()) return "Có lỗi khi thao tác với cơ sở dữ liệu.";
        return "Lỗi cơ sở dữ liệu: " + message;
    }
}
