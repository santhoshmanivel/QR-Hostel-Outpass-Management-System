<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<c:set var="pageTitle" value="${loginRole.label} sign in"/>
<c:set var="bodyClass" value="page-auth"/>
<%@ include file="/WEB-INF/includes/header.jspf" %>
<div class="auth-wrap">
<div class="auth-art d-none d-lg-flex"><img src="${ctx}/assets/images/pass-illustration.svg" width="480" height="420" alt=""></div>
<div class="card auth-card">
  <div class="card-body p-4">
    <img class="role-badge" src="${ctx}/assets/images/role-${loginRole.slug}.svg" width="56" height="56" alt="">
    <h1 class="h4 mb-3"><c:out value="${loginRole.label}"/> sign in</h1>
    <form method="post" action="${ctx}/login/${loginRole.slug}" autocomplete="on">
      <input type="hidden" name="_csrf" value="${sessionScope.csrf}">
      <div class="mb-3">
        <label for="login" class="form-label"><c:choose><c:when test="${loginRole.slug == 'student'}">Register number</c:when><c:otherwise>Username</c:otherwise></c:choose></label>
        <input class="form-control" id="login" name="login" required maxlength="40" autofocus autocomplete="username" value="<c:out value='${loginValue}'/>">
      </div>
      <div class="mb-3">
        <label for="password" class="form-label">Password</label>
        <input class="form-control" type="password" id="password" name="password" required maxlength="72" autocomplete="current-password">
      </div>
      <button class="btn btn-primary w-100" type="submit">Sign in</button>
    </form>
    <a class="forgot-link" href="${ctx}/forgot/${loginRole.slug}">&#128273; Forgot password?</a>
    <hr>
    <div class="small text-center">
      <a href="${ctx}/">Choose another role</a>
    </div>
  </div>
</div>
</div>
<%@ include file="/WEB-INF/includes/footer.jspf" %>
