# HookFlow Backend - Deployment & Development Guide

## Quick Start

### Development Environment

```bash
# 1. Clone repository and navigate to backend
cd HookFlow/backend

# 2. Set up environment variables for development
export INSTAGRAM_API_TOKEN="your_test_token"
export META_APP_SECRET="your_app_secret"
export META_WEBHOOK_VERIFY_TOKEN="your_verify_token"

# 3. Ensure MySQL is running (Docker)
docker-compose up -d

# 4. Run the application
./mvnw spring-boot:run

# Application starts on http://localhost:8080
```

---

## Build & Compilation

### Clean Build
```bash
./mvnw clean compile
```

### Build JAR
```bash
./mvnw clean package
```

### Build with Tests
```bash
./mvnw clean package -DskipTests=false
```

---

## Testing

### Run All Tests
```bash
./mvnw test
```

### Run Specific Test Class
```bash
./mvnw test -Dtest=MetaWebhookSignatureValidatorTest
```

### Run with Coverage
```bash
./mvnw clean test jacoco:report
# Report: target/site/jacoco/index.html
```

---

## Database Management

### Initialize Database
The application uses Hibernate auto-DDL (`spring.jpa.hibernate.ddl-auto=update`) which automatically creates tables on startup.

### Manual Database Setup (First Time)
```sql
-- Connect to MySQL
mysql -h localhost -u root -p

-- Create database with UTF-8 support
CREATE DATABASE hookflow CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

-- Verify
SHOW CREATE DATABASE hookflow;
```

### Database Troubleshooting

**Check UTF-8 support**:
```sql
SELECT CHARSET FROM INFORMATION_SCHEMA.SCHEMATA WHERE SCHEMA_NAME='hookflow';
-- Should return: utf8mb4
```

**View tables**:
```sql
USE hookflow;
SHOW TABLES;
DESCRIBE automation_logs;
```

**Check connection**:
```bash
mysql -h localhost -u root -p -e "SELECT 1"
```

---

## Docker Deployment

### Build Docker Image
```bash
# Navigate to backend directory
cd HookFlow/backend

# Build image
docker build -t hookflow-backend:latest .

# Or build with Maven
./mvnw spring-boot:build-image -Dspring-boot.build-image.imageName=hookflow-backend:latest
```

### Run Container
```bash
docker run -d \
  --name hookflow-backend \
  -p 8080:8080 \
  -e SPRING_DATASOURCE_URL="jdbc:mysql://mysql:3306/hookflow?..." \
  -e INSTAGRAM_API_TOKEN="your_token" \
  -e META_APP_SECRET="your_secret" \
  --link mysql:mysql \
  hookflow-backend:latest
```

### Docker Compose (Recommended)
```yaml
# docker-compose.yml
version: '3.8'

services:
  backend:
    build: ./backend
    ports:
      - "8080:8080"
    environment:
      SPRING_DATASOURCE_URL: jdbc:mysql://mysql:3306/hookflow?...
      INSTAGRAM_API_TOKEN: ${INSTAGRAM_API_TOKEN}
      META_APP_SECRET: ${META_APP_SECRET}
    depends_on:
      - mysql

  mysql:
    image: mysql:8.0
    environment:
      MYSQL_DATABASE: hookflow
      MYSQL_ROOT_PASSWORD: ${MYSQL_ROOT_PASSWORD}
```

---

## Production Deployment

### 1. Pre-deployment Checklist
- [ ] All tests passing (`./mvnw test`)
- [ ] No compilation warnings (`./mvnw clean compile`)
- [ ] Database is configured with utf8mb4
- [ ] All environment variables are set
- [ ] SSL certificates are configured
- [ ] Webhook URL is HTTPS
- [ ] Instagram API token is valid
- [ ] Meta App Secret is configured

### 2. Environment Variables (Required)
```bash
# Essential
INSTAGRAM_API_TOKEN="igaa_xxxxx..."
META_APP_SECRET="xxxxx..."
META_WEBHOOK_VERIFY_TOKEN="xxxxx..."
DATABASE_PASSWORD="xxxxx..."

# Optional
DATABASE_HOST="your-mysql-server.com"
DATABASE_PORT="3306"
DATABASE_USE_SSL="true"
INSTAGRAM_API_BASE_URL="https://graph.instagram.com/v20.0"
HOOKFLOW_CORS_ORIGINS="https://app.yourdomain.com"
```

### 3. Deployment Commands

**Build for Production**:
```bash
./mvnw clean package -DskipTests -Pproduction
```

**Run on Server**:
```bash
# Set environment variables
export SPRING_PROFILES_ACTIVE=prod
export INSTAGRAM_API_TOKEN="..."
export META_APP_SECRET="..."

# Run JAR
java -jar target/app-0.0.1-SNAPSHOT.jar
```

### 4. Verification

**Check health**:
```bash
curl http://localhost:8080/actuator/health
# Returns: {"status":"UP"}
```

**Test webhook verification**:
```bash
curl -X GET "http://localhost:8080/api/v1/webhook?hub.mode=subscribe&hub.verify_token=YOUR_TOKEN&hub.challenge=test123"
# Should return: test123
```

**Check logs**:
```bash
tail -f logs/hookflow.log
```

---

## Performance Tuning

### Database Connection Pool
Edit `application.properties`:
```properties
spring.datasource.hikari.maximum-pool-size=20    # Default: 10
spring.datasource.hikari.minimum-idle=10         # Default: 5
```

Increase if you see connection timeouts.

### Batch Processing
```properties
spring.jpa.properties.hibernate.jdbc.batch_size=50  # Default: 20
```

Increase batch size for better insert performance.

### Logging Level (Disk Usage)
```properties
logging.level.com.hookflow=WARN    # Production (less disk)
logging.level.com.hookflow=INFO    # Development
logging.level.com.hookflow=DEBUG   # Troubleshooting
```

---

## Troubleshooting

### Issue: "Communications link failure"
**Cause**: MySQL is not running or connection parameters are wrong

**Solution**:
```bash
# Verify MySQL is running
docker ps | grep mysql

# Check connection string in application.properties
# Verify DATABASE_PASSWORD environment variable is set
echo $DATABASE_PASSWORD
```

### Issue: "No rules matched"
**Cause**: No automation rules created or keyword mismatch

**Solution**:
1. Verify rules exist in database:
```sql
SELECT * FROM automation_rules;
```

2. Check keyword matching logic:
   - Keywords are case-insensitive
   - Leading/trailing spaces are trimmed
   - Matching is `.contains()` (substring match)

3. Test locally:
```bash
curl -X POST http://localhost:8080/api/v1/webhook \
  -H "Content-Type: application/json" \
  -H "X-Hub-Signature-256: sha256=xxxx" \
  -d '{"entry":[...]}'
```

### Issue: "Invalid webhook signature"
**Cause**: META_APP_SECRET doesn't match Meta Dashboard

**Solution**:
1. Verify in Meta Dashboard:
   - Go to App Settings → Basic
   - Copy exact App Secret value
   - Set: `export META_APP_SECRET="..."`

2. In development, signature validation is lenient (see logs):
   - Check for warning: "Webhook signature mismatch in development mode"

### Issue: "OAuth token expired (Error 190)"
**Cause**: Instagram API token is no longer valid

**Solution**:
1. Generate new token:
   - https://developers.facebook.com/tools/explorer
   - Select your app and page
   - Generate new token

2. Update environment variable:
   ```bash
   export INSTAGRAM_API_TOKEN="new_token"
   ```

3. Restart application

---

## Monitoring

### Key Metrics to Track
1. **Webhook Success Rate**:
```sql
SELECT 
  success,
  COUNT(*) as count
FROM automation_logs
WHERE timestamp > DATE_SUB(NOW(), INTERVAL 1 HOUR)
GROUP BY success;
```

2. **Error Frequency**:
```sql
SELECT 
  error_message,
  COUNT(*) as count
FROM automation_logs
WHERE success = false
GROUP BY error_message
ORDER BY count DESC;
```

3. **Database Size**:
```sql
SELECT 
  TABLE_NAME,
  ROUND(((data_length + index_length) / 1024 / 1024), 2) as size_mb
FROM INFORMATION_SCHEMA.TABLES
WHERE TABLE_SCHEMA = 'hookflow'
ORDER BY size_mb DESC;
```

### Log Monitoring
Monitor for these error patterns in logs:
- `Failed to send DM` - Instagram API issues
- `Webhook signature mismatch` - May indicate security issue
- `Database connection failed` - Database unavailable
- `DataIntegrityViolationException` - Database constraint issues

---

## Security Checklist

- [ ] All secrets are in environment variables (not in code)
- [ ] Database SSL connection enabled
- [ ] HTTPS configured for webhook endpoint
- [ ] CORS origins restricted to frontend domain
- [ ] SQL injection protection (using parameterized queries)
- [ ] XSS protection (JSON responses, no HTML)
- [ ] CSRF tokens not needed (stateless REST API)
- [ ] Rate limiting considered for production
- [ ] API keys rotated regularly
- [ ] Logs don't expose sensitive data

---

## Support & Debugging

### Enable Debug Logging
```bash
# Set environment variable
export LOGGING_LEVEL_COM_HOOKFLOW=DEBUG

# Restart application
./mvnw spring-boot:run
```

### View Application Logs
```bash
# Recent logs
tail -100 logs/hookflow.log

# Follow logs in real-time
tail -f logs/hookflow.log

# Search for errors
grep "ERROR" logs/hookflow.log
```

### Database Debugging
```bash
# SSH to database
mysql -h localhost -u root -p

# Check recent activities
SELECT * FROM automation_logs ORDER BY timestamp DESC LIMIT 10;

# Check for errors
SELECT * FROM automation_logs WHERE success = false ORDER BY timestamp DESC LIMIT 5;
```

---

## Maintenance

### Regular Tasks
- [ ] **Weekly**: Check error logs for patterns
- [ ] **Monthly**: Rotate API tokens
- [ ] **Monthly**: Clean up old logs
- [ ] **Monthly**: Review automation rule effectiveness
- [ ] **Quarterly**: Update Spring Boot and dependencies
- [ ] **Quarterly**: Review database performance and indexes

### Backup Strategy
```bash
# Daily backups
mysqldump -h localhost -u root -p hookflow > backup_$(date +%Y%m%d).sql

# Restore
mysql -h localhost -u root -p hookflow < backup_20260620.sql
```

---

## Release Notes

### Version 0.0.1 (2026-06-20)
- ✅ Initial production-ready release
- ✅ Full UTF-8 support for emoji and special characters
- ✅ Comprehensive error handling and logging
- ✅ Secure API token handling with Bearer token
- ✅ Retry logic with exponential backoff
- ✅ Complete audit trail in automation_logs
- ✅ Webhook signature validation with development mode
- ✅ All unit tests passing

---

## Contact & Support

For issues or questions:
1. Check the [AUDIT_REPORT.md](./AUDIT_REPORT.md) for architectural details
2. Review application logs with `tail -f logs/hookflow.log`
3. Check database for automation_logs entries
4. Verify environment variables are set correctly
