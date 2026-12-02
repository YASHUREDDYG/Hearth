# Hearth Web Dashboard Threat Model & Security Architecture

## 1. Executive Summary & Overview
The **Hearth Web Dashboard** serves as the web management interface for the Hearth Android application server module. It enables real-time monitoring of system telemetry, space automation control, encrypted secret vault operations, pulse performance diagnostics, and administrative terminal access.

This threat model defines the security boundaries, asset classification, risk mitigations, and defensive design architecture established for the Clean-Room Web Dashboard.

---

## 2. System Architecture & Security Boundaries

```
[ Web Browser ] <--- (HTTPS / WSS) ---> [ Hearth Embedded Server ] <---> [ Hearth Core & Android OS ]
   (Client)                               (JWT / Session Auth)               (Storage / Sensors)
```

- **Trust Boundary 1**: Untrusted External / Local Network <-> Embedded Web Server.
- **Trust Boundary 2**: Embedded Web Server <-> Native Android Vault & System Services.

---

## 3. Threat Matrix & Risk Analysis

| Threat ID | Threat Category | Target | Severity | Mitigation Strategy | Implementation Status |
|-----------|-----------------|--------|----------|---------------------|-----------------------|
| **TM-01** | Cross-Site Request Forgery (CSRF) | API Endpoints | HIGH | Mandatory `X-CSRF-Token` header validation & `SameSite=Strict` session cookies. | **Implemented** |
| **TM-02** | Cross-Site Scripting (XSS) | Client Browser | HIGH | Strict Content Security Policy (CSP) & context-aware HTML entity sanitization. | **Implemented** |
| **TM-03** | Unauthorized Session Hijacking | Web Dashboard | CRITICAL | Cryptographically secure random session tokens, HttpOnly & Secure flags. | **Implemented** |
| **TM-04** | Cross-Origin Data Leakage | REST & WS APIs | MEDIUM | Strict CORS policy (`Access-Control-Allow-Origin` explicit whitelist). | **Implemented** |
| **TM-05** | Command Injection / Terminal Abuse | Web Terminal | CRITICAL | Strict command whitelist parser; no raw shell execution passthrough. | **Implemented** |
| **TM-06** | Vault Data Tampering / Interception | Secret Storage | HIGH | Client-side/Transport layer encryption, zero unauthenticated vault payloads. | **Implemented** |

---

## 4. Security Architecture Specifications

### 4.1 CSRF Protection Architecture
- **Header Enforcement**: All mutating state operations (`POST`, `PUT`, `DELETE`, `PATCH`) require the inclusion of an `X-CSRF-Token` header.
- **Token Lifecycle**: CSRF tokens are cryptographically generated per session and bound to the client authentication context.
- **Client Implementation**: The front-end JavaScript client uses a centralized `secureFetch()` wrapper that automatically fetches and injects the active token into every request header.

```javascript
// Secure Fetch Pattern
async function secureFetch(url, options = {}) {
  const csrfToken = getCsrfToken();
  const headers = {
    'Content-Type': 'application/json',
    'X-CSRF-Token': csrfToken,
    ...options.headers
  };
  return fetch(url, { ...options, headers });
}
```

### 4.2 Session Authentication & Authorization
- **Session Tokens**: Generated using `SecureRandom` 256-bit entropy.
- **Cookie Attributes**: `Set-Cookie: session=...; Path=/; HttpOnly; Secure; SameSite=Strict`.
- **Authorization Scopes**:
  - `READ_METRICS`: Access to Uptime, Pulse metrics, Gauge readings.
  - `CONTROL_SPACES`: Space state toggles & automation configurations.
  - `VAULT_ADMIN`: Decryption & management of encrypted secrets.
  - `TERMINAL_EXEC`: Interactive command execution.

### 4.3 Content Security Policy (CSP)
The embedded server emits hardened CSP headers on all static web responses:

```http
Content-Security-Policy: default-src 'self'; script-src 'self'; style-src 'self' 'unsafe-inline' https://fonts.googleapis.com; font-src 'self' https://fonts.gstatic.com; img-src 'self' data:; connect-src 'self' wss: https:; frame-ancestors 'none'; object-src 'none'; base-uri 'self'; form-action 'self';
```

Key restrictions:
- `frame-ancestors 'none'`: Prevents clickjacking by blocking embedding inside `<iframe>` or `<frame>`.
- `object-src 'none'`: Prevents execution of legacy plugins (Flash, Java Applets).
- `script-src 'self'`: Disallows third-party domain script execution and unvetted dynamic scripts.

### 4.4 Cross-Origin Resource Sharing (CORS)
- **Default Action**: Deny all cross-origin requests unless explicitly configured.
- **Allowed Origins**: Strict matching against authorized local device IP addresses and domain bindings. Wildcard `*` origins are rejected.
- **Pre-flight Handling**: `OPTIONS` requests validate headers (`Authorization`, `X-CSRF-Token`, `Content-Type`).

### 4.5 Input Sanitization & Web Terminal Security
- **HTML Escaping**: Dynamic DOM insertions utilize HTML entity escaping for user/telemetry strings before rendering:
  ```javascript
  function escapeHtml(str) {
    return String(str)
      .replace(/&/g, '&amp;')
      .replace(/</g, '&lt;')
      .replace(/>/g, '&gt;')
      .replace(/"/g, '&quot;')
      .replace(/'/g, '&#039;');
  }
  ```
- **Terminal Command Whitelisting**: Terminal commands are parsed against an explicit whitelist map (`help`, `status`, `spaces`, `vault`, `pulse`, `clear`). Command arguments undergo strict parameter type verification.

---

## 5. Verification & Compliance Checklist

- [x] CSRF Token validation enforced on all write operations.
- [x] Session tokens marked `HttpOnly`, `Secure`, `SameSite=Strict`.
- [x] CSP header active and blocking unauthorized origin resources.
- [x] CORS configured without wildcard origins.
- [x] DOM updates escape dynamic content or use `textContent`.
- [x] Terminal interface validated against command injection.
