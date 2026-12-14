<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<c:set var="pageTitle" value="Admin overview"/>
<%@ include file="/WEB-INF/includes/header.jspf" %>
<h1 class="h3 mb-3">System overview</h1>
<div class="row g-3 mb-4">
  <div class="col-6 col-md-3"><div class="stat"><div class="num"><c:out value="${summary.students}"/></div><div class="lbl">Registered students</div></div></div>
  <div class="col-6 col-md-3"><div class="stat"><div class="num"><c:out value="${summary.total}"/></div><div class="lbl">Total applications</div></div></div>
  <div class="col-6 col-md-3"><div class="stat s-pending"><div class="num"><c:out value="${summary.pending}"/></div><div class="lbl">Pending</div></div></div>
  <div class="col-6 col-md-3"><div class="stat s-approved"><div class="num"><c:out value="${summary.approved}"/></div><div class="lbl">Approved (active)</div></div></div>
  <div class="col-6 col-md-3"><div class="stat s-rejected"><div class="num"><c:out value="${summary.rejected}"/></div><div class="lbl">Rejected</div></div></div>
  <div class="col-6 col-md-3"><div class="stat s-completed"><div class="num"><c:out value="${summary.completed}"/></div><div class="lbl">Completed</div></div></div>
  <div class="col-6 col-md-3"><div class="stat"><div class="num"><c:out value="${summary.outside_now}"/></div><div class="lbl">Students outside now</div></div></div>
  <div class="col-6 col-md-3"><div class="stat s-overdue"><div class="num"><c:out value="${summary.open_overdue}"/></div><div class="lbl">Overdue cases</div></div></div>
</div>
<div class="row g-3">
  <div class="col-lg-8">
    <div class="card"><div class="card-header d-flex justify-content-between">Overdue students <a class="small" href="${ctx}/admin/overdue">View all</a></div>
      <div class="table-responsive"><table class="table mb-0">
        <thead><tr><th>Student</th><th>Outpass ID</th><th>Was due</th></tr></thead>
        <tbody>
        <c:forEach var="o" items="${overdue}" end="4">
          <tr><td><c:out value="${o.full_name}"/> <span class="small text-secondary"><c:out value="${o.register_no}"/></span></td>
              <td class="ticket-code"><c:out value="${o.outpass_code}"/></td><td><t:dt value="${o.expected_return_time}"/></td></tr>
        </c:forEach>
        <c:if test="${empty overdue}"><tr><td colspan="3" class="empty">No overdue students.</td></tr></c:if>
        </tbody></table></div></div>
  </div>
  <div class="col-lg-4">
    <div class="card"><div class="card-header">Overdue monitor</div><div class="card-body">
      <p class="mb-1">Scheduler: <strong><c:out value="${monitorRunning ? 'running' : 'stopped'}"/></strong></p>
      <p class="mb-1 small">Last run: <c:choose><c:when test="${empty monitorLastRun}">not yet</c:when><c:otherwise><t:dt value="${monitorLastRun}"/></c:otherwise></c:choose></p>
      <p class="small text-secondary">Result: <c:out value="${monitorLastResult}"/></p>
      <form method="post" action="${ctx}/admin/overdue/run">
        <input type="hidden" name="_csrf" value="${sessionScope.csrf}">
        <button class="btn btn-sm btn-outline-primary" type="submit">Run check now</button>
      </form>
    </div></div>
  </div>
</div>
<%@ include file="/WEB-INF/includes/footer.jspf" %>
