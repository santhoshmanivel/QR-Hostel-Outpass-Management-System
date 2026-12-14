<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<c:set var="pageTitle" value="My history"/>
<%@ include file="/WEB-INF/includes/header.jspf" %>
<h1 class="h3 mb-3">My outpass history</h1>
<div class="card mb-4">
  <div class="card-header">Applications</div>
  <div class="table-responsive">
    <table class="table table-hover mb-0" id="appsTable">
      <thead><tr><th>Outpass ID</th><th>Destination</th><th>Leave</th><th>Return by</th><th>Actual OUT</th><th>Actual IN</th><th>Status</th><th>Remarks</th></tr></thead>
      <tbody>
      <c:forEach var="a" items="${apps}">
        <tr>
          <td class="ticket-code"><c:out value="${a.outpass_code}"/></td>
          <td><c:out value="${a.destination}"/></td>
          <td><t:dt value="${a.departure_time}"/></td>
          <td><t:dt value="${a.expected_return_time}"/></td>
          <td><t:dt value="${a.actual_out_time}"/></td>
          <td><t:dt value="${a.actual_in_time}"/><c:if test="${a.returned_late == 1}"> <span class="status status-overdue">LATE</span></c:if></td>
          <td><t:badge status="${a.status}"/></td>
          <td><c:out value="${a.decision_remarks}"/></td>
        </tr>
      </c:forEach>
      <c:if test="${empty apps}"><tr><td colspan="8" class="empty">Nothing here yet.</td></tr></c:if>
      </tbody>
    </table>
  </div>
</div>
<div class="card">
  <div class="card-header">Gate OUT / IN records</div>
  <div class="table-responsive">
    <table class="table mb-0">
      <thead><tr><th>Event</th><th>Time</th><th>Outpass ID</th><th>Destination</th><th>Recorded by</th></tr></thead>
      <tbody>
      <c:forEach var="g" items="${gateLogs}">
        <tr>
          <td><span class="status ${g.event_type == 'OUT' ? 'status-out' : 'status-in'}"><c:out value="${g.event_type}"/></span><c:if test="${g.is_late == 1}"> <span class="status status-overdue">LATE</span></c:if></td>
          <td><t:dt value="${g.event_time}"/></td>
          <td class="ticket-code"><c:out value="${g.outpass_code}"/></td>
          <td><c:out value="${g.destination}"/></td>
          <td><c:out value="${g.security_name}"/></td>
        </tr>
      </c:forEach>
      <c:if test="${empty gateLogs}"><tr><td colspan="5" class="empty">No gate records yet.</td></tr></c:if>
      </tbody>
    </table>
  </div>
</div>
<%@ include file="/WEB-INF/includes/footer.jspf" %>
