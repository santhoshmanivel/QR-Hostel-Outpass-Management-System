<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<c:set var="pageTitle" value="Application ${o.outpass_code}"/>
<%@ include file="/WEB-INF/includes/header.jspf" %>
<div class="d-flex justify-content-between align-items-center mb-3">
  <h1 class="h4 mb-0">Application <span class="ticket-code"><c:out value="${o.outpass_code}"/></span></h1>
  <a class="btn btn-outline-secondary" href="${ctx}/admin/applications">Back</a></div>
<div class="row g-3">
  <div class="col-lg-7"><div class="card"><div class="card-header d-flex justify-content-between">Details <t:badge status="${o.status}"/></div><div class="card-body">
    <dl class="kv">
      <dt>Student</dt><dd><c:out value="${o.full_name}"/> (<c:out value="${o.register_no}"/>)</dd>
      <dt>Purpose</dt><dd><c:out value="${o.purpose}"/></dd>
      <dt>Destination</dt><dd><c:out value="${o.destination}"/></dd>
      <dt>Departure</dt><dd><t:dt value="${o.departure_time}"/></dd>
      <dt>Expected return</dt><dd><t:dt value="${o.expected_return_time}"/></dd>
      <dt>Parent number</dt><dd><c:out value="${empty o.parent_phone ? '-' : o.parent_phone}"/> <c:if test="${o.parent_verified == 1}"><span class="status status-approved">VERIFIED</span> by <c:out value="${o.parent_verified_by_name}"/> (<c:out value="${o.parent_verify_note}"/>)</c:if></dd>
      <dt>Student remarks</dt><dd><c:out value="${empty o.remarks ? '-' : o.remarks}"/></dd>
      <dt>Decided by</dt><dd><c:out value="${empty o.warden_name ? '-' : o.warden_name}"/> <t:dt value="${o.decided_at}"/></dd>
      <dt>Decision remarks</dt><dd><c:out value="${empty o.decision_remarks ? '-' : o.decision_remarks}"/></dd>
      <dt>Actual OUT</dt><dd><t:dt value="${o.actual_out_time}"/></dd>
      <dt>Actual IN</dt><dd><t:dt value="${o.actual_in_time}"/></dd>
    </dl></div></div></div>
  <div class="col-lg-5">
    <div class="card mb-3"><div class="card-header">Gate records</div><ul class="list-group list-group-flush">
      <c:forEach var="g" items="${gateLogs}"><li class="list-group-item d-flex justify-content-between">
        <span><span class="status ${g.event_type == 'OUT' ? 'status-out' : 'status-in'}"><c:out value="${g.event_type}"/></span> by <c:out value="${g.security_name}"/></span>
        <span class="small"><t:dt value="${g.event_time}"/></span></li></c:forEach>
      <c:if test="${empty gateLogs}"><li class="list-group-item empty">No gate events.</li></c:if></ul></div>
    <c:if test="${canRevoke}"><div class="card"><div class="card-header">Revoke</div><div class="card-body">
      <form method="post" action="${ctx}/admin/revoke" data-confirm="Revoke this outpass? Its QR code will stop working.">
        <input type="hidden" name="_csrf" value="${sessionScope.csrf}"><input type="hidden" name="id" value="${o.id}">
        <label class="form-label" for="rv">Reason</label><input class="form-control mb-3" id="rv" name="reason" required minlength="3" maxlength="400">
        <button class="btn btn-outline-danger" type="submit">Revoke outpass</button></form></div></div></c:if>
  </div></div>
<%@ include file="/WEB-INF/includes/footer.jspf" %>
