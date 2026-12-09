package controller;

import dao.ProductDAO;
import dao.VariantDAO;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.Map;

@WebServlet(urlPatterns = {
        "/dashboard", "/pos", "/products", "/variants",
        "/employees", "/invoices", "/vouchers",
        "/product-form", "/variant-form"
})
public class PageServlet extends HttpServlet {

    private final ProductDAO productDAO = new ProductDAO();
    private final VariantDAO variantDAO = new VariantDAO();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {

        String page = req.getServletPath().substring(1); // products, variants, ...
        String action = req.getParameter("action");

        // ========== XÓA SẢN PHẨM ==========
        if ("products".equals(page) && "delete".equals(action)) {
            int id = Integer.parseInt(req.getParameter("id"));
            productDAO.delete(id);
            resp.sendRedirect(req.getContextPath() + "/products");
            return;
        }

        // ========== XÓA BIẾN THỂ ==========
        if ("variants".equals(page) && "delete".equals(action)) {
            int id = Integer.parseInt(req.getParameter("id"));
            String idSP = req.getParameter("idSanPham");
            variantDAO.deleteVariant(id);
            if (idSP != null && !idSP.isEmpty()) {
                resp.sendRedirect(req.getContextPath() + "/variants?idSanPham=" + idSP);
            } else {
                resp.sendRedirect(req.getContextPath() + "/variants");
            }
            return;
        }

        // ========== FORM THÊM / SỬA SẢN PHẨM ==========
        if ("product-form".equals(page)) {
            req.setAttribute("listThuongHieu", productDAO.getThuongHieu());
            req.setAttribute("listChatLieu", productDAO.getChatLieu());

            if ("edit".equals(action)) {
                int id = Integer.parseInt(req.getParameter("id"));
                req.setAttribute("sp", productDAO.findById(id));
            } else {
                // Thêm mới → hiện mã tiếp theo
                req.setAttribute("nextMaSP", productDAO.getNextId());
            }

            req.getRequestDispatcher("/views/product-form.jsp").forward(req, resp);
            return;
        }
        // ========== FORM THÊM / SỬA BIẾN THỂ ==========
        if ("variant-form".equals(page)) {
            req.setAttribute("listSanPham", variantDAO.getSanPhamList());
            req.setAttribute("listMauSac", variantDAO.getMauSac());
            req.setAttribute("listKichThuoc", variantDAO.getKichThuoc());

            String idSP = req.getParameter("idSanPham");
            if (idSP != null && !idSP.isEmpty()) {
                req.setAttribute("idSanPham", idSP);
            }

            if ("edit".equals(action)) {
                int id = Integer.parseInt(req.getParameter("id"));
                Map<String, Object> ct = variantDAO.findVariantById(id);
                req.setAttribute("ct", ct);
                if (ct != null) {
                    req.setAttribute("idSanPham", String.valueOf(ct.get("idSanPham")));
                }
            }
            req.getRequestDispatcher("/views/variant-form.jsp").forward(req, resp);
            return;
        }

        if ("products".equals(page)) {

            String keyword = req.getParameter("keyword");
            String thuongHieu = req.getParameter("thuongHieu");
            String chatLieu = req.getParameter("chatLieu");
            String trangThai = req.getParameter("trangThai");

            int pageNum = 1;
            try {
                pageNum = Integer.parseInt(req.getParameter("page"));
            } catch (Exception ignored) {}
            int pageSize = 5;   // số sản phẩm mỗi trang

            int total = productDAO.countSearch(keyword, thuongHieu, chatLieu, trangThai);
            int totalPages = (int) Math.ceil(total / (double) pageSize);

            if (pageNum < 1) pageNum = 1;
            if (totalPages > 0 && pageNum > totalPages) pageNum = totalPages;

            req.setAttribute("products", productDAO.search(keyword, thuongHieu, chatLieu, trangThai, pageNum, pageSize));
            req.setAttribute("listThuongHieu", productDAO.getThuongHieu());
            req.setAttribute("listChatLieu", productDAO.getChatLieu());
            req.setAttribute("currentPage", pageNum);
            req.setAttribute("totalPages", totalPages);
            req.setAttribute("totalItems", total);
        }

        // ========== DANH SÁCH BIẾN THỂ ==========
        if ("variants".equals(page)) {
            String idSP = req.getParameter("idSanPham");
            String keyword = req.getParameter("keyword");
            String idMau = req.getParameter("mauSac");
            String idSize = req.getParameter("kichThuoc");

            Integer idSanPham = null;
            if (idSP != null && !idSP.isEmpty()) {
                idSanPham = Integer.parseInt(idSP);
                req.setAttribute("idSanPham", idSP);

                // Lấy tên sản phẩm
                for (Map<String, Object> sp : variantDAO.getSanPhamList()) {
                    if (((Number) sp.get("id")).intValue() == idSanPham) {
                        req.setAttribute("tenSanPham", sp.get("ten"));
                        break;
                    }
                }
            }

            int pageNum = 1;
            try {
                pageNum = Integer.parseInt(req.getParameter("page"));
            } catch (Exception ignored) {}
            int pageSize = 5;

            int total = variantDAO.countVariants(idSanPham, keyword, idMau, idSize);
            int totalPages = (int) Math.ceil(total / (double) pageSize);
            if (pageNum < 1) pageNum = 1;
            if (totalPages > 0 && pageNum > totalPages) pageNum = totalPages;

            req.setAttribute("variants", variantDAO.searchVariants(idSanPham, keyword, idMau, idSize, pageNum, pageSize));
            req.setAttribute("listMauSac", variantDAO.getMauSac());
            req.setAttribute("listKichThuoc", variantDAO.getKichThuoc());
            req.setAttribute("currentPage", pageNum);
            req.setAttribute("totalPages", totalPages);
            req.setAttribute("totalItems", total);
        }

        // Forward sang JSP tương ứng
        req.getRequestDispatcher("/views/" + page + ".jsp").forward(req, resp);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws IOException {

        String path = req.getServletPath();

        // ========== LƯU SẢN PHẨM ==========
        if ("/product-form".equals(path)) {
            String action = req.getParameter("action");
            String ten = req.getParameter("ten");
            int idThuongHieu = Integer.parseInt(req.getParameter("idThuongHieu"));
            int idChatLieu = Integer.parseInt(req.getParameter("idChatLieu"));

            if ("insert".equals(action)) {
                productDAO.insert(ten, idThuongHieu, idChatLieu);
            } else if ("update".equals(action)) {
                int id = Integer.parseInt(req.getParameter("id"));
                productDAO.update(id, ten, idThuongHieu, idChatLieu);
            }
            resp.sendRedirect(req.getContextPath() + "/products");
            return;
        }

        // ========== LƯU BIẾN THỂ ==========
        if ("/variant-form".equals(path)) {
            String action = req.getParameter("action");
            int idSanPham = Integer.parseInt(req.getParameter("idSanPham"));
            int idMauSac = Integer.parseInt(req.getParameter("idMauSac"));
            int idKichThuoc = Integer.parseInt(req.getParameter("idKichThuoc"));
            double gia = Double.parseDouble(req.getParameter("gia"));
            int soLuong = Integer.parseInt(req.getParameter("soLuong"));
            String moTa = req.getParameter("moTa");

            if ("insert".equals(action)) {
                variantDAO.insertVariant(idSanPham, idMauSac, idKichThuoc, gia, soLuong, moTa);
            } else if ("update".equals(action)) {
                int id = Integer.parseInt(req.getParameter("id"));
                variantDAO.updateVariant(id, idSanPham, idMauSac, idKichThuoc, gia, soLuong, moTa);
            }
            resp.sendRedirect(req.getContextPath() + "/variants?idSanPham=" + idSanPham);
            return;
        }

        // fallback
        resp.sendRedirect(req.getContextPath() + "/products");
    }
}