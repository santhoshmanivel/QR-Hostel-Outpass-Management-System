<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<c:set var="pageTitle" value="Accounts"/>
<%@ include file="/WEB-INF/includes/header.jspf" %>
<div class="d-flex flex-wrap justify-content-between align-items-center gap-2 mb-3">
  <h1 class="h3 mb-0">Manage accounts</h1>
  <c:if test="${type == 'student'}"><a class="btn btn-primary" href="${ctx}/admin/users/new?type=student">Add student</a></c:if>
</div>
<ul class="nav nav-pills mb-3">
  <li class="nav-item"><a class="nav-link ${type == 'student' ? 'active' : ''}" href="${ctx}/admin/users?type=student">Students</a></li>
  <li class="nav-item"><a class="nav-link ${type == 'warden' ? 'active' : ''}" href="${ctx}/admin/users?type=warden">Wardens</a></li>
  <li class="nav-item"><a class="nav-link ${type == 'security' ? 'active' : ''}" href="${ctx}/admin/users?type=security">Security staff</a></li>
</ul>
<form method="get" class="row g-2 mb-3">
  <input type="hidden" name="type" value="${type}">
  <div class="col-md-5"><label class="visually-hidden" for="q">Search</label>
    <input class="form-control" id="q" name="q" placeholder="Search name, login or email" value="<c:out value='${q}'/>"></div>
  <div class="col-auto"><button class="btn btn-outline-primary" type="submit">Search</button></div>
</form>
<div class="card"><div class="table-responsive">
  <table class="table table-hover mb-0 align-middle">
    <thead><tr><th><c:out value="${type == 'student' ? 'Register no.' : 'Username'}"/></th><th>Name</th>
      <c:if test="${type == 'student'}"><th>Department</th></c:if><th>Email</th><th>Phone</th><th>Status</th><th>Actions</th></tr></thead>
    <tbody>
    <c:forEach var="u" items="${users}">
      <tr>
        <td class="ticket-code"><c:out value="${u.login}"/></td>
        <td><c:out value="${u.full_name}"/></td>
        <c:if test="${type == 'student'}"><td><c:out value="${u.department}"/> (Y<c:out value="${u.year_of_study}"/>)</td></c:if>
        <td><c:out value="${u.email}"/></td>
        <td><c:out value="${u.phone}"/></td>
        <td><span class="status ${u.status == 'ACTIVE' ? 'status-approved' : 'status-cancelled'}"><c:out value="${u.status}"/></span></td>
        <td class="text-nowrap">
          <form method="post" action="${ctx}/admin/users/status" class="d-inline" data-confirm="${u.status == 'ACTIVE' ? 'Deactivate' : 'Activate'} this account?">
            <input type="hidden" name="_csrf" value="${sessionScope.csrf}"><input type="hidden" name="type" value="${type}">
            <input type="hidden" name="id" value="${u.id}"><input type="hidden" name="active" value="${u.status == 'ACTIVE' ? 'false' : 'true'}">
            <button class="btn btn-sm ${u.status == 'ACTIVE' ? 'btn-outline-danger' : 'btn-outline-success'}" type="submit">${u.status == 'ACTIVE' ? 'Deactivate' : 'Activate'}</button>
          </form>
          <form method="post" action="${ctx}/admin/users/reset-password" class="d-inline-flex gap-1" data-confirm="Reset the password for this account?">
            <input type="hidden" name="_csrf" value="${sessionScope.csrf}"><input type="hidden" name="type" value="${type}"><input type="hidden" name="id" value="${u.id}">
            <label class="visually-hidden" for="pw${u.id}">New password</label>
            <input class="form-control form-control-sm" style="width:9rem" type="password" id="pw${u.id}" name="password" placeholder="New password" minlength="8" required autocomplete="new-password">
            <button class="btn btn-sm btn-outline-secondary" type="submit">Reset</button>
          </form>
        </td>
      </tr>
    </c:forEach>
    <c:if test="${empty users}"><tr><td colspan="7" class="empty">No accounts found.</td></tr></c:if>
    </tbody>
  </table>
</div></div>
<%@ include file="/WEB-INF/includes/footer.jspf" %>
