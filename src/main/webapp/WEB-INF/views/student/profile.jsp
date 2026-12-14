<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<c:set var="pageTitle" value="My profile"/>
<%@ include file="/WEB-INF/includes/header.jspf" %>
<h1 class="h3 mb-3">My profile</h1>
<div class="row g-3">
  <div class="col-lg-6">
    <div class="card"><div class="card-header">Details</div><div class="card-body">
      <dl class="kv mb-3">
        <dt>Name</dt><dd><c:out value="${profile.full_name}"/></dd>
        <dt>Register no.</dt><dd><c:out value="${profile.register_no}"/></dd>
        <dt>Department</dt><dd><c:out value="${profile.department}"/></dd>
        <dt>Year</dt><dd><c:out value="${profile.year_of_study}"/></dd>
      </dl>
      <p class="small text-secondary">Name, register number, department and year can only be changed by the admin.</p>
      <form method="post" action="${ctx}/student/profile" class="row g-3">
        <input type="hidden" name="_csrf" value="${sessionScope.csrf}">
        <div class="col-12"><label class="form-label" for="email">Email</label>
          <input class="form-control" type="email" id="email" name="email" required maxlength="120" value="<c:out value='${profile.email}'/>"></div>
        <div class="col-12"><label class="form-label" for="phone">Phone number</label>
          <input class="form-control" id="phone" name="phone" required maxlength="16" value="<c:out value='${profile.phone}'/>"></div>
        <div class="col-12"><label class="form-label" for="photoUrl">Photo URL (optional)</label>
          <input class="form-control" id="photoUrl" name="photoUrl" maxlength="255" value="<c:out value='${profile.photo_url}'/>" aria-describedby="photoHelp">
          <div id="photoHelp" class="form-text">Shown to security staff when your QR code is scanned. Must start with https://</div></div>
        <div class="col-12"><button class="btn btn-primary" type="submit">Save changes</button></div>
      </form>
    </div></div>
  </div>
  <div class="col-lg-6">
    <div class="card"><div class="card-header">Change password</div><div class="card-body">
      <form method="post" action="${ctx}/student/password" class="row g-3">
        <input type="hidden" name="_csrf" value="${sessionScope.csrf}">
        <div class="col-12"><label class="form-label" for="current">Current password</label>
          <input class="form-control" type="password" id="current" name="current" required autocomplete="current-password"></div>
        <div class="col-12"><label class="form-label" for="password">New password</label>
          <input class="form-control" type="password" id="password" name="password" required minlength="8" autocomplete="new-password"></div>
        <div class="col-12"><label class="form-label" for="confirm">Confirm new password</label>
          <input class="form-control" type="password" id="confirm" name="confirm" required minlength="8" autocomplete="new-password"></div>
        <div class="col-12"><button class="btn btn-outline-primary" type="submit">Change password</button></div>
      </form>
    </div></div>
  </div>
</div>
<%@ include file="/WEB-INF/includes/footer.jspf" %>
