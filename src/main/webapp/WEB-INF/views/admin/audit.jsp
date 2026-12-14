<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<c:set var="pageTitle" value="Audit log"/>
<%@ include file="/WEB-INF/includes/header.jspf" %>
<h1 class="h3 mb-3">Audit log</h1>
<form method="get" class="row g-2 mb-3">
  <div class="col-md-3"><label class="visually-hidden" for="action">Action</label><select class="form-select" id="action" name="action"><option value="">All actions</option>
    <c:forEach var="a" items="${actions}"><option value="<c:out value='${a.action}'/>" ${action == a.action ? 'selected' : ''}><c:out value="${a.action}"/></option></c:forEach></select></div>
  <div class="col-md-4"><label class="visually-hidden" for="q">Search</label><input class="form-control" id="q" name="q" placeholder="Actor, details or entity" value="<c:out value='${q}'/>"></div>
  <div class="col-auto"><button class="btn btn-primary" type="submit">Filter</button></div></form>
<div class="card"><div class="table-responsive"><table class="table table-sm table-hover mb-0">
  <thead><tr><th>Time</th><th>Actor</th><th>Action</th><th>Entity</th><th>Details</th><th>IP</th></tr></thead><tbody>
  <c:forEach var="r" items="${rows}"><tr><td class="text-nowrap"><t:dt value="${r.created_at}" pattern="dd MMM yyyy, HH:mm:ss"/></td>
    <td><c:out value="${r.actor_name}"/> <span class="small text-secondary">(<c:out value="${r.actor_role}"/>)</span></td>
    <td><code><c:out value="${r.action}"/></code></td><td><c:out value="${r.entity_type}"/> <c:out value="${r.entity_id}"/></td>
    <td><c:out value="${r.details}"/></td><td class="small"><c:out value="${r.ip_address}"/></td></tr></c:forEach>
  <c:if test="${empty rows}"><tr><td colspan="6" class="empty">No audit entries.</td></tr></c:if></tbody></table></div></div>
<%@ include file="/WEB-INF/includes/footer.jspf" %>
