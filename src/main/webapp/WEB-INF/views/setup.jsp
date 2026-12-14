<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<c:set var="pageTitle" value="First admin setup"/>
<c:set var="bodyClass" value="page-auth"/>
<%@ include file="/WEB-INF/includes/header.jspf" %>
<div class="card auth-card" style="max-width:560px">
  <div class="card-body p-4">
    <h1 class="h4 mb-3">First admin setup</h1>
    <c:choose>
      <c:when test="${not setupAvailable}">
        <div class="alert alert-warning mb-0">
          Setup is not available. It only works while no admin exists and a setup token is configured
          (environment variable <code>OUTPASS_SETUP_TOKEN</code>). See <code>docs/setup_guide.md</code>.
        </div>
      </c:when>
      <c:otherwise>
        <p class="text-secondary">Enter the setup token from your server configuration, then choose the admin login. This page stops working after the first admin is created.</p>
        <form method="post" action="${ctx}/setup" class="row g-3">
          <input type="hidden" name="_csrf" value="${sessionScope.csrf}">
          <div class="col-12"><label class="form-label" for="token">Setup token</label>
            <input class="form-control" type="password" id="token" name="token" required autocomplete="off"></div>
          <div class="col-md-6"><label class="form-label" for="username">Username</label>
            <input class="form-control" id="username" name="username" required minlength="4" maxlength="40" value="<c:out value='${form.username}'/>"></div>
          <div class="col-md-6"><label class="form-label" for="fullName">Full name</label>
            <input class="form-control" id="fullName" name="fullName" required maxlength="100" value="<c:out value='${form.fullName}'/>"></div>
          <div class="col-md-7"><label class="form-label" for="email">Email</label>
            <input class="form-control" type="email" id="email" name="email" required value="<c:out value='${form.email}'/>"></div>
          <div class="col-md-5"><label class="form-label" for="phone">Phone</label>
            <input class="form-control" id="phone" name="phone" required value="<c:out value='${form.phone}'/>"></div>
          <div class="col-md-6"><label class="form-label" for="password">Password</label>
            <input class="form-control" type="password" id="password" name="password" required minlength="8" autocomplete="new-password"></div>
          <div class="col-md-6"><label class="form-label" for="confirm">Confirm password</label>
            <input class="form-control" type="password" id="confirm" name="confirm" required minlength="8" autocomplete="new-password"></div>
          <div class="col-12"><button class="btn btn-primary" type="submit">Create admin</button></div>
        </form>
      </c:otherwise>
    </c:choose>
  </div>
</div>
<%@ include file="/WEB-INF/includes/footer.jspf" %>
