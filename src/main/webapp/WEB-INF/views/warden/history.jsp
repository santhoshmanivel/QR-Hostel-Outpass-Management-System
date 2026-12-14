<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<c:set var="pageTitle" value="Decisions"/>
<%@ include file="/WEB-INF/includes/header.jspf" %>
<h1 class="h3 mb-3">Previous decisions</h1>
<form method="get" class="row g-2 mb-3">
  <div class="col-md-4"><label class="form-label visually-hidden" for="q">Search</label>
    <input class="form-control" id="q" name="q" placeholder="Register no., name or outpass ID" value="<c:out value='${q}'/>"></div>
  <div class="col-md-3"><label class="form-label visually-hidden" for="status">Status</label>
    <select class="form-select" id="status" name="status">
      <option value="">All decided</option>
      <c:forEach var="s" items="${['APPROVED','REJECTED','COMPLETED','OVERDUE','REVOKED','EXPIRED']}"><option value="${s}" ${status == s ? 'selected' : ''}>${s}</option></c:forEach>
    </select></div>
  <div class="col-auto"><button class="btn btn-primary" type="submit">Search</button></div>
</form>
<div class="card"><div class="table-responsive">
  <table class="table table-hover mb-0">
    <thead><tr><th>Outpass ID</th><th>Student</th><th>Destination</th><th>Leave</th><th>Return by</th><th>Status</th><th>Decided</th><th></th></tr></thead>
    <tbody>
    <c:forEach var="a" items="${rows}">
      <tr>
        <td class="ticket-code"><c:out value="${a.outpass_code}"/></td>
        <td><c:out value="${a.full_name}"/><div class="small text-secondary"><c:out value="${a.register_no}"/></div></td>
        <td><c:out value="${a.destination}"/></td>
        <td><t:dt value="${a.departure_time}"/></td>
        <td><t:dt value="${a.expected_return_time}"/></td>
        <td><t:badge status="${a.status}"/></td>
        <td><t:dt value="${a.decided_at}"/><div class="small text-secondary"><c:out value="${a.decision_remarks}"/></div></td>
        <td class="text-end"><a class="btn btn-sm btn-outline-primary" href="${ctx}/warden/review?id=${a.id}">Open</a></td>
      </tr>
    </c:forEach>
    <c:if test="${empty rows}"><tr><td colspan="8" class="empty">No matching applications.</td></tr></c:if>
    </tbody>
  </table>
</div></div>
<%@ include file="/WEB-INF/includes/footer.jspf" %>
