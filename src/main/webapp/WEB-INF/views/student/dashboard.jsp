<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<c:set var="pageTitle" value="My dashboard"/>
<%@ include file="/WEB-INF/includes/header.jspf" %>
<div class="d-flex flex-wrap justify-content-between align-items-center gap-2 mb-3">
  <div>
    <h1 class="h3 mb-0">Hello, <c:out value="${profile.full_name}"/></h1>
    <div class="text-secondary"><c:out value="${profile.register_no}"/> &middot; <c:out value="${profile.department}"/>, year <c:out value="${profile.year_of_study}"/></div>
  </div>
  <div class="d-flex align-items-center gap-2">
    <span class="status ${campusStatus == 'OUTSIDE' ? 'status-out' : 'status-in'}" title="Based on your latest gate scan">Campus status: <c:out value="${campusStatus}"/></span>
    <a class="btn btn-primary" href="${ctx}/student/apply">New outpass request</a>
  </div>
</div>

<c:if test="${not empty overduePasses}">
  <div class="alert alert-danger" role="alert">
    <strong>Overdue return.</strong> You have not returned on time for
    <c:forEach var="o" items="${overduePasses}" varStatus="st"><c:out value="${o.outpass_code}"/><c:if test="${not st.last}">, </c:if></c:forEach>.
    Return to campus and report to the security gate immediately.
  </div>
</c:if>

<div class="row g-3 mb-4">
  <div class="col-6 col-md"><div class="stat s-pending"><div class="num"><c:out value="${counts.pending}"/></div><div class="lbl">Pending</div></div></div>
  <div class="col-6 col-md"><div class="stat s-approved"><div class="num"><c:out value="${counts.approved}"/></div><div class="lbl">Approved</div></div></div>
  <div class="col-6 col-md"><div class="stat s-completed"><div class="num"><c:out value="${counts.completed}"/></div><div class="lbl">Completed</div></div></div>
  <div class="col-6 col-md"><div class="stat s-rejected"><div class="num"><c:out value="${counts.rejected}"/></div><div class="lbl">Rejected</div></div></div>
  <div class="col-12 col-md"><div class="stat s-overdue"><div class="num"><c:out value="${counts.overdue}"/></div><div class="lbl">Overdue</div></div></div>
</div>

<h2 class="h5">My QR passes</h2>
<c:choose>
  <c:when test="${empty activePasses}">
    <div class="card mb-4"><div class="empty">No approved outpass right now. Submit a request and your QR code appears here after the warden approves it.</div></div>
  </c:when>
  <c:otherwise>
    <div class="row g-3 mb-4">
      <c:forEach var="o" items="${activePasses}">
        <div class="col-lg-6">
          <div class="ticket ${o.status == 'OVERDUE' ? 'is-overdue' : ''}">
            <div class="ticket-main">
              <div class="d-flex justify-content-between align-items-start mb-2">
                <span class="ticket-code"><c:out value="${o.outpass_code}"/></span>
                <t:badge status="${o.status}"/>
              </div>
              <dl>
                <dt>Destination</dt><dd><c:out value="${o.destination}"/></dd>
                <dt>Leave from</dt><dd><t:dt value="${o.departure_time}"/></dd>
                <dt>Return by</dt><dd><t:dt value="${o.expected_return_time}"/></dd>
                <dt>Gate</dt><dd>
                  <c:choose>
                    <c:when test="${empty o.actual_out_time}">Not out yet</c:when>
                    <c:otherwise>OUT <t:dt value="${o.actual_out_time}"/></c:otherwise>
                  </c:choose>
                </dd>
              </dl>
              <a class="btn btn-sm btn-outline-primary mt-3" href="${ctx}/student/pass?id=${o.id}">View / print pass</a>
            </div>
            <div class="ticket-stub">
              <img src="${ctx}/student/qr?id=${o.id}" alt="QR code for outpass ${o.outpass_code}" width="168" height="168">
              <div class="small text-secondary mt-1">Show this at the gate</div>
            </div>
          </div>
        </div>
      </c:forEach>
    </div>
  </c:otherwise>
</c:choose>

<div class="card mb-4">
  <div class="card-header">My applications</div>
  <div class="table-responsive">
    <table class="table table-hover mb-0">
      <thead><tr><th>Outpass ID</th><th>Purpose / destination</th><th>Leave</th><th>Return by</th><th>Status</th><th>Warden remarks</th><th></th></tr></thead>
      <tbody>
      <c:forEach var="a" items="${apps}">
        <tr>
          <td class="ticket-code"><c:out value="${a.outpass_code}"/></td>
          <td><c:out value="${a.purpose}"/><div class="small text-secondary"><c:out value="${a.destination}"/></div></td>
          <td><t:dt value="${a.departure_time}"/></td>
          <td><t:dt value="${a.expected_return_time}"/></td>
          <td><t:badge status="${a.status}"/><c:if test="${a.status == 'PENDING' and not empty a.parent_phone}"><div class="small text-secondary mt-1"><c:out value="${a.parent_verified == 1 ? 'Parent verified' : 'Waiting for parent call'}"/></div></c:if></td>
          <td><c:out value="${a.decision_remarks}"/></td>
          <td class="text-end text-nowrap">
            <c:if test="${a.status == 'APPROVED' or a.status == 'OVERDUE'}"><a class="btn btn-sm btn-outline-primary" href="${ctx}/student/pass?id=${a.id}">Pass</a></c:if>
            <c:if test="${a.status == 'PENDING'}">
              <form method="post" action="${ctx}/student/cancel" class="d-inline" data-confirm="Cancel this outpass request?">
                <input type="hidden" name="_csrf" value="${sessionScope.csrf}"><input type="hidden" name="id" value="${a.id}">
                <button class="btn btn-sm btn-outline-danger" type="submit">Cancel</button>
              </form>
            </c:if>
          </td>
        </tr>
      </c:forEach>
      <c:if test="${empty apps}"><tr><td colspan="7" class="empty">You have not submitted any outpass requests yet.</td></tr></c:if>
      </tbody>
    </table>
  </div>
</div>

<div class="row g-3">
  <div class="col-lg-6">
    <div class="card h-100"><div class="card-header d-flex justify-content-between">Recent alerts <a href="${ctx}/notifications" class="small">All alerts</a></div>
      <ul class="list-group list-group-flush">
        <c:forEach var="n" items="${notifications}">
          <li class="list-group-item ${n.is_read == 0 ? 'notif-unread' : ''}">
            <div class="fw-semibold"><c:out value="${n.title}"/></div>
            <div class="small"><c:out value="${n.message}"/></div>
            <div class="small text-secondary"><t:dt value="${n.created_at}"/></div>
          </li>
        </c:forEach>
        <c:if test="${empty notifications}"><li class="list-group-item empty">No alerts yet.</li></c:if>
      </ul>
    </div>
  </div>
  <div class="col-lg-6">
    <div class="card h-100"><div class="card-header d-flex justify-content-between">Latest gate records <a href="${ctx}/student/history" class="small">Full history</a></div>
      <ul class="list-group list-group-flush">
        <c:forEach var="g" items="${gateLogs}">
          <li class="list-group-item d-flex justify-content-between align-items-center">
            <span><span class="status ${g.event_type == 'OUT' ? 'status-out' : 'status-in'}"><c:out value="${g.event_type}"/></span>
              <span class="ticket-code ms-2"><c:out value="${g.outpass_code}"/></span><c:if test="${g.is_late == 1}"> <span class="status status-overdue">LATE</span></c:if></span>
            <span class="small text-secondary"><t:dt value="${g.event_time}"/></span>
          </li>
        </c:forEach>
        <c:if test="${empty gateLogs}"><li class="list-group-item empty">No gate records yet.</li></c:if>
      </ul>
    </div>
  </div>
</div>
<%@ include file="/WEB-INF/includes/footer.jspf" %>
