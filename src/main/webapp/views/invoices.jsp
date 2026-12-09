<%@ include file="_layout.jspf" %>
<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<div class="section-heading"><div><h2>Quản lý hóa đơn</h2><p class="muted">Theo dõi đơn hàng và lịch sử thanh toán</p></div></div>
<div class="panel"><div class="toolbar"><input class="search" placeholder="Tìm mã hóa đơn / khách hàng..."><select><option>Tất cả trạng thái</option><option>Chờ thanh toán</option><option>Hoàn thành</option><option>Đã hủy</option></select></div><div class="table-wrap"><table><thead><tr><th>Mã hóa đơn</th><th>Khách hàng</th><th>Nhân viên</th><th>Ngày tạo</th><th>Tổng tiền</th><th>Trạng thái</th></tr></thead><tbody><tr><td colspan="6" class="table-empty">Chưa kết nối dữ liệu bảng hoa_don.</td></tr></tbody></table></div></div>
<%@ include file="_footer.jspf" %>
