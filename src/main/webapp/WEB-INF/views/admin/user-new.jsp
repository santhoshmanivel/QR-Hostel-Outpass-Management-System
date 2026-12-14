<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<c:set var="pageTitle" value="Add account"/>
<%@ include file="/WEB-INF/includes/header.jspf" %>
<div class="card mx-auto" style="max-width:680px"><div class="card-body p-4">
  <h1 class="h4 mb-3">Add student account</h1>
  <form method="post" action="${ctx}/admin/users/new" class="row g-3">
    <input type="hidden" name="_csrf" value="${sessionScope.csrf}"><input type="hidden" name="type" value="student">
    <c:choose>
      <c:when test="${type == 'student'}">
        <div class="col-md-6"><label class="form-label" for="registerNo">Register number</label>
          <input class="form-control" id="registerNo" name="registerNo" required maxlength="20" value="<c:out value='${form.registerNo}'/>"></div>
      </c:when>
      <c:otherwise>
        <div class="col-md-6"><label class="form-label" for="username">Username</label>
          <input class="form-control" id="username" name="username" required minlength="4" maxlength="40" value="<c:out value='${form.username}'/>"></div>
      </c:otherwise>
    </c:choose>
    <div class="col-md-6"><label class="form-label" for="fullName">Full name</label>
      <input class="form-control" id="fullName" name="fullName" required maxlength="100" value="<c:out value='${form.fullName}'/>"></div>
    <c:if test="${type == 'student'}">
      <div class="col-md-8"><label class="form-label" for="department">Department</label>
        <select class="form-select" id="department" name="department" required><option value="">Select</option>
          <c:forEach var="d" items="${departments}"><option value="<c:out value='${d}'/>" ${form.department == d ? 'selected' : ''}><c:out value="${d}"/></option></c:forEach>
        </select></div>
      <div class="col-md-4"><label class="form-label" for="year">Year</label>
        <select class="form-select" id="year" name="year" required><option value="">Select</option>
          <c:forEach var="y" begin="1" end="4"><option value="${y}" ${form.year == y ? 'selected' : ''}>Year ${y}</option></c:forEach>
        </select></div>
    </c:if>
    <div class="col-md-7"><label class="form-label" for="email">Email</label>
      <input class="form-control" type="email" id="email" name="email" required maxlength="120" value="<c:out value='${form.email}'/>"></div>
    <div class="col-md-5"><label class="form-label" for="phone">Phone</label>
      <input class="form-control" id="phone" name="phone" required maxlength="16" value="<c:out value='${form.phone}'/>"></div>
    <div class="col-12"><label class="form-label" for="password">Initial password</label>
      <input class="form-control" type="password" id="password" name="password" required minlength="8" maxlength="72" autocomplete="new-password" aria-describedby="pwh">
      <div id="pwh" class="form-text">At least 8 characters with a letter and a digit. Give it to the user securely and ask them to change it.</div></div>
    <div class="col-12 d-flex gap-2"><button class="btn btn-primary" type="submit">Create account</button>
      <a class="btn btn-outline-secondary" href="${ctx}/admin/users?type=${type}">Cancel</a></div>
  </form>
</div></div>
<%@ include file="/WEB-INF/includes/footer.jspf" %>
