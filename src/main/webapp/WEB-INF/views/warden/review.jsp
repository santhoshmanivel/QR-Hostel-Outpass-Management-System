<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<c:set var="pageTitle" value="Review ${o.outpass_code}"/>
<%@ include file="/WEB-INF/includes/header.jspf" %>
<div class="d-flex justify-content-between align-items-center mb-3">
  <h1 class="h4 mb-0">Application <span class="ticket-code"><c:out value="${o.outpass_code}"/></span></h1>
  <a class="btn btn-outline-secondary" href="${ctx}/warden/dashboard">Back</a>
</div>
<div class="row g-3">
  <div class="col-lg-7">
    <div class="card mb-3"><div class="card-header d-flex justify-content-between">Application details <t:badge status="${o.status}"/></div>
      <div class="card-body">
        <dl class="kv">
          <dt>Student</dt><dd><c:out value="${o.full_name}"/> (<c:out value="${o.register_no}"/>)</dd>
          <dt>Department</dt><dd><c:out value="${o.department}"/>, year <c:out value="${o.year_of_study}"/></dd>
          <dt>Contact</dt><dd><c:out value="${o.phone}"/> &middot; <c:out value="${o.email}"/></dd>
          <dt>Purpose</dt><dd><c:out value="${o.purpose}"/></dd>
          <dt>Destination</dt><dd><c:out value="${o.destination}"/></dd>
          <dt>Departure</dt><dd><t:dt value="${o.departure_time}"/></dd>
          <dt>Expected return</dt><dd><t:dt value="${o.expected_return_time}"/></dd>
          <dt>Parent / guardian</dt><dd>
            <c:choose>
              <c:when test="${empty o.parent_phone}"><span class="text-secondary">No number (older request)</span></c:when>
              <c:otherwise>
                <a class="fw-semibold" href="tel:<c:out value='${o.parent_phone}'/>">&#128222; <c:out value="${o.parent_phone}"/></a>
                <c:choose>
                  <c:when test="${o.parent_verified == 1}"><span class="status status-approved ms-2">VERIFIED</span>
                    <div class="small text-secondary">by <c:out value="${o.parent_verified_by_name}"/> on <t:dt value="${o.parent_verified_at}"/>: <c:out value="${o.parent_verify_note}"/></div></c:when>
                  <c:otherwise><span class="status status-pending ms-2">NOT VERIFIED</span></c:otherwise>
                </c:choose>
              </c:otherwise>
            </c:choose>
          </dd>
          <dt>Student remarks</dt><dd><c:out value="${empty o.remarks ? '-' : o.remarks}"/></dd>
          <dt>Submitted</dt><dd><t:dt value="${o.created_at}"/></dd>
          <c:if test="${not empty o.decided_at}">
            <dt>Decision</dt><dd><c:out value="${o.warden_name}"/> on <t:dt value="${o.decided_at}"/></dd>
            <dt>Decision remarks</dt><dd><c:out value="${empty o.decision_remarks ? '-' : o.decision_remarks}"/></dd>
          </c:if>
          <c:if test="${not empty o.actual_out_time}"><dt>Gate OUT</dt><dd><t:dt value="${o.actual_out_time}"/></dd></c:if>
          <c:if test="${not empty o.actual_in_time}"><dt>Gate IN</dt><dd><t:dt value="${o.actual_in_time}"/></dd></c:if>
        </dl>
      </div></div>
    <div class="card"><div class="card-header">This student's recent applications</div>
      <div class="table-responsive"><table class="table table-sm mb-0">
        <thead><tr><th>ID</th><th>Destination</th><th>Status</th></tr></thead>
        <tbody><c:forEach var="h" items="${studentHistory}" end="5">
          <tr><td class="ticket-code"><c:out value="${h.outpass_code}"/></td><td><c:out value="${h.destination}"/></td><td><t:badge status="${h.status}"/></td></tr>
        </c:forEach></tbody>
      </table></div></div>
  </div>
  <div class="col-lg-5">
    <c:if test="${o.status == 'PENDING'}">
      <c:if test="${not empty o.parent_phone and o.parent_verified != 1}">
        <div class="card mb-3 border-warning"><div class="card-header">Step 1: verify the parent</div><div class="card-body">
          <p class="small mb-2">Call <a href="tel:<c:out value='${o.parent_phone}'/>"><c:out value="${o.parent_phone}"/></a>, confirm the student's outpass, then record the call.</p>
          <form method="post" action="${ctx}/warden/verify-parent" data-confirm="Confirm that you spoke to the parent and they agreed?">
            <input type="hidden" name="_csrf" value="${sessionScope.csrf}"><input type="hidden" name="id" value="${o.id}">
            <label class="form-label" for="pnote">Who did you speak to? What did they confirm?</label>
            <input class="form-control mb-3" id="pnote" name="note" required minlength="3" maxlength="200" placeholder="e.g. Spoke to father, confirmed the visit">
            <button class="btn btn-warning" type="submit">Mark parent verified</button>
          </form>
          <p class="small text-secondary mt-2 mb-0">If the parent does not agree or cannot be reached, reject the request below with that reason.</p>
        </div></div>
      </c:if>
      <div class="card mb-3"><div class="card-header">Approve</div><div class="card-body">
        <form method="post" action="${ctx}/warden/approve" data-confirm="Approve this outpass and generate the QR code?">
          <input type="hidden" name="_csrf" value="${sessionScope.csrf}"><input type="hidden" name="id" value="${o.id}">
          <label class="form-label" for="remarks">Remarks (optional)</label>
          <textarea class="form-control mb-3" id="remarks" name="remarks" rows="2" maxlength="500"></textarea>
          <c:choose>
            <c:when test="${not empty o.parent_phone and o.parent_verified != 1}"><button class="btn btn-success" type="submit" disabled>Approve (verify the parent first)</button></c:when>
            <c:otherwise><button class="btn btn-success" type="submit">Approve and generate QR</button></c:otherwise>
          </c:choose>
        </form></div></div>
      <div class="card"><div class="card-header">Reject</div><div class="card-body">
        <form method="post" action="${ctx}/warden/reject" data-confirm="Reject this outpass request?">
          <input type="hidden" name="_csrf" value="${sessionScope.csrf}"><input type="hidden" name="id" value="${o.id}">
          <label class="form-label" for="reason">Rejection reason (required)</label>
          <textarea class="form-control mb-3" id="reason" name="reason" rows="2" required minlength="3" maxlength="500"></textarea>
          <button class="btn btn-danger" type="submit">Reject</button>
        </form></div></div>
    </c:if>
    <c:if test="${o.status != 'PENDING'}">
      <div class="card"><div class="card-header">Decision</div><div class="card-body">
        <p class="mb-2">This application is <t:badge status="${o.status}"/>.</p>
        <c:if test="${canRevoke}">
          <form method="post" action="${ctx}/warden/revoke" data-confirm="Revoke this outpass? Its QR code will stop working.">
            <input type="hidden" name="_csrf" value="${sessionScope.csrf}"><input type="hidden" name="id" value="${o.id}">
            <label class="form-label" for="rv">Reason for revoking</label>
            <input class="form-control mb-3" id="rv" name="reason" required minlength="3" maxlength="400">
            <button class="btn btn-outline-danger" type="submit">Revoke outpass</button>
          </form>
        </c:if>
      </div></div>
    </c:if>
  </div>
</div>
<%@ include file="/WEB-INF/includes/footer.jspf" %>
