package com.sfi.matrix.app.iam.entity;

import com.sfi.matrix.boot.starter.data.jpa.entity.BaseEntity;
import com.sfi.matrix.boot.starter.data.jpa.logicdelete.JpaDeletedFilterAspect;
import org.hibernate.annotations.Filter;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.Table;
import java.time.LocalDateTime;

/**
 * 统一访问日志：一次 HTTP 请求一条，覆盖成功、业务失败、参数校验失败、权限拒绝、解密失败。
 *
 * <p>由框架层 AccessLogFilter 采集、经 {@code AccessLogRecorder} 扩展点落库；
 * 入参/响应/异常均已脱敏截断，原文不入库。</p>
 *
 * <p>不加租户 @Filter：访问日志是平台级全量审计（匿名请求、跨租户排查都要能查），
 * 且落库发生在异步线程、无登录上下文——按 tenantId 普通字段记录即可，与 SysLoginLog 同理。</p>
 *
 * @author lianghang
 */
@Entity
@Table(name = "sys_access_log")
@Filter(name = JpaDeletedFilterAspect.FILTER_NAME, condition = "deleted = false")
public class SysAccessLog extends BaseEntity {

    @Column(name = "trace_id")
    private String traceId;

    @Column(name = "user_id")
    private Long userId;

    @Column(name = "username")
    private String username;

    @Column(name = "user_type")
    private String userType;

    @Column(name = "tenant_id")
    private String tenantId;

    @Column(name = "request_method")
    private String requestMethod;

    @Column(name = "request_uri")
    private String requestUri;

    @Column(name = "query_string")
    private String queryString;

    @Column(name = "request_body")
    private String requestBody;

    @Column(name = "request_body_truncated")
    private Boolean requestBodyTruncated = Boolean.FALSE;

    @Column(name = "client_ip")
    private String clientIp;

    @Column(name = "ip_region")
    private String ipRegion;

    @Column(name = "user_agent")
    private String userAgent;

    @Column(name = "browser")
    private String browser;

    @Column(name = "os")
    private String os;

    @Column(name = "device_id")
    private String deviceId;

    @Column(name = "http_status")
    private Integer httpStatus;

    @Column(name = "result_code")
    private Integer resultCode;

    @Column(name = "result_msg")
    private String resultMsg;

    @Column(name = "success")
    private Boolean success = Boolean.FALSE;

    @Column(name = "error_msg")
    private String errorMsg;

    @Column(name = "error_stack")
    private String errorStack;

    @Column(name = "response_body")
    private String responseBody;

    @Column(name = "response_body_truncated")
    private Boolean responseBodyTruncated = Boolean.FALSE;

    @Column(name = "module")
    private String module;

    @Column(name = "operation")
    private String operation;

    @Column(name = "begin_time")
    private LocalDateTime beginTime;

    @Column(name = "end_time")
    private LocalDateTime endTime;

    @Column(name = "duration_ms")
    private Long durationMs;

    @Column(name = "deleted")
    private Boolean deleted = Boolean.FALSE;

    public String getTraceId() { return traceId; }
    public void setTraceId(String traceId) { this.traceId = traceId; }
    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }
    public String getUserType() { return userType; }
    public void setUserType(String userType) { this.userType = userType; }
    public String getTenantId() { return tenantId; }
    public void setTenantId(String tenantId) { this.tenantId = tenantId; }
    public String getRequestMethod() { return requestMethod; }
    public void setRequestMethod(String requestMethod) { this.requestMethod = requestMethod; }
    public String getRequestUri() { return requestUri; }
    public void setRequestUri(String requestUri) { this.requestUri = requestUri; }
    public String getQueryString() { return queryString; }
    public void setQueryString(String queryString) { this.queryString = queryString; }
    public String getRequestBody() { return requestBody; }
    public void setRequestBody(String requestBody) { this.requestBody = requestBody; }
    public Boolean getRequestBodyTruncated() { return requestBodyTruncated; }
    public void setRequestBodyTruncated(Boolean requestBodyTruncated) { this.requestBodyTruncated = requestBodyTruncated; }
    public String getClientIp() { return clientIp; }
    public void setClientIp(String clientIp) { this.clientIp = clientIp; }
    public String getIpRegion() { return ipRegion; }
    public void setIpRegion(String ipRegion) { this.ipRegion = ipRegion; }
    public String getUserAgent() { return userAgent; }
    public void setUserAgent(String userAgent) { this.userAgent = userAgent; }
    public String getBrowser() { return browser; }
    public void setBrowser(String browser) { this.browser = browser; }
    public String getOs() { return os; }
    public void setOs(String os) { this.os = os; }
    public String getDeviceId() { return deviceId; }
    public void setDeviceId(String deviceId) { this.deviceId = deviceId; }
    public Integer getHttpStatus() { return httpStatus; }
    public void setHttpStatus(Integer httpStatus) { this.httpStatus = httpStatus; }
    public Integer getResultCode() { return resultCode; }
    public void setResultCode(Integer resultCode) { this.resultCode = resultCode; }
    public String getResultMsg() { return resultMsg; }
    public void setResultMsg(String resultMsg) { this.resultMsg = resultMsg; }
    public Boolean getSuccess() { return success; }
    public void setSuccess(Boolean success) { this.success = success; }
    public String getErrorMsg() { return errorMsg; }
    public void setErrorMsg(String errorMsg) { this.errorMsg = errorMsg; }
    public String getErrorStack() { return errorStack; }
    public void setErrorStack(String errorStack) { this.errorStack = errorStack; }
    public String getResponseBody() { return responseBody; }
    public void setResponseBody(String responseBody) { this.responseBody = responseBody; }
    public Boolean getResponseBodyTruncated() { return responseBodyTruncated; }
    public void setResponseBodyTruncated(Boolean responseBodyTruncated) { this.responseBodyTruncated = responseBodyTruncated; }
    public String getModule() { return module; }
    public void setModule(String module) { this.module = module; }
    public String getOperation() { return operation; }
    public void setOperation(String operation) { this.operation = operation; }
    public LocalDateTime getBeginTime() { return beginTime; }
    public void setBeginTime(LocalDateTime beginTime) { this.beginTime = beginTime; }
    public LocalDateTime getEndTime() { return endTime; }
    public void setEndTime(LocalDateTime endTime) { this.endTime = endTime; }
    public Long getDurationMs() { return durationMs; }
    public void setDurationMs(Long durationMs) { this.durationMs = durationMs; }
    public Boolean getDeleted() { return deleted; }
    public void setDeleted(Boolean deleted) { this.deleted = deleted; }
}
