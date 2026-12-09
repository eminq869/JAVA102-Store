<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<!DOCTYPE html><html lang="vi"><head>
<meta charset="UTF-8">
<meta name="viewport" content="width=device-width,initial-scale=1">
<title>Đăng nhập | Denim POS</title>
<link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/style.css">
<link rel="stylesheet"
      href="${pageContext.request.contextPath}/assets/css/style.css">
</head>
<body class="login-page">
<div class="login-card">
  <div class="brand login-brand">
    <span class="brand-mark"></span>
    <span>JAV102<span class="muted">JEANS</span></span>
  </div>
  <div class="login-logo">
    <img src="${pageContext.request.contextPath}/assets/images/logo.png"
         alt="JAV102 Jeans Store">
  </div>
  <p class="eyebrow">HỆ THỐNG QUẢN LÝ CỬA HÀNG</p>
  <h1>Đăng nhập</h1>
  <p class="muted">Đăng nhập để tiếp tục quản lý cửa hàng.</p>
  <% if (request.getAttribute("error") != null) { %>
  <div class="alert"><%= request.getAttribute("error") %></div><% } %>
  <form method="post" action="${pageContext.request.contextPath}/login"><label>Tài khoản / Email</label><input name="username" type="text" placeholder="Nhập tài khoản" required><label>Mật khẩu</label><input name="password" type="password" placeholder="Nhập mật khẩu" required><button class="btn btn-primary full" type="submit">Đăng nhập</button></form><small class="muted">Tài khoản sẽ được xác thực khi kết nối DAO nhân viên.</small></div></body></html>
