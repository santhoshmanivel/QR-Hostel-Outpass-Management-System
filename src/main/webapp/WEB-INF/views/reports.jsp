<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<c:set var="pageTitle" value="Reports"/>
<%@ include file="/WEB-INF/includes/header.jspf" %>
<div class="d-flex flex-wrap justify-content-between align-items-center gap-2 mb-3">
  <h1 class="h3 mb-0">Reports</h1>
  <div class="d-flex gap-2">
    <a class="btn btn-sm btn-outline-primary" href="${ctx}/reports/export?type=applications&from=${from}&to=${to}&q=<c:out value='${q}'/>">Export applications (CSV)</a>
    <a class="btn btn-sm btn-outline-primary" href="${ctx}/reports/export?type=gate&from=${from}&to=${to}&q=<c:out value='${q}'/>">Export gate logs (CSV)</a>
  </div>
</div>
<div class="row g-3 mb-4">
  <div class="col-6 col-md-3"><div class="stat"><div class="num"><c:out value="${summary.students}"/></div><div class="lbl">Registered students</div></div></div>
  <div class="col-6 col-md-3"><div class="stat"><div class="num"><c:out value="${summary.total}"/></div><div class="lbl">Total applications</div></div></div>
  <div class="col-6 col-md-3"><div class="stat s-pending"><div class="num"><c:out value="${summary.pending}"/></div><div class="lbl">Pending</div></div></div>
  <div class="col-6 col-md-3"><div class="stat s-approved"><div class="num"><c:out value="${summary.approved}"/></div><div class="lbl">Approved (active)</div></div></div>
  <div class="col-6 col-md-3"><div class="stat s-rejected"><div class="num"><c:out value="${summary.rejected}"/></div><div class="lbl">Rejected</div></div></div>
  <div class="col-6 col-md-3"><div class="stat s-completed"><div class="num"><c:out value="${summary.completed}"/></div><div class="lbl">Completed</div></div></div>
  <div class="col-6 col-md-3"><div class="stat s-overdue"><div class="num"><c:out value="${summary.open_overdue}"/></div><div class="lbl">Current overdue cases</div></div></div>
  <div class="col-6 col-md-3"><div class="stat"><div class="num"><c:out value="${summary.gate_events}"/></div><div class="lbl">Gate events logged</div></div></div>
</div>
<form method="get" class="row g-2 mb-3 align-items-end">
  <div class="col-md-2"><label class="form-label" for="from">From</label><input class="form-control" type="date" id="from" name="from" value="${from}"></div>
  <div class="col-md-2"><label class="form-label" for="to">To</label><input class="form-control" type="date" id="to" name="to" value="${to}"></div>
  <div class="col-md-4"><label class="form-label" for="q">Search by register no. or outpass ID</label><input class="form-control" id="q" name="q" value="<c:out value='${q}'/>"></div>
  <div class="col-auto"><button class="btn btn-primary" type="submit">Apply</button></div>
</form>
<div class="card mb-4"><div class="card-header">Date-wise report</div><div class="table-responsive"><table class="table mb-0">
  <thead><tr><th>Date</th><th>Applications</th><th>Approved</th><th>Rejected</th><th>OUT events</th><th>IN events</th></tr></thead><tbody>
  <c:forEach var="d" items="${days}"><tr><td><fmt:formatDate value="${d.day}" pattern="dd MMM yyyy"/></td>
    <td><c:out value="${d.applications}"/></td><td><c:out value="${d.approved}"/></td><td><c:out value="${d.rejected}"/></td><td><c:out value="${d.outs}"/></td><td><c:out value="${d.ins}"/></td></tr></c:forEach>
  <c:if test="${empty days}"><tr><td colspan="6" class="empty">No activity in this period.</td></tr></c:if></tbody></table></div></div>
<c:if test="${not empty q}">
  <div class="card mb-4"><div class="card-header">Applications matching &ldquo;<c:out value="${q}"/>&rdquo;</div><div class="table-responsive"><table class="table mb-0">
    <thead><tr><th>Outpass ID</th><th>Student</th><th>Destination</th><th>Leave</th><th>Status</th></tr></thead><tbody>
    <c:forEach var="a" items="${appResults}"><tr><td class="ticket-code"><c:out value="${a.outpass_code}"/></td><td><c:out value="${a.full_name}"/> <span class="small text-secondary"><c:out value="${a.register_no}"/></span></td>
      <td><c:out value="${a.destination}"/></td><td><t:dt value="${a.departure_time}"/></td><td><t:badge status="${a.status}"/></td></tr></c:forEach>
    <c:if test="${empty appResults}"><tr><td colspan="5" class="empty">No matching applications.</td></tr></c:if></tbody></table></div></div>
  <div class="card"><div class="card-header">Gate events matching &ldquo;<c:out value="${q}"/>&rdquo;</div><div class="table-responsive"><table class="table mb-0">
    <thead><tr><th>Event</th><th>Time</th><th>Student</th><th>Outpass ID</th></tr></thead><tbody>
    <c:forEach var="g" items="${gateResults}"><tr><td><span class="status ${g.event_type == 'OUT' ? 'status-out' : 'status-in'}"><c:out value="${g.event_type}"/></span></td>
      <td><t:dt value="${g.event_time}"/></td><td><c:out value="${g.full_name}"/> <span class="small text-secondary"><c:out value="${g.register_no}"/></span></td><td class="ticket-code"><c:out value="${g.outpass_code}"/></td></tr></c:forEach>
    <c:if test="${empty gateResults}"><tr><td colspan="4" class="empty">No matching gate events.</td></tr></c:if></tbody></table></div></div>
</c:if>
<%@ include file="/WEB-INF/includes/footer.jspf" %>
