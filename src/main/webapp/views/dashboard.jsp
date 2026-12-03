
<%@ include file="_layout.jspf" %>
<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>

<section class="welcome">
  <div>
    <span class="eyebrow light">JAV102 JEANS STORE</span>
    <h2>Chào mừng trở lại!</h2>
    <p>Quản lý cửa hàng Jeans nhanh chóng và tiện lợi.</p>

    <a class="btn btn-light"
       href="${pageContext.request.contextPath}/pos">
      Mở màn hình bán hàng →
    </a>
  </div>
</section>
<div class="section-heading"><div><h2>Tổng quan cửa hàng</h2><p class="muted">Các khu vực quản lý chính</p></div></div>
<div class="stats">
  <div class="stat-card"><span class="stat-icon blue">▣</span><span class="stat-title">Đơn hàng hôm nay</span><strong>—</strong><small>Chưa kết nối dữ liệu</small></div>
  <div class="stat-card"><span class="stat-icon green">₫</span><span class="stat-title">Doanh thu hôm nay</span><strong>—</strong><small>Chưa kết nối dữ liệu</small></div>
  <div class="stat-card"><span class="stat-icon orange">▤</span><span class="stat-title">Sản phẩm</span><strong>—</strong><small>Chưa kết nối dữ liệu</small></div>
  <div class="stat-card"><span class="stat-icon purple">♙</span><span class="stat-title">Nhân viên</span><strong>—</strong><small>Chưa kết nối dữ liệu</small></div>
</div>
<div class="section-heading"><h2>Truy cập nhanh</h2></div>
<div class="quick-grid">
  <a class="quick-card" href="${pageContext.request.contextPath}/pos"><span class="quick-icon">▣</span><b>Bán hàng POS</b><small>Tạo đơn và thanh toán</small><span class="arrow">→</span></a>
  <a class="quick-card" href="${pageContext.request.contextPath}/products"><span class="quick-icon">▤</span><b>Sản phẩm Jeans</b><small>Quản lý màu, size, tồn kho</small><span class="arrow">→</span></a>
  <a class="quick-card" href="${pageContext.request.contextPath}/employees"><span class="quick-icon">♙</span><b>Nhân viên</b><small>Quản lý tài khoản nhân viên</small><span class="arrow">→</span></a>
  <a class="quick-card" href="${pageContext.request.contextPath}/invoices"><span class="quick-icon">▧</span><b>Hóa đơn</b><small>Tra cứu lịch sử bán hàng</small><span class="arrow">→</span></a>
</div>
<%@ include file="_footer.jspf" %>
