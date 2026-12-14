<%@ tag body-content="empty" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%@ attribute name="status" required="true" rtexprvalue="true" %>
<span class="status status-${fn:toLowerCase(status)}"><c:out value="${status}"/></span>
