# Security Policy

## Supported Version

The latest commit on `main` is the supported development version.

## Reporting a Vulnerability

Please report vulnerabilities privately through GitHub Security Advisories instead of opening a public issue.

## Deployment Notes

- Database credentials must be supplied through environment variables or JVM system properties.
- Never commit `.env` files or production data.
- The stdio MCP transport is intended for trusted local clients.
- The HTTP MCP transport refuses non-localhost binding unless a Bearer token is configured or insecure remote access is explicitly enabled.
- Browser-originated MCP HTTP requests are rejected to reduce DNS-rebinding risk.
- Bearer token mode is useful for controlled demos and compatible clients, but production remote MCP deployments should use HTTPS, OAuth 2.1, network restrictions, and a dedicated least-privilege database user.
- REST endpoints do not include end-user authentication and should not be exposed to production traffic without an authentication gateway.
