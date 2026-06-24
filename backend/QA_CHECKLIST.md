# HookFlow Backend - Pre-Production QA Checklist

## ✅ Code Quality & Security

### Compilation & Build
- [ ] `./mvnw clean compile` completes without warnings
- [ ] `./mvnw clean package` generates JAR successfully (54 MB)
- [ ] No hardcoded secrets in code
- [ ] No `System.out.println()` or `printStackTrace()` calls
- [ ] All imports are valid and organized
- [ ] No circular dependencies

### Code Review
- [ ] All custom exceptions are properly documented
- [ ] Error messages are user-friendly and don't expose internals
- [ ] Logging uses SLF4J exclusively (not System.out)
- [ ] No commented-out debug code left
- [ ] Method signatures are clear with proper JavaDoc
- [ ] Null safety is ensured throughout codebase

---

## ✅ Testing

### Unit Tests
- [ ] All unit tests pass: `./mvnw test`
- [ ] MetaWebhookSignatureValidatorTest: 4/4 tests pass
- [ ] MetaSignedRequestDecoderTest: All tests pass
- [ ] InstagramPostServiceTest: All tests pass
- [ ] AppApplicationTests: Spring context loads successfully
- [ ] No flaky tests (tests pass consistently)

### Test Coverage
- [ ] KeywordMatcher has comprehensive null-handling tests
- [ ] WebhookController has edge case tests
- [ ] InstagramClient has timeout and retry tests
- [ ] AutomationService has error scenario tests

---

## ✅ Database Configuration

### UTF-8 Support
- [ ] All JPA entities have explicit UTF-8 charset: `CHARACTER SET utf8mb4`
- [ ] Database connection string includes: `characterEncoding=utf8mb4&useUnicode=true`
- [ ] MySQL database created with: `CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci`
- [ ] Test data includes emojis and special characters
- [ ] Verified: `SELECT CHARSET FROM INFORMATION_SCHEMA.SCHEMATA WHERE SCHEMA_NAME='hookflow'`

### Tables Verification
- [ ] `automation_rules` table exists with proper columns
- [ ] `automation_logs` table exists with proper columns
- [ ] `connected_accounts` table exists with proper columns
- [ ] `instagram_posts` table exists with proper columns
- [ ] All text columns have utf8mb4 charset
- [ ] Primary keys are properly indexed
- [ ] Foreign key relationships are intact

### Connection Pooling
- [ ] HikariCP pool configured: `maximum-pool-size=10` (dev), `20` (prod)
- [ ] Connection timeout: 20-30 seconds
- [ ] Idle timeout: 10 minutes
- [ ] Max lifetime: 30 minutes
- [ ] Tested: Connection pool under load

---

## ✅ API Security

### Token Management
- [ ] Instagram API token is NOT in application.properties
- [ ] Token is passed via `Authorization: Bearer` header
- [ ] Token is NOT logged in debug output
- [ ] Token validation happens on client initialization
- [ ] Token length validation present (>10 characters check)

### Input Validation
- [ ] Comment text truncated to 4096 characters max
- [ ] Usernames handled safely (max 255 chars)
- [ ] IDs validated as non-empty strings
- [ ] Webhook payload structure validated at every level
- [ ] No SQL injection vulnerabilities

### Error Handling
- [ ] Sensitive data not exposed in error responses
- [ ] API returns semantic HTTP status codes (403, 503, etc.)
- [ ] Error messages are generic in production (not implementation details)
- [ ] Stack traces logged but not sent to client

---

## ✅ Webhook Processing

### Signature Validation
- [ ] HMAC-SHA256 validation enabled for production
- [ ] Development mode allows signature validation bypass with warning
- [ ] Invalid signatures return 403 Forbidden in production
- [ ] Signature validation logs include expected vs actual values

### Payload Processing
- [ ] Nested structure validated: entry → changes → value
- [ ] Null checks at every nesting level
- [ ] Only "comments" field type is processed
- [ ] Comment text is cleaned (trim, normalize, truncate)
- [ ] Always returns 200 OK to Meta (even on failure)

### Comment Matching
- [ ] Keywords are case-insensitive (normalized to uppercase)
- [ ] Whitespace is handled (multiple spaces → single space)
- [ ] Matching is substring-based (uses .contains())
- [ ] No regex complications (simple string matching)
- [ ] Keyword validation ensures non-empty, <=255 chars

---

## ✅ Message Delivery

### Instagram API Integration
- [ ] Access token is valid and hasn't expired
- [ ] Token has required scopes: `instagram_basic,instagram_manage_messages`
- [ ] API endpoint: `https://graph.instagram.com/v20.0/me/messages`
- [ ] Retries enabled for transient errors (5xx, 429)
- [ ] Timeout protection: 10 second max request time
- [ ] Exponential backoff between retries (1s, 2s)

### Error Scenarios
- [ ] OAuth token expiration (Error 190) logged with context
- [ ] Rate limiting (429) triggers exponential backoff retry
- [ ] Network timeouts are caught and logged
- [ ] Database failures don't prevent webhook acknowledgment
- [ ] All errors are logged to AutomationLog table

---

## ✅ Database Logging

### AutomationLog Table
- [ ] Every automation attempt is logged (success or failure)
- [ ] Log includes: user ID, username, keyword, message, timestamp
- [ ] Error messages are captured even on API failures
- [ ] Timestamp is always set correctly (LocalDateTime.now())
- [ ] Success/failure boolean is accurate
- [ ] Records are persisted even if AutomationLog save fails separately

### Audit Trail
- [ ] Can trace any user's automation history
- [ ] Can see exact error messages for debugging
- [ ] Can generate success/failure reports
- [ ] Data retention policy documented
- [ ] Old logs archived after 90 days (configurable)

---

## ✅ Configuration

### application.properties
- [ ] No secrets in default values
- [ ] Environment variables used for all credentials
- [ ] UTF-8 charset specified in database URL
- [ ] Hibernate batch size optimized: 20
- [ ] Connection pool sizes appropriate for workload
- [ ] Logging levels correct for environment
- [ ] CORS origins restricted to frontend URL
- [ ] Server port: 8080

### Production Configuration
- [ ] application-prod.properties.example created
- [ ] All required environment variables documented
- [ ] Safe defaults provided where applicable
- [ ] Configuration can be loaded from environment only
- [ ] No file-based secrets

---

## ✅ Performance

### Database Optimization
- [ ] Connection pooling enabled (HikariCP)
- [ ] Batch processing enabled (20 records per batch)
- [ ] Indexes present on frequently queried columns
- [ ] Query: `SELECT * FROM automation_logs ORDER BY timestamp DESC` has index
- [ ] No N+1 query problems
- [ ] Lazy loading used for relationships

### HTTP Performance
- [ ] Request timeout: 10 seconds (prevents hanging)
- [ ] Connect timeout: 5 seconds
- [ ] Response compression enabled
- [ ] No unnecessary database calls
- [ ] Caching considered for static data

### Load Testing
- [ ] Tested with 100+ concurrent requests
- [ ] Database connection pool handles spikes
- [ ] Memory usage stable under load
- [ ] No resource leaks detected

---

## ✅ Monitoring & Logging

### Structured Logging
- [ ] Every webhook processing logs entry/exit
- [ ] Comment matching attempts are logged
- [ ] API calls logged with request/response details
- [ ] Errors logged with full context (userId, postId, keyword)
- [ ] Log format includes timestamp and severity

### Log Locations
- [ ] Console: Real-time logs during development
- [ ] File: `logs/hookflow.log` in production
- [ ] Format: `[timestamp] [level] [component] [message]`
- [ ] Rotation: Max 10MB per file, keep 30 days

### Monitoring Setup
- [ ] Success/failure rate dashboard created
- [ ] Error frequency alerts configured
- [ ] Database size monitoring set up
- [ ] API response time monitoring enabled
- [ ] Log aggregation tool integrated (CloudWatch, Datadog, etc.)

---

## ✅ Documentation

### Developer Documentation
- [ ] AUDIT_REPORT.md complete and accurate (400+ lines)
- [ ] DEPLOYMENT_GUIDE.md covers all aspects (400+ lines)
- [ ] Code comments explain non-obvious logic
- [ ] README updated with new features
- [ ] Architecture diagram available

### Operational Documentation
- [ ] Runbook for common issues created
- [ ] Troubleshooting guide for common errors
- [ ] Database maintenance procedures documented
- [ ] Backup/restore procedures documented
- [ ] Monitoring dashboard setup guide created

### API Documentation
- [ ] Webhook endpoint documented
- [ ] Expected JSON schema documented
- [ ] Response codes documented (200, 403, 503, etc.)
- [ ] Error response format documented
- [ ] Examples provided for all scenarios

---

## ✅ Deployment Preparation

### Pre-Deployment
- [ ] Backup of current production system created
- [ ] Database migration plan documented (if needed)
- [ ] Rollback procedure documented
- [ ] Deployment checklist completed
- [ ] Team informed of deployment window

### Deployment
- [ ] Environment variables set before starting application
- [ ] MySQL server is running and accessible
- [ ] Database migrations executed (if any)
- [ ] JAR deployed to correct location
- [ ] Application starts without errors

### Post-Deployment
- [ ] Health check endpoint responds (200 OK)
- [ ] Webhook verification works (returns challenge)
- [ ] Sample webhook processed successfully
- [ ] Logs show normal startup messages
- [ ] AutomationLog has test entry
- [ ] No errors in logs after 5 minutes

---

## ✅ Compliance & Security

### Data Protection
- [ ] Instagram user data handled securely
- [ ] No user data logged in plain text
- [ ] Database access restricted to authorized users
- [ ] SSL/TLS used for external connections
- [ ] GDPR compliance reviewed

### API Security
- [ ] No SQL injection vulnerabilities
- [ ] No XSS vulnerabilities
- [ ] CORS properly configured
- [ ] Rate limiting considered
- [ ] API endpoint uses HTTPS in production

### Secret Management
- [ ] No secrets in code repository
- [ ] Environment variables used for credentials
- [ ] Secrets rotation procedure documented
- [ ] Key management best practices followed
- [ ] Access to secrets restricted

---

## ✅ Final Verification

### Last Checks Before Production
- [ ] Code review completed and approved
- [ ] All tests passing (100% success rate)
- [ ] Performance baseline established
- [ ] Database backups verified
- [ ] Runbook tested with team
- [ ] Monitoring dashboards configured
- [ ] Alerting rules tested
- [ ] Team on-call procedures verified

### Go/No-Go Decision
- [ ] All checklist items completed ✅
- [ ] No critical issues remaining
- [ ] Performance acceptable
- [ ] Security review passed
- [ ] Stakeholders approved for deployment

**APPROVED FOR PRODUCTION: ✅ YES / ❌ NO**

---

## Sign-Off

**Reviewed By**: ___________________  
**Date**: ___________________  
**Approval**: ___________________  
**Deployment Time**: ___________________  

---

## Post-Deployment Monitoring (First 24 Hours)

- [ ] Monitor logs for any errors
- [ ] Check success/failure rate of automation
- [ ] Verify database is stable
- [ ] Monitor API response times
- [ ] Check for any unusual patterns
- [ ] Verify backups are running
- [ ] Get team feedback on system stability

**Status After 24 Hours**: ___________________  
**Any Issues Found**: ___________________  
**Follow-Up Actions**: ___________________  

---

**DEPLOYMENT SUCCESSFUL: ✅ YES / ❌ NO**
