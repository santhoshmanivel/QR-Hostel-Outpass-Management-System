<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<c:set var="pageTitle" value="Outpass ${o.outpass_code}"/>
<%@ include file="/WEB-INF/includes/header.jspf" %>
<div class="d-flex justify-content-between align-items-center mb-3 no-print">
  <h1 class="h4 mb-0">Outpass pass</h1>
  <div class="d-flex gap-2">
    <c:if test="${hasQr}"><button type="button" class="btn btn-primary" data-print>Print pass</button></c:if>
    <a class="btn btn-outline-secondary" href="${ctx}/student/dashboard">Back</a>
  </div>
</div>
<div class="ticket mx-auto" style="max-width:760px">
  <div class="ticket-main">
    <div class="d-flex justify-content-between align-items-start mb-2">
      <div><div class="small text-secondary">Adhi Outpass</div><div class="ticket-code fs-5"><c:out value="${o.outpass_code}"/></div></div>
      <t:badge status="${o.status}"/>
    </div>
    <dl>
      <dt>Student</dt><dd><c:out value="${o.full_name}"/> (<c:out value="${o.register_no}"/>)</dd>
      <dt>Department</dt><dd><c:out value="${o.department}"/>, year <c:out value="${o.year_of_study}"/></dd>
      <dt>Purpose</dt><dd><c:out value="${o.purpose}"/></dd>
      <dt>Destination</dt><dd><c:out value="${o.destination}"/></dd>
      <dt>Leave from</dt><dd><t:dt value="${o.departure_time}"/></dd>
      <dt>Return by</dt><dd><t:dt value="${o.expected_return_time}"/></dd>
      <dt>Parent verified</dt><dd><c:choose><c:when test="${empty o.parent_phone}">-</c:when><c:when test="${o.parent_verified == 1}">Yes (<t:dt value="${o.parent_verified_at}"/>)</c:when><c:otherwise>No</c:otherwise></c:choose></dd>
      <dt>Approved by</dt><dd><c:out value="${empty o.warden_name ? 'Not decided yet' : o.warden_name}"/><c:if test="${not empty o.decided_at}"> on <t:dt value="${o.decided_at}"/></c:if></dd>
      <c:if test="${not empty o.decision_remarks}"><dt>Remarks</dt><dd><c:out value="${o.decision_remarks}"/></dd></c:if>
      <c:if test="${not empty o.actual_out_time}"><dt>Gate OUT</dt><dd><t:dt value="${o.actual_out_time}"/></dd></c:if>
      <c:if test="${not empty o.actual_in_time}"><dt>Gate IN</dt><dd><t:dt value="${o.actual_in_time}"/></dd></c:if>
    </dl>
  </div>
  <div class="ticket-stub">
    <c:choose>
      <c:when test="${hasQr}">
        <img src="${ctx}/student/qr?id=${o.id}" alt="QR code for outpass ${o.outpass_code}" width="168" height="168">
        <div class="small mt-1">Show at the gate (OUT and IN)</div>
      </c:when>
      <c:otherwise>
        <div class="text-secondary small" style="max-width:170px">
          No QR code is available. A QR code exists only while the outpass is approved and not yet used.
        </div>
      </c:otherwise>
    </c:choose>
  </div>
</div>
<%@ include file="/WEB-INF/includes/footer.jspf" %>
