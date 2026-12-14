<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<c:set var="pageTitle" value="Student registration"/>
<c:set var="bodyClass" value="page-auth"/>
<%@ include file="/WEB-INF/includes/header.jspf" %>
<div class="card mx-auto" style="max-width:640px">
  <div class="card-body p-4">
    <h1 class="h4 mb-3">Create your student account</h1>
    <form method="post" action="${ctx}/register" novalidate class="row g-3">
      <input type="hidden" name="_csrf" value="${sessionScope.csrf}">
      <div class="col-md-6">
        <label class="form-label" for="registerNo">Register number</label>
        <input class="form-control" id="registerNo" name="registerNo" required minlength="5" maxlength="20" pattern="[A-Za-z0-9]{5,20}" value="<c:out value='${form.registerNo}'/>">
      </div>
      <div class="col-md-6">
        <label class="form-label" for="fullName">Full name</label>
        <input class="form-control" id="fullName" name="fullName" required maxlength="100" value="<c:out value='${form.fullName}'/>">
      </div>
      <div class="col-md-8">
        <label class="form-label" for="department">Department</label>
        <select class="form-select" id="department" name="department" required>
          <option value="">Select department</option>
          <c:forEach var="d" items="${departments}"><option value="<c:out value='${d}'/>" ${form.department == d ? 'selected' : ''}><c:out value="${d}"/></option></c:forEach>
        </select>
      </div>
      <div class="col-md-4">
        <label class="form-label" for="year">Year of study</label>
        <select class="form-select" id="year" name="year" required>
          <option value="">Select</option>
          <c:forEach var="y" begin="1" end="4"><option value="${y}" ${form.year == y ? 'selected' : ''}>Year ${y}</option></c:forEach>
        </select>
      </div>
      <div class="col-md-7">
        <label class="form-label" for="email">Email</label>
        <input class="form-control" type="email" id="email" name="email" required maxlength="120" value="<c:out value='${form.email}'/>">
      </div>
      <div class="col-md-5">
        <label class="form-label" for="phone">Phone number</label>
        <input class="form-control" type="tel" id="phone" name="phone" required maxlength="16" value="<c:out value='${form.phone}'/>">
      </div>
      <div class="col-md-6">
        <label class="form-label" for="password">Password</label>
        <input class="form-control" type="password" id="password" name="password" required minlength="8" maxlength="72" autocomplete="new-password" aria-describedby="pwHelp">
        <div id="pwHelp" class="form-text">At least 8 characters with a letter and a digit.</div>
      </div>
      <div class="col-md-6">
        <label class="form-label" for="confirm">Confirm password</label>
        <input class="form-control" type="password" id="confirm" name="confirm" required minlength="8" maxlength="72" autocomplete="new-password">
      </div>
      <div class="col-12 d-flex gap-2">
        <button class="btn btn-primary" type="submit">Create account</button>
        <a class="btn btn-outline-secondary" href="${ctx}/login/student">I already have an account</a>
      </div>
    </form>
  </div>
</div>
<%@ include file="/WEB-INF/includes/footer.jspf" %>
