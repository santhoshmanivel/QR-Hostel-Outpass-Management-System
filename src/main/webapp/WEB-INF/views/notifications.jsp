<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<c:set var="pageTitle" value="Alerts"/>
<%@ include file="/WEB-INF/includes/header.jspf" %>
<h1 class="h3 mb-3">Alerts</h1>
<div class="card"><ul class="list-group list-group-flush">
  <c:forEach var="n" items="${notifications}"><li class="list-group-item ${n.is_read == 0 ? 'notif-unread' : ''}">
    <div class="d-flex justify-content-between"><span class="fw-semibold"><c:out value="${n.title}"/></span><span class="small text-secondary"><t:dt value="${n.created_at}"/></span></div>
    <div><c:out value="${n.message}"/></div></li></c:forEach>
  <c:if test="${empty notifications}"><li class="list-group-item empty">You have no alerts.</li></c:if></ul></div>
<%@ include file="/WEB-INF/includes/footer.jspf" %>
