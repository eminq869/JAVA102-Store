<%@ include file="_layout.jspf" %>
<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>

<style>
    .filter-panel { background:#fff; border-radius:12px; border:1px solid #e5e7eb; margin-bottom:20px; overflow:hidden; }
    .filter-header { background:#1e3a5f; color:#fff; padding:12px 20px; font-weight:600; }
    .filter-body { padding:20px; display:grid; grid-template-columns:repeat(4,1fr); gap:16px; }
    .filter-body label { font-size:13px; color:#6b7280; margin-bottom:6px; display:block; }
    .filter-body input, .filter-body select { width:100%; padding:8px 12px; border:1px solid #d1d5db; border-radius:8px; }
    .filter-actions { grid-column:1/-1; display:flex; justify-content:flex-end; gap:10px; }
    .btn-outline { background:#fff; border:1px solid #d1d5db; padding:8px 16px; border-radius:8px; cursor:pointer; text-decoration:none; color:#374151; }
    .btn-filter { background:#2563eb; color:#fff; border:none; padding:8px 16px; border-radius:8px; cursor:pointer; }
    .table-card { background:#fff; border-radius:12px; border:1px solid #e5e7eb; overflow:hidden; }
    .table-header { display:flex; justify-content:space-between; align-items:center; padding:16px 20px; border-bottom:1px solid #e5e7eb; }
    .table-header h3 { margin:0; font-size:16px; color:#1e293b; }
    .btn-add { background:#2563eb; color:#fff !important; border:none; padding:8px 16px; border-radius:8px; text-decoration:none; font-size:13px; }
    table { width:100%; border-collapse:collapse; }
    thead { background:#1e3a5f; color:#fff; }
    th, td { padding:12px 16px; text-align:left; font-size:14px; }
    tbody tr { border-bottom:1px solid #f3f4f6; }
    tbody tr:hover { background:#f0f7ff; }
    .badge-active { background:#dcfce7; color:#16a34a; padding:4px 10px; border-radius:20px; font-size:12px; font-weight:600; }
    .badge-inactive { background:#fee2e2; color:#dc2626; padding:4px 10px; border-radius:20px; font-size:12px; font-weight:600; }
    .code { color:#2563eb; font-weight:600; }
    .price { color:#2563eb; font-weight:600; }
    .action-links a { margin-right:12px; text-decoration:none; font-size:13px; color:#2563eb; }
</style>

<div class="section-heading">
    <div>
        <h2>Danh sách sản phẩm</h2>
        <p class="muted">Quản lý hệ thống / Sản phẩm</p>
    </div>
</div>

<div class="filter-panel">
    <div class="filter-header">▼ Bộ lọc tìm kiếm</div>
    <form method="get" action="${pageContext.request.contextPath}/products">
        <div class="filter-body">
            <div>
                <label>Tìm kiếm</label>
                <input type="text" name="keyword" value="${param.keyword}" placeholder="Mã hoặc tên sản phẩm...">
            </div>
            <div>
                <label>Thương hiệu</label>
                <select name="thuongHieu">
                    <option value="">Tất cả</option>
                    <c:forEach items="${listThuongHieu}" var="th">
                        <option value="${th.id}" ${param.thuongHieu == th.id ? 'selected' : ''}>${th.ten}</option>
                    </c:forEach>
                </select>
            </div>
            <div>
                <label>Chất liệu</label>
                <select name="chatLieu">
                    <option value="">Tất cả</option>
                    <c:forEach items="${listChatLieu}" var="cl">
                        <option value="${cl.id}" ${param.chatLieu == cl.id ? 'selected' : ''}>${cl.ten}</option>
                    </c:forEach>
                </select>
            </div>
            <div>
                <label>Trạng thái</label>
                <select name="trangThai">
                    <option value="">Tất cả</option>
                    <option value="1" ${param.trangThai == '1' ? 'selected' : ''}>Còn hàng</option>
                    <option value="0" ${param.trangThai == '0' ? 'selected' : ''}>Hết hàng</option>
                </select>
            </div>
            <div class="filter-actions">
                <a href="${pageContext.request.contextPath}/products" class="btn-outline">Đặt lại</a>
                <button type="submit" class="btn-filter">Lọc dữ liệu</button>
            </div>
        </div>
    </form>
</div>

<div class="table-card">
    <div class="table-header">
        <h3>Danh sách sản phẩm hệ thống</h3>
        <a href="${pageContext.request.contextPath}/product-form" class="btn-add">＋ Thêm sản phẩm mới</a>
    </div>
    <table>
        <thead>
        <tr>
            <th>STT</th>
            <th>Mã SP</th>
            <th>Tên sản phẩm</th>
            <th>Thương hiệu</th>
            <th>Chất liệu</th>
            <th>Giá từ</th>
            <th>Tổng tồn</th>
            <th>Trạng thái</th>
            <th>Hành động</th>
        </tr>
        </thead>
        <tbody>
        <c:choose>
            <c:when test="${empty products}">
                <tr><td colspan="9" style="text-align:center;padding:40px;color:#9ca3af">Chưa có dữ liệu sản phẩm.</td></tr>
            </c:when>
            <c:otherwise>
                <c:forEach items="${products}" var="p" varStatus="loop">
                    <tr>
                        <td>${loop.index + 1}</td>
                        <td class="code">SP${String.format("%02d", p.id)}</td>
                        <td><strong>${p.ten}</strong></td>
                        <td>${p.thuongHieu}</td>
                        <td>${p.chatLieu}</td>
                        <td class="price"><fmt:formatNumber value="${p.giaMin}" type="number" pattern="#,###"/> đ</td>
                        <td>${p.tongTon}</td>
                        <td>
                            <c:choose>
                                <c:when test="${p.tongTon > 0}"><span class="badge-active">Đang kinh doanh</span></c:when>
                                <c:otherwise><span class="badge-inactive">Hết hàng</span></c:otherwise>
                            </c:choose>
                        </td>
                        <td class="action-links">
                            <a href="${pageContext.request.contextPath}/variants?idSanPham=${p.id}">Biến thể</a>
                            <a href="${pageContext.request.contextPath}/product-form?action=edit&id=${p.id}">Sửa</a>
                            <a href="${pageContext.request.contextPath}/products?action=delete&id=${p.id}"
                               onclick="return confirm('Xóa sản phẩm này?')" style="color:#dc2626">Xóa</a>
                        </td>
                    </tr>
                </c:forEach>
            </c:otherwise>
        </c:choose>
        </tbody>
    </table>
</div>
<!-- Phân trang -->
<div style="display:flex; justify-content:space-between; align-items:center; padding:16px 20px; border-top:1px solid #f3f4f6;">

    <!-- Tổng số bên trái -->
    <div style="color:#6b7280; font-size:13px; min-width:140px;">
        Tổng số: <strong>${totalItems}</strong> sản phẩm
    </div>

    <!-- Nút phân trang ở giữa -->
    <c:if test="${totalPages > 1}">
        <div style="display:flex; align-items:center; gap:6px;">

            <!-- Nút Previous (mũi tên trái) -->
            <c:choose>
                <c:when test="${currentPage > 1}">
                    <a href="?page=${currentPage - 1}&keyword=${param.keyword}&thuongHieu=${param.thuongHieu}&chatLieu=${param.chatLieu}&trangThai=${param.trangThai}"
                       style="width:34px; height:34px; display:flex; align-items:center; justify-content:center;
                              border:1px solid #d1d5db; border-radius:8px; text-decoration:none; color:#374151; font-size:16px;">
                        ‹
                    </a>
                </c:when>
                <c:otherwise>
                    <span style="width:34px; height:34px; display:flex; align-items:center; justify-content:center;
                                 border:1px solid #e5e7eb; border-radius:8px; color:#c0c4cc; font-size:16px; cursor:not-allowed;">
                        ‹
                    </span>
                </c:otherwise>
            </c:choose>

            <!-- Các số trang -->
            <c:forEach begin="1" end="${totalPages}" var="i">
                <a href="?page=${i}&keyword=${param.keyword}&thuongHieu=${param.thuongHieu}&chatLieu=${param.chatLieu}&trangThai=${param.trangThai}"
                   style="min-width:34px; height:34px; display:flex; align-items:center; justify-content:center;
                          border-radius:8px; text-decoration:none; font-size:13px; font-weight:500;
                          ${i == currentPage
                              ? 'background:#2563eb; color:#fff;'
                              : 'border:1px solid #d1d5db; color:#374151;'}">
                        ${i}
                </a>
            </c:forEach>

            <!-- Nút Next (mũi tên phải) -->
            <c:choose>
                <c:when test="${currentPage < totalPages}">
                    <a href="?page=${currentPage + 1}&keyword=${param.keyword}&thuongHieu=${param.thuongHieu}&chatLieu=${param.chatLieu}&trangThai=${param.trangThai}"
                       style="width:34px; height:34px; display:flex; align-items:center; justify-content:center;
                              border:1px solid #d1d5db; border-radius:8px; text-decoration:none; color:#374151; font-size:16px;">
                        ›
                    </a>
                </c:when>
                <c:otherwise>
                    <span style="width:34px; height:34px; display:flex; align-items:center; justify-content:center;
                                 border:1px solid #e5e7eb; border-radius:8px; color:#c0c4cc; font-size:16px; cursor:not-allowed;">
                        ›
                    </span>
                </c:otherwise>
            </c:choose>

        </div>
    </c:if>

    <!-- Bên phải để cân layout -->
    <div style="min-width:140px;"></div>
</div>
<%@ include file="_footer.jspf" %>