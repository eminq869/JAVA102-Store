<%@ include file="_layout.jspf" %>
<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>

<style>
    .form-card { background:#fff; border-radius:12px; border:1px solid #e5e7eb; margin-bottom:20px; overflow:hidden; }
    .form-card-header { background:#1e3a5f; color:#fff; padding:14px 20px; font-weight:600; }
    .form-card-body { padding:24px; }
    .form-grid { display:grid; grid-template-columns:repeat(2,1fr); gap:20px; }
    .form-group label { display:block; font-size:13px; color:#6b7280; margin-bottom:6px; }
    .form-group label span { color:#ef4444; }
    .form-group input, .form-group select, .form-group textarea {
        width:100%; padding:10px 12px; border:1px solid #d1d5db; border-radius:8px; font-size:14px;
    }
    .form-group input:focus, .form-group select:focus { outline:none; border-color:#2563eb; box-shadow:0 0 0 3px rgba(37,99,235,.15); }
    .form-actions { display:flex; justify-content:flex-end; gap:12px; margin-top:8px; }
    .btn-cancel { background:#fff; border:1px solid #d1d5db; padding:10px 20px; border-radius:8px; text-decoration:none; color:#374151; }
    .btn-submit { background:#2563eb; color:#fff; border:none; padding:10px 24px; border-radius:8px; cursor:pointer; font-weight:500; }
</style>

<div class="section-heading">
    <div>
        <h2>${empty sp ? 'Thêm sản phẩm mới' : 'Cập nhật sản phẩm'}</h2>
        <p class="muted">Quản lý hệ thống / Sản phẩm / ${empty sp ? 'Thêm mới' : 'Chỉnh sửa'}</p>
    </div>
    <a href="${pageContext.request.contextPath}/products" class="btn">← Quay lại danh sách</a>
</div>

<form action="${pageContext.request.contextPath}/product-form" method="post">
    <input type="hidden" name="action" value="${empty sp ? 'insert' : 'update'}">
    <c:if test="${not empty sp}"><input type="hidden" name="id" value="${sp.id}"></c:if>

    <div class="form-card">
        <div class="form-card-header">1. THÔNG TIN CƠ BẢN SẢN PHẨM</div>
        <div class="form-card-body">
            <div class="form-grid">
                <div class="form-group">
                    <label>Mã sản phẩm</label>
                    <input type="text"
                           value="${empty sp ? 'SP'.concat(String.format('%02d', nextMaSP)) : 'SP'.concat(String.format('%02d', sp.id))}"
                           readonly
                           style="background:#f9fafb">
                </div>
                <div class="form-group">
                    <label>Tên sản phẩm <span>*</span></label>
                    <input type="text" name="ten" value="${sp.ten}" required placeholder="Ví dụ: Jean Slim Fit, Jean Baggy...">
                </div>
                <div class="form-group">
                    <label>Thương hiệu <span>*</span></label>
                    <select name="idThuongHieu" required>
                        <option value="">-- Chọn thương hiệu --</option>
                        <c:forEach items="${listThuongHieu}" var="th">
                            <option value="${th.id}" ${sp.idThuongHieu == th.id ? 'selected' : ''}>${th.ten}</option>
                        </c:forEach>
                    </select>
                </div>
                <div class="form-group">
                    <label>Chất liệu <span>*</span></label>
                    <select name="idChatLieu" required>
                        <option value="">-- Chọn chất liệu --</option>
                        <c:forEach items="${listChatLieu}" var="cl">
                            <option value="${cl.id}" ${sp.idChatLieu == cl.id ? 'selected' : ''}>${cl.ten}</option>
                        </c:forEach>
                    </select>
                </div>
            </div>
        </div>
    </div>

    <div class="form-card">
        <div class="form-card-header">2. GHI CHÚ & MÔ TẢ</div>
        <div class="form-card-body">
            <div class="form-group">
                <label>Mô tả ngắn</label>
                <textarea name="moTa" rows="4" placeholder="Mô tả đặc điểm nổi bật của sản phẩm...">${sp.moTa}</textarea>
            </div>
        </div>
    </div>

    <div class="form-actions">
        <a href="${pageContext.request.contextPath}/products" class="btn-cancel">Hủy bỏ</a>
        <button type="submit" class="btn-submit">${empty sp ? 'Xác nhận tạo sản phẩm' : 'Cập nhật sản phẩm'}</button>
    </div>
</form>

<%@ include file="_footer.jspf" %>