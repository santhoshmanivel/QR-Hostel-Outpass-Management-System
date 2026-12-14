<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<c:set var="pageTitle" value="Forgot password"/>
<c:set var="bodyClass" value="page-auth"/>
<%@ include file="/WEB-INF/includes/header.jspf" %>
<div class="card auth-card">
  <div class="card-body p-4">
    <h1 class="h4 mb-3">&#128273; Forgot password (<c:out value="${forgotRole.label}"/>)</h1>
    <c:choose>
      <c:when test="${forgotRole.slug == 'admin'}">
        <p>An admin password cannot be reset from this page. Ask the project owner to reset it from the server
          (see <code>docs/setup_guide.md</code>, &ldquo;Reset the admin password&rdquo;).</p>
      </c:when>
      <c:otherwise>
        <p class="text-secondary">Enter your <c:out value="${forgotRole.slug == 'student' ? 'register number' : 'username'}"/>.
          The admin will be told, will check who you are, and will give you a temporary password.</p>
        <form method="post" action="${ctx}/forgot/${forgotRole.slug}">
          <input type="hidden" name="_csrf" value="${sessionScope.csrf}">
          <div class="mb-3">
            <label for="login" class="form-label"><c:out value="${forgotRole.slug == 'student' ? 'Register number' : 'Username'}"/></label>
            <input class="form-control" id="login" name="login" required maxlength="40" autofocus value="<c:out value='${loginValue}'/>">
          </div>
          <button class="btn btn-primary w-100" type="submit">Send reset request</button>
        </form>
      </c:otherwise>
    </c:choose>
    <hr>
    <div class="small text-center"><a href="${ctx}/login/${forgotRole.slug}">Back to sign in</a></div>
  </div>
</div>
<%@ include file="/WEB-INF/includes/footer.jspf" %>
