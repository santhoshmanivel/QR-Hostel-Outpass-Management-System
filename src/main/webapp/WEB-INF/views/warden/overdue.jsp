<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<c:set var="pageTitle" value="Overdue students"/>
<%@ include file="/WEB-INF/includes/header.jspf" %>
<h1 class="h3 mb-3">Overdue students (not yet returned)</h1>
<div class="card"><div class="table-responsive">
  <table class="table table-hover mb-0">
    <thead><tr><th>Student</th><th>Phone</th><th>Outpass ID</th><th>Destination</th><th>Left campus</th><th>Was due</th><th>Overdue by</th><th>Alert raised</th></tr></thead>
    <tbody>
    <c:forEach var="o" items="${overdue}">
      <tr>
        <td><c:out value="${o.full_name}"/><div class="small text-secondary"><c:out value="${o.register_no}"/> &middot; <c:out value="${o.department}"/></div></td>
        <td><c:out value="${o.phone}"/></td>
        <td class="ticket-code"><c:out value="${o.outpass_code}"/></td>
        <td><c:out value="${o.destination}"/></td>
        <td><t:dt value="${o.actual_out_time}"/></td>
        <td><t:dt value="${o.expected_return_time}"/></td>
        <td><span class="status status-overdue"><fmt:formatNumber value="${(o.minutes_overdue - (o.minutes_overdue mod 60)) div 60}" maxFractionDigits="0" groupingUsed="false"/>h <c:out value="${o.minutes_overdue mod 60}"/>m</span></td>
        <td><t:dt value="${o.detected_at}"/></td>
      </tr>
    </c:forEach>
    <c:if test="${empty overdue}"><tr><td colspan="8" class="empty">No overdue students. Everyone who left has returned on time.</td></tr></c:if>
    </tbody>
  </table>
</div></div>
<%@ include file="/WEB-INF/includes/footer.jspf" %>
