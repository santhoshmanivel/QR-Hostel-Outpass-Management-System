<%@ page contentType="text/html;charset=UTF-8" language="java" isErrorPage="true" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<c:set var="code" value="${requestScope['jakarta.servlet.error.status_code']}"/>
<c:set var="pageTitle" value="Something went wrong"/>
<c:set var="bodyClass" value="page-auth"/>
<%@ include file="/WEB-INF/includes/header.jspf" %>
<div class="card auth-card" style="max-width:560px">
  <div class="card-body p-4">
    <c:choose>
      <c:when test="${code == 403}">
        <h1 class="h4">Not allowed</h1>
        <p><c:out value="${empty requestScope['jakarta.servlet.error.message'] ? 'You do not have permission to open this page.' : requestScope['jakarta.servlet.error.message']}"/></p>
      </c:when>
      <c:when test="${code == 404}">
        <h1 class="h4">Page not found</h1>
        <p>The page or record you asked for does not exist, or it is not yours to view.</p>
      </c:when>
      <c:otherwise>
        <h1 class="h4">Something went wrong</h1>
        <p>The request could not be completed. Please try again. If it keeps happening, tell the admin.</p>
      </c:otherwise>
    </c:choose>
    <a class="btn btn-primary" href="${ctx}/">Back to start</a>
  </div>
</div>
<%@ include file="/WEB-INF/includes/footer.jspf" %>
