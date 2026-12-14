<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<c:set var="pageTitle" value="Gate logs"/>
<%@ include file="/WEB-INF/includes/header.jspf" %>
<h1 class="h3 mb-3">Entry and exit logs</h1>
<div class="card mb-4"><div class="card-header">Currently outside campus (<c:out value="${fn:length(outside)}"/>)</div><div class="table-responsive">
  <table class="table mb-0"><thead><tr><th>Student</th><th>Outpass ID</th><th>Left at</th><th>Due back</th><th>Status</th></tr></thead><tbody>
  <c:forEach var="o" items="${outside}"><tr><td><c:out value="${o.full_name}"/> <span class="small text-secondary"><c:out value="${o.register_no}"/></span></td>
    <td class="ticket-code"><c:out value="${o.outpass_code}"/></td><td><t:dt value="${o.out_time}"/></td><td><t:dt value="${o.expected_return_time}"/></td><td><t:badge status="${o.status}"/></td></tr></c:forEach>
  <c:if test="${empty outside}"><tr><td colspan="5" class="empty">Nobody is outside right now.</td></tr></c:if></tbody></table></div></div>
<form method="get" class="row g-2 mb-3">
  <div class="col-md-3"><label class="visually-hidden" for="q">Search</label><input class="form-control" id="q" name="q" placeholder="Register no. or outpass ID" value="<c:out value='${q}'/>"></div>
  <div class="col-md-2"><label class="visually-hidden" for="type">Event</label><select class="form-select" id="type" name="type">
    <option value="">OUT and IN</option><option value="OUT" ${type == 'OUT' ? 'selected' : ''}>OUT only</option><option value="IN" ${type == 'IN' ? 'selected' : ''}>IN only</option></select></div>
  <div class="col-md-2"><label class="visually-hidden" for="from">From</label><input class="form-control" type="date" id="from" name="from" value="${from}"></div>
  <div class="col-md-2"><label class="visually-hidden" for="to">To</label><input class="form-control" type="date" id="to" name="to" value="${to}"></div>
  <div class="col-auto"><button class="btn btn-primary" type="submit">Filter</button></div></form>
<div class="card"><div class="table-responsive">
  <table class="table table-hover mb-0">
    <thead><tr><th>Event</th><th>Time</th><th>Student</th><th>Outpass ID</th><th>Destination</th><th>Security</th></tr></thead>
    <tbody>
    <c:forEach var="g" items="${rows}">
      <tr><td><span class="status ${g.event_type == 'OUT' ? 'status-out' : 'status-in'}"><c:out value="${g.event_type}"/></span><c:if test="${g.is_late == 1}"> <span class="status status-overdue">LATE</span></c:if></td>
        <td><t:dt value="${g.event_time}"/></td>
        <td><c:out value="${g.full_name}"/><div class="small text-secondary"><c:out value="${g.register_no}"/></div></td>
        <td class="ticket-code"><c:out value="${g.outpass_code}"/></td><td><c:out value="${g.destination}"/></td><td><c:out value="${g.security_name}"/></td></tr>
    </c:forEach>
    <c:if test="${empty rows}"><tr><td colspan="6" class="empty">No gate events match.</td></tr></c:if>
    </tbody></table></div></div>
<%@ include file="/WEB-INF/includes/footer.jspf" %>
