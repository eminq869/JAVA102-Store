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
    .btn-back { background:#fff; border:1px solid #d1d5db; padding:8px 16px; border-radius:8px; text-decoration:none; color:#374151; font-size:13px; margin-right:8px; }
    table { width:100%; border-collapse:collapse; }
    thead { background:#1e3a5f; color:#fff; }
    th, td { padding:12px 16px; text-align:left; font-size:14px; }
    tbody tr { border-bottom:1px solid #f3f4f6; }
    tbody tr:hover { background:#f0f7ff; }
    .price { color:#2563eb; font-weight:600; }
    .action-links a { margin-right:12px; text-decoration:none; font-size:13px; color:#2563eb; }
</style>

<div class="section-heading">
    <div>
        <h2>
            <c:choose>
                <c:when test="${not empty tenSanPham}">Biến thể · ${tenSanPham}</c:when>
                <c:otherwise>Danh sách biến thể</c:otherwise>
            </c:choose>
        </h2>
        <p class="muted">Màu sắc · Kích thước · Giá · Tồn kho</p>
    </div>
</div>

<!-- Bộ lọc -->
<div class="filter-panel">
    <div class="filter-header">▼ Bộ lọc tìm kiếm</div>
    <form method="get" action="${pageContext.request.contextPath}/variants">
        <c:if test="${not empty idSanPham}">
            <input type="hidden" name="idSanPham" value="${idSanPham}">
        </c:if>
        <div class="filter-body">
            <div>
                <label>Tìm kiếm</label>
                <input type="text" name="keyword" value="${param.keyword}"
                       placeholder="Tên SP, màu, size...">
            </div>
            <div>
                <label>Màu sắc</label>
                <select name="mauSac">
                    <option value="">Tất cả</option>
                    <c:forEach items="${listMauSac}" var="ms">
                        <option value="${ms.id}" ${param.mauSac == ms.id ? 'selected' : ''}>${ms.ten}</option>
                    </c:forEach>
                </select>
            </div>
            <div>
                <label>Kích thước</label>
                <select name="kichThuoc">
                    <option value="">Tất cả</option>
                    <c:forEach items="${listKichThuoc}" var="kt">
                        <option value="${kt.id}" ${param.kichThuoc == kt.id ? 'selected' : ''}>${kt.ten}</option>
                    </c:forEach>
                </select>
            </div>
            <div class="filter-actions">
                <a href="${pageContext.request.contextPath}/variants${not empty idSanPham ? '?idSanPham='.concat(idSanPham) : ''}"
                   class="btn-outline">Đặt lại</a>
                <button type="submit" class="btn-filter">Lọc dữ liệu</button>
            </div>
        </div>
    </form>
</div>

<!-- Bảng -->
<div class="table-card">
    <div class="table-header">
        <h3>Danh sách biến thể</h3>
        <div>
            <a href="${pageContext.request.contextPath}/products" class="btn-back">← Sản phẩm</a>
            <a href="${pageContext.request.contextPath}/variant-form?idSanPham=${idSanPham}" class="btn-add">＋ Thêm biến thể</a>
        </div>
    </div>

    <table>
        <thead>
        <tr>
            <th>STT</th>
            <th>Sản phẩm</th>
            <th>Màu</th>
            <th>Size</th>
            <th>Giá</th>
            <th>Tồn kho</th>
            <th>Mô tả</th>
            <th>Hành động</th>
        </tr>
        </thead>
        <tbody>
        <c:choose>
            <c:when test="${empty variants}">
                <tr>
                    <td colspan="8" style="text-align:center;padding:40px;color:#9ca3af">
                        Chưa có biến thể nào.
                    </td>
                </tr>
            </c:when>
            <c:otherwise>
                <c:forEach items="${variants}" var="v" varStatus="loop">
                    <tr>
                        <td>${(currentPage - 1) * 8 + loop.index + 1}</td>
                        <td><strong>${v.tenSanPham}</strong></td>
                        <td>${v.tenMau}</td>
                        <td>${v.tenSize}</td>
                        <td class="price">
                            <fmt:formatNumber value="${v.gia}" type="number" pattern="#,###"/> đ
                        </td>
                        <td>${v.soLuong}</td>
                        <td>${v.moTa}</td>
                        <td class="action-links">
                            <a href="${pageContext.request.contextPath}/variant-form?action=edit&id=${v.id}&idSanPham=${v.idSanPham}">Sửa</a>
                            <a href="${pageContext.request.contextPath}/variants?action=delete&id=${v.id}&idSanPham=${v.idSanPham}"
                               onclick="return confirm('Xóa biến thể này?')"
                               style="color:#dc2626">Xóa</a>
                        </td>
                    </tr>
                </c:forEach>
            </c:otherwise>
        </c:choose>
        </tbody>
    </table>

    <!-- Phân trang -->
    <div style="display:flex; justify-content:space-between; align-items:center; padding:16px 20px; border-top:1px solid #f3f4f6;">
        <div style="color:#6b7280; font-size:13px; min-width:140px;">
            Tổng số: <strong>${totalItems}</strong> biến thể
        </div>

        <c:if test="${totalPages > 1}">
            <div style="display:flex; align-items:center; gap:6px;">
                <!-- Previous -->
                <c:choose>
                    <c:when test="${currentPage > 1}">
                        <a href="?page=${currentPage - 1}&idSanPham=${idSanPham}&keyword=${param.keyword}&mauSac=${param.mauSac}&kichThuoc=${param.kichThuoc}"
                           style="width:34px;height:34px;display:flex;align-items:center;justify-content:center;
                                  border:1px solid #d1d5db;border-radius:8px;text-decoration:none;color:#374151;font-size:16px;">‹</a>
                    </c:when>
                    <c:otherwise>
                        <span style="width:34px;height:34px;display:flex;align-items:center;justify-content:center;
                                     border:1px solid #e5e7eb;border-radius:8px;color:#c0c4cc;font-size:16px;cursor:not-allowed;">‹</span>
                    </c:otherwise>
                </c:choose>

                <!-- Số trang -->
                <c:forEach begin="1" end="${totalPages}" var="i">
                    <a href="?page=${i}&idSanPham=${idSanPham}&keyword=${param.keyword}&mauSac=${param.mauSac}&kichThuoc=${param.kichThuoc}"
                       style="min-width:34px;height:34px;display:flex;align-items:center;justify-content:center;
                              border-radius:8px;text-decoration:none;font-size:13px;font-weight:500;
                              ${i == currentPage ? 'background:#2563eb;color:#fff;' : 'border:1px solid #d1d5db;color:#374151;'}">
                            ${i}
                    </a>
                </c:forEach>

                <!-- Next -->
                <c:choose>
                    <c:when test="${currentPage < totalPages}">
                        <a href="?page=${currentPage + 1}&idSanPham=${idSanPham}&keyword=${param.keyword}&mauSac=${param.mauSac}&kichThuoc=${param.kichThuoc}"
                           style="width:34px;height:34px;display:flex;align-items:center;justify-content:center;
                                  border:1px solid #d1d5db;border-radius:8px;text-decoration:none;color:#374151;font-size:16px;">›</a>
                    </c:when>
                    <c:otherwise>
                        <span style="width:34px;height:34px;display:flex;align-items:center;justify-content:center;
                                     border:1px solid #e5e7eb;border-radius:8px;color:#c0c4cc;font-size:16px;cursor:not-allowed;">›</span>
                    </c:otherwise>
                </c:choose>
            </div>
        </c:if>

        <div style="min-width:140px;"></div>
    </div>
</div>

<%@ include file="_footer.jspf" %>