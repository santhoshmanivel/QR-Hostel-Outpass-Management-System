<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<c:set var="pageTitle" value="Welcome"/>
<c:set var="bodyClass" value="page-home"/>
<%@ include file="/WEB-INF/includes/header.jspf" %>
<c:if test="${param.loggedout == '1'}"><div class="alert alert-success">You have been signed out.</div></c:if>
<c:if test="${not empty sessionScope.user}">
  <div class="alert alert-info">
    You are signed in as <strong><c:out value="${sessionScope.user.fullName}"/></strong>.
    <a href="${ctx}${sessionScope.user.role.home}" class="alert-link">Open your dashboard</a>
  </div>
</c:if>

<section class="hero" aria-labelledby="heroTitle">
  <div class="hero-photo" role="img" aria-label="Hostel building"></div>
  <div class="hero-wrap">
    <div class="hero-copy">
      <p class="welcome">Welcome to</p>
      <h1 id="heroTitle">Adhi <span>Outpass</span></h1>
      <p class="hero-sub">QR-Based Hostel Outpass Management System</p>
      <p class="lead">A centralized and secure digital system for managing hostel outpasses, entry and exit, and student movement.</p>
      <ul class="hero-points">
        <li><img src="${ctx}/assets/images/feat-secure.svg" width="36" height="36" alt=""><span>Secure<br>Access</span></li>
        <li><img src="${ctx}/assets/images/feat-clock.svg" width="36" height="36" alt=""><span>Real-time<br>Tracking</span></li>
        <li><img src="${ctx}/assets/images/feat-qr.svg" width="36" height="36" alt=""><span>QR Code<br>Verification</span></li>
        <li><img src="${ctx}/assets/images/feat-doc.svg" width="36" height="36" alt=""><span>Easy<br>Management</span></li>
      </ul>
    </div>
  </div>
</section>

<section class="login-panel" aria-labelledby="loginTitle">
  <h2 id="loginTitle">Login to Your Account</h2>
  <p class="sub">Select your role to continue</p>
  <div class="role-grid">
    <a class="role-tile role-student" href="${ctx}/login/student"><img class="icon" src="${ctx}/assets/images/role-student.svg" width="64" height="64" alt=""><span class="t">Student</span><span class="d">Apply for outpass, track status, view history</span><span class="go" aria-hidden="true">&rarr;</span><span class="visually-hidden">Student sign in</span></a>
    <a class="role-tile role-warden" href="${ctx}/login/warden"><img class="icon" src="${ctx}/assets/images/role-warden.svg" width="64" height="64" alt=""><span class="t">Warden</span><span class="d">Approve or reject requests, watch overdue returns</span><span class="go" aria-hidden="true">&rarr;</span><span class="visually-hidden">Warden sign in</span></a>
    <a class="role-tile role-security" href="${ctx}/login/security"><img class="icon" src="${ctx}/assets/images/role-security.svg" width="64" height="64" alt=""><span class="t">Security</span><span class="d">Scan QR, check entry and exit, verify outpass</span><span class="go" aria-hidden="true">&rarr;</span><span class="visually-hidden">Security sign in</span></a>
    <a class="role-tile role-admin" href="${ctx}/login/admin"><img class="icon" src="${ctx}/assets/images/role-admin.svg" width="64" height="64" alt=""><span class="t">Admin</span><span class="d">Create student logins, manage accounts, logs and reports</span><span class="go" aria-hidden="true">&rarr;</span><span class="visually-hidden">Admin sign in</span></a>
  </div>
</section>

<div class="home-steps">
<h2 class="section-title">How it works</h2>
<div class="row row-cols-1 row-cols-sm-2 row-cols-lg-5 g-3">
  <div class="col"><div class="step"><span class="n">1</span><div class="h">Request</div><div class="b">The student enters purpose, destination, times and a parent or guardian phone number.</div></div></div>
  <div class="col"><div class="step"><span class="n">2</span><div class="h">Parent verification</div><div class="b">The warden calls the parent on that number to confirm, then marks the parent as verified.</div></div></div>
  <div class="col"><div class="step"><span class="n">3</span><div class="h">Approve</div><div class="b">After verification the warden approves (or rejects with a reason). Approval creates the QR code.</div></div></div>
  <div class="col"><div class="step"><span class="n">4</span><div class="h">Scan at the gate</div><div class="b">Security scans the QR code to record OUT when leaving and IN on return.</div></div></div>
  <div class="col"><div class="step"><span class="n">5</span><div class="h">Overdue alerts</div><div class="b">Late returns are flagged automatically for the student, wardens and admins.</div></div></div>
</div>
</div>
<%@ include file="/WEB-INF/includes/footer.jspf" %>
