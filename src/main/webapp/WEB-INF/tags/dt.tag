<%@ tag body-content="empty" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ attribute name="value" type="java.util.Date" required="false" rtexprvalue="true" %>
<%@ attribute name="pattern" required="false" rtexprvalue="true" %>
<c:if test="${not empty value}"><c:set var="p" value="${empty pattern ? 'dd MMM yyyy, hh:mm a' : pattern}"/><fmt:formatDate value="${value}" pattern="${p}"/></c:if>
