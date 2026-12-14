<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<c:set var="pageTitle" value="All applications"/>
<%@ include file="/WEB-INF/includes/header.jspf" %>
<h1 class="h3 mb-3">All outpass applications</h1>
<form method="get" class="row g-2 mb-3">
  <div class="col-md-3"><label class="visually-hidden" for="q">Search</label>
    <input class="form-control" id="q" name="q" placeholder="Register no. or outpass ID" value="<c:out value='${q}'/>"></div>
  <div class="col-md-2"><label class="visually-hidden" for="status">Status</label>
    <select class="form-select" id="status" name="status"><option value="">All statuses</option>
      <c:forEach var="s" items="${['PENDING','APPROVED','REJECTED','CANCELLED','REVOKED','EXPIRED','COMPLETED','OVERDUE']}"><option value="${s}" ${status == s ? 'selected' : ''}>${s}</option></c:forEach></select></div>
  <div class="col-md-2"><label class="visually-hidden" for="from">From</label><input class="form-control" type="date" id="from" name="from" value="${from}"></div>
  <div class="col-md-2"><label class="visually-hidden" for="to">To</label><input class="form-control" type="date" id="to" name="to" value="${to}"></div>
  <div class="col-auto"><button class="btn btn-primary" type="submit">Filter</button></div>
</form>
<div class="card"><div class="table-responsive">
  <table class="table table-hover mb-0">
    <thead><tr><th>Outpass ID</th><th>Student</th><th>Destination</th><th>Leave</th><th>Return by</th><th>Status</th><th>Created</th><th></th></tr></thead>
    <tbody>
    <c:forEach var="a" items="${rows}">
      <tr><td class="ticket-code"><c:out value="${a.outpass_code}"/></td>
        <td><c:out value="${a.full_name}"/><div class="small text-secondary"><c:out value="${a.register_no}"/></div></td>
        <td><c:out value="${a.destination}"/></td><td><t:dt value="${a.departure_time}"/></td><td><t:dt value="${a.expected_return_time}"/></td>
        <td><t:badge status="${a.status}"/></td><td><t:dt value="${a.created_at}"/></td>
        <td class="text-end"><a class="btn btn-sm btn-outline-primary" href="${ctx}/admin/application?id=${a.id}">Open</a></td></tr>
    </c:forEach>
    <c:if test="${empty rows}"><tr><td colspan="8" class="empty">No applications match.</td></tr></c:if>
    </tbody></table></div></div>
<%@ include file="/WEB-INF/includes/footer.jspf" %>
