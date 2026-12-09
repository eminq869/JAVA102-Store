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
    .form-group input, .form-group select {
        width:100%; padding:10px 12px; border:1px solid #d1d5db; border-radius:8px; font-size:14px;
    }
    .form-group input:focus, .form-group select:focus { outline:none; border-color:#2563eb; box-shadow:0 0 0 3px rgba(37,99,235,.15); }
    .form-actions { display:flex; justify-content:flex-end; gap:12px; margin-top:8px; }
    .btn-cancel { background:#fff; border:1px solid #d1d5db; padding:10px 20px; border-radius:8px; text-decoration:none; color:#374151; }
    .btn-submit { background:#2563eb; color:#fff; border:none; padding:10px 24px; border-radius:8px; cursor:pointer; font-weight:500; }
</style>

<div class="section-heading">
    <div>
        <h2>${empty ct ? 'Thêm biến thể' : 'Sửa biến thể'}</h2>
        <p class="muted">Chọn sản phẩm · màu · size · giá · tồn kho</p>
    </div>
    <a href="${pageContext.request.contextPath}/variants?idSanPham=${idSanPham}" class="btn">← Quay lại</a>
</div>

<form action="${pageContext.request.contextPath}/variant-form" method="post">
    <input type="hidden" name="action" value="${empty ct ? 'insert' : 'update'}">
    <c:if test="${not empty ct}"><input type="hidden" name="id" value="${ct.id}"></c:if>

    <div class="form-card">
        <div class="form-card-header">THÔNG TIN BIẾN THỂ</div>
        <div class="form-card-body">
            <div class="form-grid">
                <div class="form-group">
                    <label>Sản phẩm <span>*</span></label>
                    <select name="idSanPham" required>
                        <option value="">-- Chọn sản phẩm --</option>
                        <c:forEach items="${listSanPham}" var="sp">
                            <option value="${sp.id}" ${(not empty ct ? ct.idSanPham : idSanPham) == sp.id ? 'selected' : ''}>
                                    ${sp.ten}
                            </option>
                        </c:forEach>
                    </select>
                </div>
                <div class="form-group">
                    <label>Màu sắc <span>*</span></label>
                    <select name="idMauSac" required>
                        <option value="">-- Chọn màu --</option>
                        <c:forEach items="${listMauSac}" var="ms">
                            <option value="${ms.id}" ${ct.idMauSac == ms.id ? 'selected' : ''}>${ms.ten}</option>
                        </c:forEach>
                    </select>
                </div>
                <div class="form-group">
                    <label>Kích thước <span>*</span></label>
                    <select name="idKichThuoc" required>
                        <option value="">-- Chọn size --</option>
                        <c:forEach items="${listKichThuoc}" var="kt">
                            <option value="${kt.id}" ${ct.idKichThuoc == kt.id ? 'selected' : ''}>${kt.ten}</option>
                        </c:forEach>
                    </select>
                </div>
                <div class="form-group">
                    <label>Giá bán <span>*</span></label>
                    <input type="number" step="any" name="gia" value="${ct.gia}" required placeholder="Ví dụ: 450000">
                </div>
                <div class="form-group">
                    <label>Số lượng tồn <span>*</span></label>
                    <input type="number" name="soLuong" value="${ct.soLuong}" required min="0">
                </div>
                <div class="form-group">
                    <label>Mô tả</label>
                    <input type="text" name="moTa" value="${ct.moTa}" placeholder="Ghi chú thêm...">
                </div>
            </div>
        </div>
    </div>

    <div class="form-actions">
        <a href="${pageContext.request.contextPath}/variants?idSanPham=${idSanPham}" class="btn-cancel">Hủy bỏ</a>
        <button type="submit" class="btn-submit">${empty ct ? 'Thêm biến thể' : 'Cập nhật biến thể'}</button>
    </div>
</form>

<%@ include file="_footer.jspf" %>