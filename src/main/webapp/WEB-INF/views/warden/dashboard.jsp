<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<c:set var="pageTitle" value="Warden dashboard"/>
<%@ include file="/WEB-INF/includes/header.jspf" %>
<h1 class="h3 mb-3">Pending applications</h1>
<div class="row g-3 mb-4">
  <div class="col-6 col-md-3"><div class="stat s-pending"><div class="num"><c:out value="${counts.pending}"/></div><div class="lbl">Pending</div></div></div>
  <div class="col-6 col-md-3"><div class="stat s-approved"><div class="num"><c:out value="${counts.approved}"/></div><div class="lbl">Approved</div></div></div>
  <div class="col-6 col-md-3"><div class="stat s-rejected"><div class="num"><c:out value="${counts.rejected}"/></div><div class="lbl">Rejected</div></div></div>
  <div class="col-6 col-md-3"><div class="stat s-overdue"><div class="num"><c:out value="${counts.overdue}"/></div><div class="lbl">Overdue now</div></div></div>
</div>
<c:if test="${not empty overdue}">
  <div class="alert alert-danger"><strong><c:out value="${fn:length(overdue)}"/> student(s) overdue.</strong>
    <a class="alert-link" href="${ctx}/warden/overdue">See who has not returned</a></div>
</c:if>
<div class="card">
  <div class="card-header d-flex justify-content-between align-items-center gap-2">
    <span>Waiting for your decision</span>
    <input type="search" class="form-control form-control-sm" style="max-width:220px" placeholder="Filter list" aria-label="Filter pending list" data-filter-table="#pendingTable">
  </div>
  <div class="table-responsive">
    <table class="table table-hover mb-0" id="pendingTable">
      <thead><tr><th>Outpass ID</th><th>Student</th><th>Purpose / destination</th><th>Leave</th><th>Return by</th><th>Parent</th><th></th></tr></thead>
      <tbody>
      <c:forEach var="a" items="${pending}">
        <tr>
          <td class="ticket-code"><c:out value="${a.outpass_code}"/></td>
          <td><c:out value="${a.full_name}"/><div class="small text-secondary"><c:out value="${a.register_no}"/> &middot; <c:out value="${a.department}"/></div></td>
          <td><c:out value="${a.purpose}"/><div class="small text-secondary"><c:out value="${a.destination}"/></div></td>
          <td><t:dt value="${a.departure_time}"/></td>
          <td><t:dt value="${a.expected_return_time}"/></td>
          <td><c:choose><c:when test="${empty a.parent_phone}"><span class="small text-secondary">n/a</span></c:when>
            <c:when test="${a.parent_verified == 1}"><span class="status status-approved">VERIFIED</span></c:when>
            <c:otherwise><span class="status status-pending">TO CALL</span></c:otherwise></c:choose></td>
          <td class="text-end"><a class="btn btn-sm btn-primary" href="${ctx}/warden/review?id=${a.id}">Review</a></td>
        </tr>
      </c:forEach>
      <c:if test="${empty pending}"><tr><td colspan="7" class="empty">No pending applications. Nice and quiet.</td></tr></c:if>
      </tbody>
    </table>
  </div>
</div>
<%@ include file="/WEB-INF/includes/footer.jspf" %>
